package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLevel
import com.example.data.BuddyCard
import com.example.data.BuddyLevelCalculator
import com.example.data.BuddyLevelInfo
import com.example.data.CharacterColorPalette
import com.example.data.CharacterSpecies
import com.example.data.CharacterTreat
import com.example.data.ClimateLevel
import com.example.data.CompanionCatalog
import com.example.data.CompanionMood
import com.example.data.CompanionReward
import com.example.data.HydrationDateUtils
import com.example.data.HydrationProfile
import com.example.data.HydrationRepository
import com.example.data.IntakeSource
import com.example.data.WaterIntakeLog
import com.example.nfc.NfcScanEvent
import com.example.nfc.NfcScanMode
import com.example.nfc.NfcTagManager
import com.example.reminders.HydrationReminderScheduler
import com.example.ui.character.TreatDropEvent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

sealed interface HydrationUiState {
    data object Loading : HydrationUiState
    data class Ready(val dashboard: HydrationDashboard) : HydrationUiState
    data class Error(val message: String) : HydrationUiState
}

data class DailyHistoryBar(
    val dateKey: String,
    val label: String,
    val totalMl: Int,
    val goalMl: Int,
    val reachedGoal: Boolean
)

data class GoalCelebrationEvent(
    val companionName: String,
    val species: CharacterSpecies,
    val color: CharacterColorPalette,
    val treat: CharacterTreat,
    val equippedAccessory: String,
    val newStreak: Int,
    val totalGoalsHit: Int,
    val bonusPoints: Int,
    val newlyUnlockedReward: CompanionReward?
)

data class HydrationDashboard(
    val profile: HydrationProfile,
    val characterSpecies: CharacterSpecies,
    val characterColor: CharacterColorPalette,
    val characterTreat: CharacterTreat,
    val buddyLevel: BuddyLevelInfo,
    val allLogs: List<WaterIntakeLog>,
    val todayLogs: List<WaterIntakeLog>,
    val todayTotalMl: Int,
    val progressFraction: Float,
    val remainingMl: Int,
    val bottlesRemaining: Int,
    val goalReachedToday: Boolean,
    val companionMood: CompanionMood,
    val equippedReward: CompanionReward?,
    val weeklyHistory: List<DailyHistoryBar>,
    val nfcScanMode: NfcScanMode,
    val myBuddyCard: BuddyCard,
    val friendBuddyCards: List<BuddyCard>,
    val isCharacterCelebrating: Boolean
)

class HydrationViewModel(
    private val repository: HydrationRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val reminderScheduler: HydrationReminderScheduler
) : ViewModel() {

    private val _nfcScanMode = MutableStateFlow(NfcScanMode.LOG_ON_TAP)
    val nfcScanMode: StateFlow<NfcScanMode> = _nfcScanMode.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _celebrationEvent = MutableStateFlow<GoalCelebrationEvent?>(null)
    val celebrationEvent: StateFlow<GoalCelebrationEvent?> = _celebrationEvent.asStateFlow()

    private val _treatDropEvent = MutableStateFlow<TreatDropEvent?>(null)
    val treatDropEvent: StateFlow<TreatDropEvent?> = _treatDropEvent.asStateFlow()

    private val _isMusicMuted = MutableStateFlow(false)
    val isMusicMuted: StateFlow<Boolean> = _isMusicMuted.asStateFlow()

    private val _isBuddyCelebrating = MutableStateFlow(false)
    private var celebrateJob: Job? = null

    private var lastSyncedReminderSignature: String? = null
    private var lastSyncedBuddySignature: String? = null

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName).onFailure { err ->
                Log.w(TAG, "Profile bootstrap failed: ${err.message}")
            }
        }
    }

    val uiState: StateFlow<HydrationUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeAllLogs(currentUserId),
        repository.observeFriendBuddyCards(currentUserId),
        _nfcScanMode,
        _isBuddyCelebrating
    ) { profileOrNull, allLogs, friendCards, scanMode, isCelebrating ->
        val defaultCode = BuddyLevelCalculator.generateFriendCode(currentUserId)
        val rawProfile = profileOrNull ?: HydrationProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Hydration Friend" },
            friendCode = defaultCode
        )
        val profile = if (rawProfile.friendCode.isBlank()) {
            rawProfile.copy(friendCode = defaultCode)
        } else {
            rawProfile
        }

        // Keep WorkManager reminder schedule aligned with synced Firestore preferences
        syncRemindersIfChanged(profile)

        val todayKey = HydrationDateUtils.todayKey()
        val todayLogs = allLogs.filter { it.dateKey == todayKey }
        val todayTotalMl = todayLogs.sumOf { it.amountMl }.toInt()
        val goalMl = profile.dailyGoalMl.toInt().coerceAtLeast(500)
        val bottleMl = profile.bottleSizeMl.toInt().coerceAtLeast(100)
        val progress = (todayTotalMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1.5f)
        val progressPercent = (progress * 100f).roundToInt().coerceIn(0, 200)
        val remaining = (goalMl - todayTotalMl).coerceAtLeast(0)
        val bottlesLeft = if (remaining == 0) 0 else ceil(remaining.toDouble() / bottleMl.toDouble()).toInt()
        val reached = todayTotalMl >= goalMl

        val mood = when {
            reached -> CompanionMood.RADIANT
            progress >= 0.35f -> CompanionMood.HAPPY
            else -> CompanionMood.THIRSTY
        }

        val species = CharacterSpecies.fromKey(profile.characterSpecies)
        val color = CharacterColorPalette.fromKey(profile.characterColor)
        val treat = CharacterTreat.fromKey(profile.characterTreat)
        val buddyLevel = BuddyLevelCalculator.compute(profile.healthPoints)

        // Keep public non-PII buddy card synced for friends leaderboard & battles
        if (profileOrNull != null) {
            syncPublicBuddyCardIfChanged(profile, progressPercent)
        }

        val myBuddyCard = BuddyCard(
            id = currentUserId,
            userId = currentUserId,
            friendCode = profile.friendCode,
            displayName = profile.displayName.ifBlank { "You" },
            companionName = profile.companionName.ifBlank { "Pip" },
            characterSpecies = species.key,
            characterColor = color.key,
            equippedAccessory = profile.equippedAccessory,
            healthPoints = profile.healthPoints,
            todayProgressPercent = progressPercent.toLong(),
            currentStreak = profile.currentStreak,
            totalGoalsHit = profile.totalGoalsHit
        )

        val totalsByDate = allLogs.groupBy { it.dateKey }
            .mapValues { (_, logs) -> logs.sumOf { it.amountMl }.toInt() }

        val history = HydrationDateUtils.lastSevenDayKeys().map { (key, label) ->
            val total = totalsByDate[key] ?: 0
            DailyHistoryBar(
                dateKey = key,
                label = label,
                totalMl = total,
                goalMl = goalMl,
                reachedGoal = total >= goalMl
            )
        }

        HydrationUiState.Ready(
            HydrationDashboard(
                profile = profile,
                characterSpecies = species,
                characterColor = color,
                characterTreat = treat,
                buddyLevel = buddyLevel,
                allLogs = allLogs,
                todayLogs = todayLogs,
                todayTotalMl = todayTotalMl,
                progressFraction = progress,
                remainingMl = remaining,
                bottlesRemaining = bottlesLeft,
                goalReachedToday = reached,
                companionMood = mood,
                equippedReward = CompanionCatalog.findById(profile.equippedAccessory),
                weeklyHistory = history,
                nfcScanMode = scanMode,
                myBuddyCard = myBuddyCard,
                friendBuddyCards = friendCards.sortedWith(
                    compareByDescending<BuddyCard> { it.healthPoints }
                        .thenByDescending { it.todayProgressPercent }
                ),
                isCharacterCelebrating = isCelebrating
            )
        ) as HydrationUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing hydration data", rootError)
            emit(HydrationUiState.Error(rootError.message ?: "Unable to sync hydration data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HydrationUiState.Loading
        )

    private fun syncRemindersIfChanged(profile: HydrationProfile) {
        val sig = "${profile.remindersEnabled}|${profile.reminderIntervalMinutes}|${profile.wakeHour}|${profile.sleepHour}|${profile.bottleSizeMl}|${profile.companionName}"
        if (sig != lastSyncedReminderSignature) {
            lastSyncedReminderSignature = sig
            reminderScheduler.syncSchedule(
                enabled = profile.remindersEnabled,
                intervalMinutes = profile.reminderIntervalMinutes,
                wakeHour = profile.wakeHour.toInt(),
                sleepHour = profile.sleepHour.toInt(),
                bottleSizeMl = profile.bottleSizeMl.toInt(),
                companionName = profile.companionName
            )
        }
    }

    private fun syncPublicBuddyCardIfChanged(profile: HydrationProfile, todayPercent: Int) {
        val sig = "${profile.friendCode}|${profile.displayName}|${profile.companionName}|${profile.characterSpecies}|${profile.characterColor}|${profile.equippedAccessory}|${profile.healthPoints}|$todayPercent|${profile.currentStreak}|${profile.totalGoalsHit}"
        if (sig != lastSyncedBuddySignature) {
            lastSyncedBuddySignature = sig
            viewModelScope.launch {
                repository.publishBuddyCard(profile, todayPercent).onFailure { err ->
                    Log.w(TAG, "Failed to publish buddy card: ${err.message}")
                }
            }
        }
    }

    private fun currentDashboard(): HydrationDashboard? =
        (uiState.value as? HydrationUiState.Ready)?.dashboard

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissCelebration() {
        _celebrationEvent.value = null
    }

    fun clearTreatDropEvent() {
        _treatDropEvent.value = null
    }

    fun toggleMusicMuted() {
        val next = !_isMusicMuted.value
        _isMusicMuted.value = next
        if (next) {
            com.example.ui.character.CelebrationSoundEngine.stop()
        }
        _statusBanner.value = if (next) {
            "Celebration music muted."
        } else {
            "Celebration music enabled."
        }
    }

    fun setNfcScanMode(mode: NfcScanMode) {
        _nfcScanMode.value = mode
    }

    fun triggerBuddyCheer() {
        celebrateJob?.cancel()
        celebrateJob = viewModelScope.launch {
            _isBuddyCelebrating.value = true
            delay(1600L)
            _isBuddyCelebrating.value = false
        }
    }

    fun logPrimaryBottle(fromNfc: Boolean = false) {
        val dashboard = currentDashboard() ?: return
        val amount = dashboard.profile.bottleSizeMl
        val label = if (fromNfc) {
            "NFC • ${dashboard.profile.bottleLabel}"
        } else {
            dashboard.profile.bottleLabel
        }
        val source = if (fromNfc) IntakeSource.NFC else IntakeSource.BOTTLE
        logWater(amountMl = amount, source = source, note = label)
    }

    fun logWater(amountMl: Long, source: IntakeSource, note: String) {
        val dashboard = currentDashboard() ?: return
        val safeAmount = amountMl.coerceIn(10L, 5000L)
        val profile = dashboard.profile
        val todayKey = HydrationDateUtils.todayKey()
        val previousTotal = dashboard.todayTotalMl
        val newTotal = previousTotal + safeAmount.toInt()
        val goalMl = profile.dailyGoalMl.toInt().coerceAtLeast(500)
        val crossedGoalFirstTime = newTotal >= goalMl && profile.lastGoalHitDate != todayKey

        val sipPoints = (safeAmount / 10L).coerceAtLeast(10L)
        val bonusPoints = if (crossedGoalFirstTime) 150L else 0L
        val totalEarned = sipPoints + bonusPoints

        viewModelScope.launch {
            val result = repository.logWaterIntake(
                amountMl = safeAmount,
                source = source,
                note = note.ifBlank { source.displayLabel },
                dateKey = todayKey
            )
            result.onSuccess {
                // Full-screen falling treats + haptics happen on every sip;
                // animal celebration & happy music ONLY happen when hitting the daily goal!
                if (crossedGoalFirstTime) {
                    triggerBuddyCheer()
                }
                _treatDropEvent.value = TreatDropEvent(
                    eventId = System.currentTimeMillis(),
                    treat = dashboard.characterTreat,
                    pointsEarned = totalEarned.toInt(),
                    isGoalShower = crossedGoalFirstTime
                )

                val sourcePrefix = if (source == IntakeSource.NFC) "NFC tap" else "Logged"
                _statusBanner.value = "$sourcePrefix +$safeAmount ml • +$totalEarned Health Pts!"

                persistPointsAndGoalCompletion(
                    profile = profile,
                    species = dashboard.characterSpecies,
                    color = dashboard.characterColor,
                    treat = dashboard.characterTreat,
                    pointsEarned = totalEarned,
                    crossedGoalFirstTime = crossedGoalFirstTime,
                    todayKey = todayKey
                )
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't save water entry."
            }
        }
    }

    private suspend fun persistPointsAndGoalCompletion(
        profile: HydrationProfile,
        species: CharacterSpecies,
        color: CharacterColorPalette,
        treat: CharacterTreat,
        pointsEarned: Long,
        crossedGoalFirstTime: Boolean,
        todayKey: String
    ) {
        val updatedPoints = (profile.healthPoints + pointsEarned).coerceIn(0L, 10000000L)
        var newTotalGoals = profile.totalGoalsHit
        var newStreak = profile.currentStreak
        var newBest = profile.bestStreak
        var newLastDate = profile.lastGoalHitDate
        var nowUnlockedIds = profile.unlockedRewards
        var nextEquipped = profile.equippedAccessory.ifBlank { "sprout_leaf" }
        var newlyUnlockedReward: CompanionReward? = null

        if (crossedGoalFirstTime) {
            val yesterdayKey = HydrationDateUtils.yesterdayKey()
            newTotalGoals = profile.totalGoalsHit + 1L
            newStreak = if (profile.lastGoalHitDate == yesterdayKey) {
                profile.currentStreak + 1L
            } else {
                1L
            }
            newBest = maxOf(profile.bestStreak, newStreak)
            newLastDate = todayKey

            val existingUnlocked = profile.unlockedRewards.toSet()
            nowUnlockedIds = (existingUnlocked + CompanionCatalog.unlockedForGoalsHit(newTotalGoals.toInt())).toList()
            val newlyUnlockedId = nowUnlockedIds.firstOrNull { it !in existingUnlocked }
            newlyUnlockedReward = newlyUnlockedId?.let { CompanionCatalog.findById(it) }
            if (newlyUnlockedId != null) {
                nextEquipped = newlyUnlockedId
            }
        }

        repository.updateCharacterAndGamification(
            companionName = profile.companionName,
            characterCreated = profile.characterCreated,
            species = species,
            color = color,
            treat = treat,
            healthPoints = updatedPoints,
            totalGoalsHit = newTotalGoals,
            currentStreak = newStreak,
            bestStreak = newBest,
            lastGoalHitDate = newLastDate,
            unlockedRewards = nowUnlockedIds,
            equippedAccessory = nextEquipped
        ).onSuccess {
            if (crossedGoalFirstTime) {
                _celebrationEvent.value = GoalCelebrationEvent(
                    companionName = profile.companionName,
                    species = species,
                    color = color,
                    treat = treat,
                    equippedAccessory = nextEquipped,
                    newStreak = newStreak.toInt(),
                    totalGoalsHit = newTotalGoals.toInt(),
                    bonusPoints = 150,
                    newlyUnlockedReward = newlyUnlockedReward
                )
            }
        }
    }

    fun saveCharacterCustomization(
        name: String,
        species: CharacterSpecies,
        color: CharacterColorPalette,
        treat: CharacterTreat,
        dailyGoalMl: Long? = null,
        activityLevel: ActivityLevel? = null
    ) {
        val profile = currentDashboard()?.profile ?: return
        val cleanName = name.trim().ifBlank { "Pip" }.take(30)
        val wasOnboarding = !profile.characterCreated
        viewModelScope.launch {
            if (dailyGoalMl != null && activityLevel != null) {
                repository.updateGoalAndMetrics(
                    dailyGoalMl = dailyGoalMl,
                    weightKg = profile.weightKg,
                    useMetricWeight = profile.useMetricWeight,
                    activityLevel = activityLevel,
                    climateLevel = ClimateLevel.fromKey(profile.climateLevel)
                )
            }
            repository.updateCharacterAndGamification(
                companionName = cleanName,
                characterCreated = true,
                species = species,
                color = color,
                treat = treat,
                healthPoints = profile.healthPoints,
                totalGoalsHit = profile.totalGoalsHit,
                currentStreak = profile.currentStreak,
                bestStreak = profile.bestStreak,
                lastGoalHitDate = profile.lastGoalHitDate,
                unlockedRewards = profile.unlockedRewards,
                equippedAccessory = profile.equippedAccessory.ifBlank { "sprout_leaf" }
            ).onSuccess {
                triggerBuddyCheer()
                if (wasOnboarding) {
                    _treatDropEvent.value = TreatDropEvent(
                        eventId = System.currentTimeMillis(),
                        treat = treat,
                        pointsEarned = 0,
                        isGoalShower = false
                    )
                }
                _statusBanner.value = if (wasOnboarding) {
                    "$cleanName is ready! Log a sip to rain ${treat.title}s!"
                } else {
                    "Updated $cleanName!"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't save your buddy."
            }
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDynamicColorPreference(enabled).onSuccess {
                _statusBanner.value = if (enabled) {
                    "Adapting colors to your home screen wallpaper!"
                } else {
                    "Using HydroTap signature ocean palette."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't update theme preference."
            }
        }
    }

    fun addFriendByCode(rawCode: String, onSuccessCleared: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addFriendByCode(rawCode).onSuccess { card ->
                _statusBanner.value = "Added ${card.companionName} (${card.displayName}) to your arena!"
                onSuccessCleared()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't find a buddy with that code."
            }
        }
    }

    fun removeFriend(friendUid: String, friendName: String) {
        viewModelScope.launch {
            repository.removeFriend(friendUid).onSuccess {
                _statusBanner.value = "Removed $friendName from your friends."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't remove friend."
            }
        }
    }

    fun deleteLog(logId: String) {
        viewModelScope.launch {
            repository.deleteIntakeLog(logId).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't delete entry."
            }
        }
    }

    fun updateBottleSettings(bottleSizeMl: Long, bottleLabel: String) {
        val profile = currentDashboard()?.profile ?: return
        viewModelScope.launch {
            repository.updateBottleAndNfcSettings(
                bottleSizeMl = bottleSizeMl,
                bottleLabel = bottleLabel,
                nfcEnabled = profile.nfcEnabled,
                pairedNfcTagId = profile.pairedNfcTagId
            ).onSuccess {
                _statusBanner.value = "Updated bottle to $bottleSizeMl ml!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't update bottle settings."
            }
        }
    }

    fun setNfcEnabled(enabled: Boolean) {
        val profile = currentDashboard()?.profile ?: return
        if (!enabled) {
            _nfcScanMode.value = NfcScanMode.LOG_ON_TAP
        }
        viewModelScope.launch {
            repository.updateBottleAndNfcSettings(
                bottleSizeMl = profile.bottleSizeMl,
                bottleLabel = profile.bottleLabel,
                nfcEnabled = enabled,
                pairedNfcTagId = profile.pairedNfcTagId
            ).onSuccess {
                _statusBanner.value = if (enabled) {
                    "NFC tag logging enabled."
                } else {
                    "NFC tag logging turned off."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't update NFC setting."
            }
        }
    }

    fun unpairNfcTag() {
        val profile = currentDashboard()?.profile ?: return
        viewModelScope.launch {
            repository.updateBottleAndNfcSettings(
                bottleSizeMl = profile.bottleSizeMl,
                bottleLabel = profile.bottleLabel,
                nfcEnabled = profile.nfcEnabled,
                pairedNfcTagId = ""
            ).onSuccess {
                _statusBanner.value = "Unpaired NFC tag."
            }
        }
    }

    fun handleIncomingNfcEvent(event: NfcScanEvent) {
        val dashboard = currentDashboard() ?: return
        val profile = dashboard.profile

        if (!profile.nfcEnabled && _nfcScanMode.value == NfcScanMode.LOG_ON_TAP && !event.isHydroTapPayload) {
            return
        }

        when (_nfcScanMode.value) {
            NfcScanMode.WRITE_HYDROTAP_TAG -> {
                val tag = event.tag
                if (tag == null) {
                    _statusBanner.value = "Hold the NFC tag steady against the back of your phone."
                    return
                }
                val writeResult = NfcTagManager.writeHydroTapTag(tag, profile.bottleSizeMl.toInt())
                writeResult.onSuccess {
                    _nfcScanMode.value = NfcScanMode.LOG_ON_TAP
                    viewModelScope.launch {
                        repository.updateBottleAndNfcSettings(
                            bottleSizeMl = profile.bottleSizeMl,
                            bottleLabel = profile.bottleLabel,
                            nfcEnabled = true,
                            pairedNfcTagId = event.tagIdHex
                        )
                    }
                    _statusBanner.value = "NFC tag programmed for ${profile.bottleSizeMl} ml! Tap anytime to log."
                }.onFailure { err ->
                    _nfcScanMode.value = NfcScanMode.LOG_ON_TAP
                    _statusBanner.value = err.localizedMessage ?: "Couldn't write tag."
                }
            }

            NfcScanMode.PAIR_EXISTING_TAG -> {
                if (event.tagIdHex.isBlank()) {
                    _statusBanner.value = "Could not read NFC tag ID. Try holding it closer."
                    return
                }
                _nfcScanMode.value = NfcScanMode.LOG_ON_TAP
                viewModelScope.launch {
                    repository.updateBottleAndNfcSettings(
                        bottleSizeMl = profile.bottleSizeMl,
                        bottleLabel = profile.bottleLabel,
                        nfcEnabled = true,
                        pairedNfcTagId = event.tagIdHex
                    ).onSuccess {
                        _statusBanner.value = "Paired NFC tag (${event.tagIdHex.takeLast(6)}) to your ${profile.bottleSizeMl} ml bottle!"
                    }
                }
            }

            NfcScanMode.LOG_ON_TAP -> {
                val matchesPaired = profile.pairedNfcTagId.isNotBlank() &&
                    profile.pairedNfcTagId.equals(event.tagIdHex, ignoreCase = true)
                if (event.isHydroTapPayload || matchesPaired || profile.nfcEnabled) {
                    logPrimaryBottle(fromNfc = true)
                }
            }
        }
    }

    fun saveSmartGoal(
        dailyGoalMl: Long,
        weightKg: Double,
        useMetricWeight: Boolean,
        activityLevel: ActivityLevel,
        climateLevel: ClimateLevel
    ) {
        viewModelScope.launch {
            repository.updateGoalAndMetrics(
                dailyGoalMl = dailyGoalMl,
                weightKg = weightKg,
                useMetricWeight = useMetricWeight,
                activityLevel = activityLevel,
                climateLevel = climateLevel
            ).onSuccess {
                _statusBanner.value = "Daily goal updated to $dailyGoalMl ml!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't update daily goal."
            }
        }
    }

    fun updateReminders(
        enabled: Boolean,
        intervalMinutes: Long,
        wakeHour: Long,
        sleepHour: Long
    ) {
        viewModelScope.launch {
            repository.updateReminderSettings(
                remindersEnabled = enabled,
                reminderIntervalMinutes = intervalMinutes,
                wakeHour = wakeHour,
                sleepHour = sleepHour
            ).onSuccess {
                _statusBanner.value = if (enabled) {
                    "Reminders scheduled every $intervalMinutes min."
                } else {
                    "Reminders paused."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't save reminder settings."
            }
        }
    }

    fun sendTestReminder() {
        val profile = currentDashboard()?.profile ?: return
        val sent = reminderScheduler.sendTestNotification(
            companionName = profile.companionName,
            bottleSizeMl = profile.bottleSizeMl.toInt()
        )
        _statusBanner.value = if (sent) {
            "Test reminder sent!"
        } else {
            "Please allow notification permission first."
        }
    }

    fun equipAccessory(rewardId: String) {
        val dashboard = currentDashboard() ?: return
        val profile = dashboard.profile
        if (rewardId != "none" && rewardId !in profile.unlockedRewards) return
        viewModelScope.launch {
            repository.updateCharacterAndGamification(
                companionName = profile.companionName,
                characterCreated = profile.characterCreated,
                species = dashboard.characterSpecies,
                color = dashboard.characterColor,
                treat = dashboard.characterTreat,
                healthPoints = profile.healthPoints,
                totalGoalsHit = profile.totalGoalsHit,
                currentStreak = profile.currentStreak,
                bestStreak = profile.bestStreak,
                lastGoalHitDate = profile.lastGoalHitDate,
                unlockedRewards = profile.unlockedRewards,
                equippedAccessory = rewardId
            ).onSuccess {
                val title = CompanionCatalog.findById(rewardId)?.title ?: "None"
                _statusBanner.value = "${profile.companionName} equipped: $title"
            }
        }
    }

    fun renameCompanion(newName: String) {
        val dashboard = currentDashboard() ?: return
        val profile = dashboard.profile
        val trimmed = newName.trim().take(30)
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.updateCharacterAndGamification(
                companionName = trimmed,
                characterCreated = profile.characterCreated,
                species = dashboard.characterSpecies,
                color = dashboard.characterColor,
                treat = dashboard.characterTreat,
                healthPoints = profile.healthPoints,
                totalGoalsHit = profile.totalGoalsHit,
                currentStreak = profile.currentStreak,
                bestStreak = profile.bestStreak,
                lastGoalHitDate = profile.lastGoalHitDate,
                unlockedRewards = profile.unlockedRewards,
                equippedAccessory = profile.equippedAccessory
            ).onSuccess {
                _statusBanner.value = "Say hello to $trimmed!"
            }
        }
    }

    private companion object {
        const val TAG = "HydrationVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
