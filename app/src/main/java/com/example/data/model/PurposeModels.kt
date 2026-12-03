package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CommitmentIntensity(val key: String, val label: String, val subtitle: String) {
    STEADY("steady", "Light Pace", "Easy daily steps (~25 min/day)"),
    AMBITIOUS("ambitious", "Steady Pace", "Focused daily work (~45 min/day)"),
    MONK_MODE("monk_mode", "All-In Pace", "Deep daily practice (~75 min/day)");

    companion object {
        fun fromKey(raw: String): CommitmentIntensity =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AMBITIOUS
    }
}

enum class HabitPillar(val key: String, val label: String) {
    MAIN_GOAL("main_goal", "Main Goal"),
    HEALTH("health", "Health"),
    MINDSET("mindset", "Mindset"),
    MOTIVATION("motivation", "Motivation");

    companion object {
        fun fromKey(raw: String): HabitPillar =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MAIN_GOAL
    }
}

enum class BadgeRarity(val key: String, val label: String) {
    RADIANT("radiant", "Classic"),
    SOLAR("solar", "Silver"),
    CELESTIAL("celestial", "Gold"),
    MYTHIC("mythic", "Master");

    companion object {
        fun fromKey(raw: String): BadgeRarity =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SOLAR
    }
}

enum class BadgeEmblemType(val key: String) {
    COMPASS("compass"),
    CROWN("crown"),
    PHOENIX("phoenix"),
    PRISM("prism"),
    LOTUS("lotus"),
    STAR("star");

    companion object {
        fun fromKey(raw: String): BadgeEmblemType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: COMPASS
    }
}

enum class GenderOption(val key: String, val label: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female"),
    OTHER("other", "Other");

    companion object {
        fun fromKey(raw: String): GenderOption =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class WeightGoalMode {
    LOSS,
    GAIN,
    MAINTAIN,
}

data class WellnessEstimate(
    val mode: WeightGoalMode,
    val bmrCalories: Int,
    val maintenanceCalories: Int,
    val dailyTargetCalories: Int,
    val dailyCalorieDelta: Int,
    val weightDifferenceKg: Double,
    val weeklyChangeKg: Double,
    val estimatedDays: Int,
    val estimatedWeeks: Double,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val bmi: Double,
)

fun calculateWellnessEstimate(
    age: Long,
    genderKey: String,
    heightCm: Long,
    weightKg: Double,
    targetWeightKg: Double,
    intensityKey: String,
): WellnessEstimate {
    val safeAge = age.coerceIn(13L, 120L).toDouble()
    val safeHeight = heightCm.coerceIn(100L, 250L).toDouble()
    val safeWeight = weightKg.coerceIn(25.0, 350.0)
    val safeTarget = targetWeightKg.coerceIn(25.0, 350.0)
    val gender = GenderOption.fromKey(genderKey)
    val intensity = CommitmentIntensity.fromKey(intensityKey)

    val genderOffset = when (gender) {
        GenderOption.MALE -> 5.0
        GenderOption.FEMALE -> -161.0
        GenderOption.OTHER -> -78.0
    }
    val bmr = (10.0 * safeWeight + 6.25 * safeHeight - 5.0 * safeAge + genderOffset)
        .coerceAtLeast(900.0)
    val activityMultiplier = when (intensity) {
        CommitmentIntensity.STEADY -> 1.375
        CommitmentIntensity.AMBITIOUS -> 1.55
        CommitmentIntensity.MONK_MODE -> 1.725
    }
    val maintenance = kotlin.math.round(bmr * activityMultiplier).toInt()
    val diffKg = safeTarget - safeWeight

    val mode = when {
        diffKg < -0.2 -> WeightGoalMode.LOSS
        diffKg > 0.2 -> WeightGoalMode.GAIN
        else -> WeightGoalMode.MAINTAIN
    }

    val targetCalories = when (mode) {
        WeightGoalMode.LOSS -> {
            val deficit = when (intensity) {
                CommitmentIntensity.STEADY -> 300
                CommitmentIntensity.AMBITIOUS -> 500
                CommitmentIntensity.MONK_MODE -> 650
            }
            val safeFloor = if (gender == GenderOption.FEMALE) 1200 else 1400
            maxOf(safeFloor, maintenance - deficit)
        }
        WeightGoalMode.GAIN -> {
            val surplus = when (intensity) {
                CommitmentIntensity.STEADY -> 250
                CommitmentIntensity.AMBITIOUS -> 400
                CommitmentIntensity.MONK_MODE -> 550
            }
            maintenance + surplus
        }
        WeightGoalMode.MAINTAIN -> maintenance
    }

    val dailyDelta = if (mode == WeightGoalMode.MAINTAIN) {
        0
    } else {
        kotlin.math.abs(targetCalories - maintenance).coerceAtLeast(150)
    }

    val totalKcalChange = kotlin.math.abs(diffKg) * 7700.0
    val estimatedDays = if (mode == WeightGoalMode.MAINTAIN) {
        0
    } else {
        kotlin.math.ceil(totalKcalChange / dailyDelta).toInt().coerceAtLeast(1)
    }
    val estimatedWeeks = estimatedDays / 7.0
    val weeklyChangeKg = if (mode == WeightGoalMode.MAINTAIN) {
        0.0
    } else {
        val rate = (dailyDelta * 7.0) / 7700.0
        if (mode == WeightGoalMode.LOSS) -rate else rate
    }

    val proteinGrams = kotlin.math.round(maxOf(safeWeight, safeTarget) * 1.8).toInt().coerceAtLeast(50)
    val fatGrams = kotlin.math.round((targetCalories * 0.27) / 9.0).toInt().coerceAtLeast(30)
    val remainingCals = (targetCalories - (proteinGrams * 4) - (fatGrams * 9)).coerceAtLeast(200)
    val carbsGrams = kotlin.math.round(remainingCals / 4.0).toInt()
    val heightMeters = safeHeight / 100.0
    val bmi = safeWeight / (heightMeters * heightMeters)

    return WellnessEstimate(
        mode = mode,
        bmrCalories = kotlin.math.round(bmr).toInt(),
        maintenanceCalories = maintenance,
        dailyTargetCalories = targetCalories,
        dailyCalorieDelta = dailyDelta,
        weightDifferenceKg = diffKg,
        weeklyChangeKg = weeklyChangeKg,
        estimatedDays = estimatedDays,
        estimatedWeeks = estimatedWeeks,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        bmi = bmi,
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val hobbies: List<String> = emptyList(),
    val values: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val mainGoal: String = "",
    val targetDays: Long = 60L,
    val age: Long = 25L,
    val gender: String = GenderOption.OTHER.key,
    val heightCm: Long = 170L,
    val weightKg: Double = 70.0,
    val startingWeightKg: Double = 0.0,
    val targetWeightKg: Double = 70.0,
    val commitmentIntensity: String = CommitmentIntensity.AMBITIOUS.key,
    val onboardingDone: Boolean = false,
    val visionHeadline: String = "",
    val sixtyDayProjection: String = "",
    val projectedOutcomes: List<String> = emptyList(),
    val currentDay: Long = 1L,
    val auraXp: Long = 0L,
    val auraLevel: Long = 1L,
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val lastActiveDate: String = "",
    val goalProgress: Long = 0L,
    val healthProgress: Long = 0L,
    val mindsetProgress: Long = 0L,
    val motivationProgress: Long = 0L,
    val latestBadgeTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoadmapPhase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phaseNumber: Long = 1L,
    val dayRangeLabel: String = "",
    val title: String = "",
    val focusArea: String = "",
    val expectedAchievement: String = "",
    val keyMilestones: List<String> = emptyList(),
    val dailyFocusTemplate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val pillar: String = HabitPillar.MAIN_GOAL.key,
    val microAction: String = "",
    val auraReward: Long = 25L,
    val completedDate: String = "",
    val totalCompletions: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyQuest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val dayNumber: Long = 1L,
    val eventTitle: String = "",
    val eventNarrative: String = "",
    val challengeTitle: String = "",
    val challengePrompt: String = "",
    val healthTip: String = "",
    val mindsetAnchor: String = "",
    val auraReward: Long = 120L,
    val questStatus: String = "active",
    val reflectionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val lore: String = "",
    val rarity: String = BadgeRarity.SOLAR.key,
    val emblemType: String = BadgeEmblemType.COMPASS.key,
    val triggerReason: String = "",
    val auraBonus: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "public",
    val displayName: String = "",
    val mainGoal: String = "",
    val auraLevel: Long = 1L,
    val auraXp: Long = 0L,
    val currentStreak: Long = 0L,
    val currentDay: Long = 1L,
    val targetDays: Long = 60L,
    val latestBadgeTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardCheer(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AccountabilityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "public",
    val authorName: String = "",
    val authorAuraLevel: Long = 1L,
    val mainGoal: String = "",
    val message: String = "",
    val streakDays: Long = 0L,
    val dayNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class MealType(val key: String, val label: String) {
    BREAKFAST("breakfast", "Breakfast"),
    LUNCH("lunch", "Lunch"),
    DINNER("dinner", "Dinner"),
    SNACK("snack", "Snack");

    companion object {
        fun fromKey(raw: String): MealType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SNACK
    }
}

@Keep
@IgnoreExtraProperties
data class FoodLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.SNACK.key,
    val foodDescription: String = "",
    val mealName: String = "",
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatGrams: Long = 0L,
    val fiberGrams: Long = 0L,
    val nutritionTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
