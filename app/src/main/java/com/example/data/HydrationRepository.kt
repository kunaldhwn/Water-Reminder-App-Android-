package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HydrationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<HydrationProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            HydrationProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllLogs(userId: String): Flow<List<WaterIntakeLog>> = flow {
        val path = "users/$userId/intake_logs"
        emitAll(
            db.collection("users").document(userId).collection("intake_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WaterIntakeLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.loggedAtMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeFriendBuddyCards(userId: String): Flow<List<BuddyCard>> = flow {
        val friendsPath = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendLink::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .flatMapLatest { links ->
                    if (links.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        val cardFlows = links.map { link ->
                            db.collection("buddy_cards").document(link.friendUserId)
                                .snapshots()
                                .map { snap ->
                                    if (snap.exists()) {
                                        snap.toObject(
                                            BuddyCard::class.java,
                                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                        )
                                    } else {
                                        null
                                    }
                                }
                                .catch { err ->
                                    val firestoreErr = generateSequence<Throwable>(err) { it.cause }
                                        .filterIsInstance<FirebaseFirestoreException>()
                                        .firstOrNull()
                                    if (firestoreErr == null && err is CancellationException) throw err
                                    emit(null)
                                }
                        }
                        combine(cardFlows) { cards -> cards.filterNotNull() }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, friendsPath)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val generatedCode = BuddyLevelCalculator.generateFriendCode(uid)

            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Hydration Friend" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "friendCode" to generatedCode,
                    "characterCreated" to false,
                    "characterSpecies" to CharacterSpecies.OTTER.key,
                    "characterColor" to CharacterColorPalette.AQUA.key,
                    "characterTreat" to CharacterTreat.COOKIE.key,
                    "useDynamicColor" to true,
                    "healthPoints" to 0L,
                    "dailyGoalMl" to 2400L,
                    "weightKg" to 70.0,
                    "useMetricWeight" to true,
                    "activityLevel" to ActivityLevel.LESS_ACTIVE.key,
                    "climateLevel" to ClimateLevel.TEMPERATE.key,
                    "bottleSizeMl" to 800L,
                    "bottleLabel" to "My Water Bottle",
                    "nfcEnabled" to false,
                    "pairedNfcTagId" to "",
                    "remindersEnabled" to true,
                    "reminderIntervalMinutes" to 120L,
                    "wakeHour" to 8L,
                    "sleepHour" to 22L,
                    "companionName" to "Pip",
                    "totalGoalsHit" to 0L,
                    "currentStreak" to 0L,
                    "bestStreak" to 0L,
                    "lastGoalHitDate" to "",
                    "unlockedRewards" to listOf("sprout_leaf"),
                    "equippedAccessory" to "sprout_leaf",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                // Ensure legacy profiles receive a friendCode + starter accessory cleanly
                val existingCode = existing.getString("friendCode")
                if (existingCode.isNullOrBlank()) {
                    docRef.update(
                        mapOf(
                            "friendCode" to generatedCode,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishBuddyCard(profile: HydrationProfile, todayProgressPercent: Int): Result<Unit> {
        var docPath = "buddy_cards/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val code = profile.friendCode.ifBlank { BuddyLevelCalculator.generateFriendCode(uid) }
            val safeDisplay = profile.displayName.trim().ifBlank { "Friend" }.take(50)
            val safeCompanion = profile.companionName.trim().ifBlank { "Pip" }.take(30)
            val safePercent = todayProgressPercent.coerceIn(0, 200).toLong()

            val cardRef = db.collection("buddy_cards").document(uid)
            docPath = cardRef.path
            cardRef.set(
                mapOf(
                    "userId" to uid,
                    "friendCode" to code,
                    "displayName" to safeDisplay,
                    "companionName" to safeCompanion,
                    "characterSpecies" to CharacterSpecies.fromKey(profile.characterSpecies).key,
                    "characterColor" to CharacterColorPalette.fromKey(profile.characterColor).key,
                    "equippedAccessory" to profile.equippedAccessory.take(40),
                    "healthPoints" to profile.healthPoints.coerceIn(0L, 10000000L),
                    "todayProgressPercent" to safePercent,
                    "currentStreak" to profile.currentStreak.coerceIn(0L, 10000L),
                    "totalGoalsHit" to profile.totalGoalsHit.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Register O(1) friend code lookup document
            val codeRef = db.collection("friend_codes").document(code)
            docPath = codeRef.path
            val existingCodeDoc = codeRef.get().await()
            if (!existingCodeDoc.exists()) {
                codeRef.set(
                    mapOf(
                        "userId" to uid,
                        "friendCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addFriendByCode(rawCode: String): Result<BuddyCard> {
        val normalized = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (normalized.length != 6) {
            return Result.failure(IllegalArgumentException("Friend code must be 6 letters/numbers."))
        }
        var docPath = "friend_codes/$normalized"
        return try {
            val uid = requireUserId()
            val codeSnap = db.collection("friend_codes").document(normalized).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalStateException("No buddy found with code $normalized."))
            }
            val friendUid = codeSnap.getString("userId")
                ?: return Result.failure(IllegalStateException("Friend code record is incomplete."))
            if (friendUid == uid) {
                return Result.failure(IllegalArgumentException("That's your own friend code! Share it with a friend."))
            }

            docPath = "buddy_cards/$friendUid"
            val cardSnap = db.collection("buddy_cards").document(friendUid).get().await()
            val buddyCard = cardSnap.toObject(
                BuddyCard::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Friend hasn't published their buddy card yet."))

            docPath = "users/$uid/friends/$friendUid"
            db.collection("users").document(uid)
                .collection("friends").document(friendUid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "friendUserId" to friendUid,
                        "friendCode" to normalized,
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(buddyCard)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/friends/$friendUid"
        return try {
            val uid = requireUserId()
            require(friendUid.isNotBlank())
            val ref = db.collection("users").document(uid).collection("friends").document(friendUid)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Action 1: Update goal & body metrics
    suspend fun updateGoalAndMetrics(
        dailyGoalMl: Long,
        weightKg: Double,
        useMetricWeight: Boolean,
        activityLevel: ActivityLevel,
        climateLevel: ClimateLevel
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "dailyGoalMl" to dailyGoalMl.coerceIn(500L, 10000L),
                    "weightKg" to weightKg.coerceIn(20.0, 300.0),
                    "useMetricWeight" to useMetricWeight,
                    "activityLevel" to activityLevel.key,
                    "climateLevel" to climateLevel.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Action 2: Update editable bottle size, label & optional NFC tag config
    suspend fun updateBottleAndNfcSettings(
        bottleSizeMl: Long,
        bottleLabel: String,
        nfcEnabled: Boolean,
        pairedNfcTagId: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "bottleSizeMl" to bottleSizeMl.coerceIn(100L, 3000L),
                    "bottleLabel" to bottleLabel.trim().ifBlank { "My Water Bottle" }.take(60),
                    "nfcEnabled" to nfcEnabled,
                    "pairedNfcTagId" to pairedNfcTagId.trim().take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Action 3: Update reminder schedule
    suspend fun updateReminderSettings(
        remindersEnabled: Boolean,
        reminderIntervalMinutes: Long,
        wakeHour: Long,
        sleepHour: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "remindersEnabled" to remindersEnabled,
                    "reminderIntervalMinutes" to reminderIntervalMinutes.coerceIn(30L, 360L),
                    "wakeHour" to wakeHour.coerceIn(0L, 23L),
                    "sleepHour" to sleepHour.coerceIn(0L, 23L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Action 4: Save cartoon character creation / customization & gamification progress
    suspend fun updateCharacterAndGamification(
        companionName: String,
        characterCreated: Boolean,
        species: CharacterSpecies,
        color: CharacterColorPalette,
        treat: CharacterTreat,
        healthPoints: Long,
        totalGoalsHit: Long,
        currentStreak: Long,
        bestStreak: Long,
        lastGoalHitDate: String,
        unlockedRewards: List<String>,
        equippedAccessory: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeRewards = (unlockedRewards + "sprout_leaf").distinct().map { it.take(40) }.take(30)
            docRef.update(
                mapOf(
                    "companionName" to companionName.trim().ifBlank { "Pip" }.take(30),
                    "characterCreated" to characterCreated,
                    "characterSpecies" to species.key,
                    "characterColor" to color.key,
                    "characterTreat" to treat.key,
                    "healthPoints" to healthPoints.coerceIn(0L, 10000000L),
                    "totalGoalsHit" to totalGoalsHit.coerceIn(0L, 100000L),
                    "currentStreak" to currentStreak.coerceIn(0L, 10000L),
                    "bestStreak" to bestStreak.coerceIn(0L, 10000L),
                    "lastGoalHitDate" to lastGoalHitDate.take(10),
                    "unlockedRewards" to safeRewards,
                    "equippedAccessory" to equippedAccessory.trim().ifBlank { "none" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Action 5: Update Material You wallpaper dynamic color preference
    suspend fun updateDynamicColorPreference(useDynamicColor: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "useDynamicColor" to useDynamicColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Create water intake log entry
    suspend fun logWaterIntake(
        amountMl: Long,
        source: IntakeSource,
        note: String,
        dateKey: String = HydrationDateUtils.todayKey()
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/intake_logs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("intake_logs").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "amountMl" to amountMl.coerceIn(10L, 5000L),
                    "source" to source.key,
                    "note" to note.trim().take(80),
                    "loggedAtMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteIntakeLog(logId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/intake_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Log ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("intake_logs").document(logId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
