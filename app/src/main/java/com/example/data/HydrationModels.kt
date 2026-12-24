package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CharacterSpecies(
    val key: String,
    val title: String,
    val tagline: String
) {
    OTTER("otter", "River Otter", "Playful splash lover"),
    CAT("cat", "Cozy Cat", "Purrs for fresh sips"),
    AXOLOTL("axolotl", "Water Axolotl", "Always smiling & aquatic"),
    BEAR("bear", "Honey Bear", "Warm & steady sipper");

    companion object {
        fun fromKey(raw: String): CharacterSpecies =
            entries.firstOrNull { it.key == raw } ?: OTTER
    }
}

enum class CharacterColorPalette(
    val key: String,
    val title: String,
    val body: Color,
    val belly: Color,
    val accent: Color,
    val cheek: Color,
    val outline: Color
) {
    HONEY(
        key = "honey",
        title = "Honey",
        body = Color(0xFFD59B6A),
        belly = Color(0xFFF6DFC2),
        accent = Color(0xFFA86A3D),
        cheek = Color(0xFFF39797),
        outline = Color(0xFF4B301E)
    ),
    AQUA(
        key = "aqua",
        title = "Aqua",
        body = Color(0xFF63C5D8),
        belly = Color(0xFFD7F5FA),
        accent = Color(0xFF2889A0),
        cheek = Color(0xFFFF9DB5),
        outline = Color(0xFF154352)
    ),
    MATCHA(
        key = "matcha",
        title = "Matcha",
        body = Color(0xFF83C58F),
        belly = Color(0xFFE0F5DF),
        accent = Color(0xFF478F58),
        cheek = Color(0xFFFFA5A5),
        outline = Color(0xFF20482A)
    ),
    BERRY(
        key = "berry",
        title = "Berry",
        body = Color(0xFFF292A8),
        belly = Color(0xFFFFE3EA),
        accent = Color(0xFFD15475),
        cheek = Color(0xFFFF6B8B),
        outline = Color(0xFF5A1D31)
    ),
    LAVENDER(
        key = "lavender",
        title = "Lavender",
        body = Color(0xFFA997E8),
        belly = Color(0xFFECE6FF),
        accent = Color(0xFF6D58BA),
        cheek = Color(0xFFFFA4C4),
        outline = Color(0xFF332663)
    ),
    COCOA(
        key = "cocoa",
        title = "Cocoa",
        body = Color(0xFF9C7258),
        belly = Color(0xFFEAD5C5),
        accent = Color(0xFF6E4B37),
        cheek = Color(0xFFF29A9A),
        outline = Color(0xFF362116)
    );

    companion object {
        fun fromKey(raw: String): CharacterColorPalette =
            entries.firstOrNull { it.key == raw } ?: AQUA
    }
}

enum class CharacterTreat(
    val key: String,
    val title: String,
    val cheerText: String
) {
    COOKIE("cookie", "Choco Cookie", "Crunchy cookie shower!"),
    DONUT("donut", "Glazed Donut", "Sweet donut drop!"),
    STRAWBERRY("strawberry", "Fresh Berry", "Juicy berry rain!"),
    STARFISH("starfish", "Golden Star", "Sparkling star shower!");

    companion object {
        fun fromKey(raw: String): CharacterTreat =
            entries.firstOrNull { it.key == raw } ?: COOKIE
    }
}

enum class ActivityLevel(
    val key: String,
    val title: String,
    val subtitle: String,
    val mlPerKg: Double,
    val extraActivityMl: Int
) {
    NOT_ACTIVE(
        key = "not_active",
        title = "Not Active",
        subtitle = "Mostly sitting, desk work, minimal workouts",
        mlPerKg = 30.0,
        extraActivityMl = 0
    ),
    LESS_ACTIVE(
        key = "less_active",
        title = "Less Active",
        subtitle = "Light daily walking, errands, gentle movement",
        mlPerKg = 33.0,
        extraActivityMl = 300
    ),
    ACTIVE(
        key = "active",
        title = "Active",
        subtitle = "Regular workouts, sports, or physical job",
        mlPerKg = 38.0,
        extraActivityMl = 650
    );

    companion object {
        fun fromKey(raw: String): ActivityLevel =
            entries.firstOrNull { it.key == raw } ?: LESS_ACTIVE
    }
}

enum class ClimateLevel(
    val key: String,
    val title: String,
    val bonusMl: Int
) {
    COOL(key = "cool", title = "Cool", bonusMl = 0),
    TEMPERATE(key = "temperate", title = "Mild", bonusMl = 150),
    WARM(key = "warm", title = "Warm / Dry", bonusMl = 400);

    companion object {
        fun fromKey(raw: String): ClimateLevel =
            entries.firstOrNull { it.key == raw } ?: TEMPERATE
    }
}

enum class IntakeSource(val key: String, val displayLabel: String) {
    NFC(key = "nfc", displayLabel = "NFC Tag"),
    BOTTLE(key = "bottle", displayLabel = "Bottle"),
    QUICK(key = "quick", displayLabel = "Quick Pour"),
    CUSTOM(key = "custom", displayLabel = "Custom");

    companion object {
        fun fromKey(raw: String): IntakeSource =
            entries.firstOrNull { it.key == raw } ?: BOTTLE
    }
}

enum class CompanionMood(val title: String) {
    THIRSTY("Thirsty"),
    HAPPY("Happy"),
    RADIANT("Radiant")
}

data class CompanionReward(
    val id: String,
    val title: String,
    val badgeLabel: String,
    val description: String,
    val requiredGoalsHit: Int
)

object CompanionCatalog {
    val rewards: List<CompanionReward> = listOf(
        CompanionReward(
            id = "sprout_leaf",
            title = "Sprout Leaf",
            badgeLabel = "Sprout",
            description = "A tiny green sprout worn right on top of your buddy's head!",
            requiredGoalsHit = 0
        ),
        CompanionReward(
            id = "dewdrop_ribbon",
            title = "Dewdrop Bow",
            badgeLabel = "Bow",
            description = "A cheerful ribbon unlocked on your very first daily goal!",
            requiredGoalsHit = 1
        ),
        CompanionReward(
            id = "lily_crown",
            title = "Golden Crown",
            badgeLabel = "Crown",
            description = "A shimmering royal crown earned after 2 goal-crushing days.",
            requiredGoalsHit = 2
        ),
        CompanionReward(
            id = "star_shades",
            title = "Star Shades",
            badgeLabel = "Shades",
            description = "Cool sunny star sunglasses unlocked at 3 daily goals hit.",
            requiredGoalsHit = 3
        ),
        CompanionReward(
            id = "moss_scarf",
            title = "Cozy Scarf",
            badgeLabel = "Scarf",
            description = "A snug colorful scarf unlocked at 5 daily goals hit.",
            requiredGoalsHit = 5
        ),
        CompanionReward(
            id = "aurora_halo",
            title = "Sparkle Halo",
            badgeLabel = "Halo",
            description = "A floating golden halo for 7 hydrated goal days.",
            requiredGoalsHit = 7
        ),
        CompanionReward(
            id = "wizard_hat",
            title = "Aqua Wizard Hat",
            badgeLabel = "Wizard",
            description = "A mystical hydration wizard hat unlocked at 10 goals.",
            requiredGoalsHit = 10
        ),
        CompanionReward(
            id = "royal_crest",
            title = "Champion Tiara",
            badgeLabel = "Champion",
            description = "Ultimate habit champion crest unlocked at 14 goals hit.",
            requiredGoalsHit = 14
        )
    )

    fun findById(id: String): CompanionReward? = rewards.firstOrNull { it.id == id }

    fun unlockedForGoalsHit(totalGoalsHit: Int): List<String> =
        rewards.filter { totalGoalsHit >= it.requiredGoalsHit }.map { it.id }
}

data class BuddyLevelInfo(
    val level: Int,
    val title: String,
    val pointsIntoLevel: Int,
    val pointsPerLevel: Int,
    val progress: Float
)

object BuddyLevelCalculator {
    private const val STEP = 250

    fun compute(healthPoints: Long): BuddyLevelInfo {
        val safePts = healthPoints.coerceAtLeast(0L).toInt()
        val level = (safePts / STEP) + 1
        val into = safePts % STEP
        val title = when {
            level >= 20 -> "Hydration Legend"
            level >= 12 -> "Habit Champion"
            level >= 7 -> "River Guardian"
            level >= 4 -> "Splash Star"
            level >= 2 -> "Fresh Sprout"
            else -> "Dewdrop Rookie"
        }
        return BuddyLevelInfo(
            level = level,
            title = title,
            pointsIntoLevel = into,
            pointsPerLevel = STEP,
            progress = (into.toFloat() / STEP.toFloat()).coerceIn(0f, 1f)
        )
    }

    fun generateFriendCode(uid: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        var hash = abs(uid.hashCode().toLong() * 2654435761L + 17L)
        val chars = CharArray(6)
        for (i in 0 until 6) {
            chars[i] = alphabet[(hash % alphabet.length).toInt()]
            hash = abs(hash / alphabet.length + (uid.getOrNull(i)?.code ?: (i + 7)) * 31L)
        }
        return String(chars)
    }
}

data class SmartGoalBreakdown(
    val notActiveMl: Int,
    val lessActiveMl: Int,
    val activeMl: Int,
    val recommendedMl: Int
)

object HydrationCalculator {
    private fun roundToNearest50(ml: Double): Int {
        val rounded = (ml / 50.0).roundToInt() * 50
        return rounded.coerceIn(1200, 6000)
    }

    fun calculateForTier(
        weightKg: Double,
        activityLevel: ActivityLevel,
        climateLevel: ClimateLevel
    ): Int {
        val safeWeight = weightKg.coerceIn(30.0, 220.0)
        val raw = safeWeight * activityLevel.mlPerKg + activityLevel.extraActivityMl + climateLevel.bonusMl
        return roundToNearest50(raw)
    }

    fun calculateBreakdown(
        weightKg: Double,
        selectedActivity: ActivityLevel,
        climateLevel: ClimateLevel
    ): SmartGoalBreakdown {
        val notActive = calculateForTier(weightKg, ActivityLevel.NOT_ACTIVE, climateLevel)
        val lessActive = calculateForTier(weightKg, ActivityLevel.LESS_ACTIVE, climateLevel)
        val active = calculateForTier(weightKg, ActivityLevel.ACTIVE, climateLevel)
        val recommended = when (selectedActivity) {
            ActivityLevel.NOT_ACTIVE -> notActive
            ActivityLevel.LESS_ACTIVE -> lessActive
            ActivityLevel.ACTIVE -> active
        }
        return SmartGoalBreakdown(
            notActiveMl = notActive,
            lessActiveMl = lessActive,
            activeMl = active,
            recommendedMl = recommended
        )
    }

    fun kgToLbs(kg: Double): Double = kg * 2.20462
}

@Keep
@IgnoreExtraProperties
data class HydrationProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Hydration Friend",
    val friendCode: String = "",
    val characterCreated: Boolean = false,
    val characterSpecies: String = CharacterSpecies.OTTER.key,
    val characterColor: String = CharacterColorPalette.AQUA.key,
    val characterTreat: String = CharacterTreat.COOKIE.key,
    val useDynamicColor: Boolean = true,
    val healthPoints: Long = 0L,
    val dailyGoalMl: Long = 2400L,
    val weightKg: Double = 70.0,
    val useMetricWeight: Boolean = true,
    val activityLevel: String = ActivityLevel.LESS_ACTIVE.key,
    val climateLevel: String = ClimateLevel.TEMPERATE.key,
    val bottleSizeMl: Long = 800L,
    val bottleLabel: String = "My Water Bottle",
    val nfcEnabled: Boolean = false,
    val pairedNfcTagId: String = "",
    val remindersEnabled: Boolean = true,
    val reminderIntervalMinutes: Long = 120L,
    val wakeHour: Long = 8L,
    val sleepHour: Long = 22L,
    val companionName: String = "Pip",
    val totalGoalsHit: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val lastGoalHitDate: String = "",
    val unlockedRewards: List<String> = listOf("sprout_leaf"),
    val equippedAccessory: String = "sprout_leaf",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterIntakeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 800L,
    val source: String = IntakeSource.BOTTLE.key,
    val note: String = "",
    val loggedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BuddyCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendCode: String = "",
    val displayName: String = "",
    val companionName: String = "Pip",
    val characterSpecies: String = CharacterSpecies.OTTER.key,
    val characterColor: String = CharacterColorPalette.AQUA.key,
    val equippedAccessory: String = "sprout_leaf",
    val healthPoints: Long = 0L,
    val todayProgressPercent: Long = 0L,
    val currentStreak: Long = 0L,
    val totalGoalsHit: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendUserId: String = "",
    val friendCode: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null
)

object HydrationDateUtils {
    private fun dateFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun timeFormat(): SimpleDateFormat =
        SimpleDateFormat("h:mm a", Locale.getDefault())

    private fun weekdayShortFormat(): SimpleDateFormat =
        SimpleDateFormat("EEE", Locale.getDefault())

    fun todayKey(): String = dateFormat().format(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dateFormat().format(cal.time)
    }

    fun lastSevenDayKeys(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val df = dateFormat()
        val wf = weekdayShortFormat()
        for (offset in 6 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = df.format(cal.time)
            val label = if (offset == 0) "Today" else wf.format(cal.time)
            result.add(key to label)
        }
        return result
    }

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return "Just now"
        return timeFormat().format(Date(millis))
    }

    fun formatHour(hour24: Int): String {
        val normalized = hour24.coerceIn(0, 23)
        val suffix = if (normalized < 12) "AM" else "PM"
        val hour12 = when {
            normalized == 0 -> 12
            normalized > 12 -> normalized - 12
            else -> normalized
        }
        return "$hour12:00 $suffix"
    }
}
