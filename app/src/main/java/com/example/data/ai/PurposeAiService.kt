package com.example.data.ai

import android.util.Log
import com.example.data.model.BadgeEmblemType
import com.example.data.model.BadgeRarity
import com.example.data.model.CommitmentIntensity
import com.example.data.model.CustomBadge
import com.example.data.model.DailyQuest
import com.example.data.model.GenderOption
import com.example.data.model.HabitItem
import com.example.data.model.HabitPillar
import com.example.data.model.MealType
import com.example.data.model.RoadmapPhase
import com.example.data.model.UserProfile
import com.example.data.model.WeightGoalMode
import com.example.data.model.calculateWellnessEstimate
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

data class GeneratedSixtyDayPlan(
    val targetDays: Int = 60,
    val visionHeadline: String,
    val sixtyDayProjection: String,
    val projectedOutcomes: List<String>,
    val phases: List<RoadmapPhase>,
    val habits: List<HabitItem>,
    val genesisBadge: CustomBadge,
)

data class LeaderboardPulse(
    val headline: String,
    val competitiveNarrative: String,
    val accountabilityPrompt: String,
)

data class FoodAnalysisResult(
    val mealName: String,
    val calories: Long,
    val proteinGrams: Long,
    val carbsGrams: Long,
    val fatGrams: Long,
    val fiberGrams: Long,
    val nutritionTag: String,
)

class PurposeAiService {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private val modelCascade = listOf(
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-4-hydrogen",
        "gemini-4-carbon",
        "gemini-4-neon",
    )

    private val planSchema: Schema by lazy {
        val phaseSchema = Schema.obj(
            properties = mapOf(
                "phaseNumber" to Schema.integer("Checkpoint number starting at 1"),
                "dayRangeLabel" to Schema.string("10-day range e.g. Days 1-10"),
                "title" to Schema.string("Short 2-4 word checkpoint title"),
                "focusArea" to Schema.string("2-5 word core focus"),
                "expectedAchievement" to Schema.string("Short 4-8 word outcome"),
                "keyMilestones" to Schema.array(
                    items = Schema.string(),
                    description = "3 crisp milestones, 4-7 words each"
                ),
                "dailyFocusTemplate" to Schema.string("Short 4-7 word daily cue"),
            )
        )
        val habitSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("2-4 word actionable habit title"),
                "pillar" to Schema.enumeration(
                    values = listOf("main_goal", "health", "mindset", "motivation"),
                    description = "Growth pillar"
                ),
                "microAction" to Schema.string("Short 5-10 word micro-action"),
                "auraReward" to Schema.integer("Aura XP reward between 20 and 50"),
            )
        )
        val badgeSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("2-4 word uplifting badge title"),
                "lore" to Schema.string("1 short encouraging sentence under 14 words"),
                "rarity" to Schema.enumeration(listOf("radiant", "solar", "celestial", "mythic")),
                "emblemType" to Schema.enumeration(listOf("compass", "crown", "phoenix", "prism", "lotus", "star")),
                "auraBonus" to Schema.integer("Bonus points between 40 and 100"),
            )
        )
        Schema.obj(
            properties = mapOf(
                "visionHeadline" to Schema.string("Punchy 3-5 word goal headline"),
                "sixtyDayProjection" to Schema.string("1 short sentence (max 15 words) of what they will achieve"),
                "projectedOutcomes" to Schema.array(
                    items = Schema.string(),
                    description = "4 crisp outcome chips, 3-6 words each"
                ),
                "phases" to Schema.array(
                    items = phaseSchema,
                    description = "Ordered 10-day road checkpoints covering Days 1-10, Days 11-20, up to full goal duration"
                ),
                "habits" to Schema.array(
                    items = habitSchema,
                    description = "Exactly 4 simple daily habits: one each for main_goal, health, mindset, motivation"
                ),
                "genesisBadge" to badgeSchema,
            )
        )
    }

    private val questSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "eventTitle" to Schema.string("Punchy 3-5 word title for today's boost"),
                "eventNarrative" to Schema.string("1 short motivating sentence (max 16 words) tying their goal and hobby together"),
                "challengeTitle" to Schema.string("Short 3-5 word challenge title"),
                "challengePrompt" to Schema.string("Clear 1-sentence action step (max 16 words) for today"),
                "healthTip" to Schema.string("Crisp 4-8 word health tip"),
                "mindsetAnchor" to Schema.string("Crisp 4-8 word calm mindset cue"),
                "auraReward" to Schema.integer("Aura points reward between 90 and 180"),
            )
        )
    }

    private val badgeSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short 2-4 word badge title"),
                "lore" to Schema.string("1 short celebratory sentence under 14 words"),
                "rarity" to Schema.enumeration(listOf("radiant", "solar", "celestial", "mythic")),
                "emblemType" to Schema.enumeration(listOf("compass", "crown", "phoenix", "prism", "lotus", "star")),
                "auraBonus" to Schema.integer("Bonus Aura points between 40 and 150"),
            )
        )
    }

    private val pulseSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string("Short 3-5 word leaderboard headline"),
                "competitiveNarrative" to Schema.string("1 short motivating sentence (max 15 words) about rank and streak"),
                "accountabilityPrompt" to Schema.string("Short 1-line check-in note under 12 words"),
            )
        )
    }

    private val foodSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "mealName" to Schema.string("Short clean dish name, 2-5 words"),
                "calories" to Schema.integer("Realistic estimated total calories (kcal) between 10 and 4500"),
                "proteinGrams" to Schema.integer("Estimated protein in grams (0-400)"),
                "carbsGrams" to Schema.integer("Estimated carbohydrates in grams (0-600)"),
                "fatGrams" to Schema.integer("Estimated fat in grams (0-300)"),
                "fiberGrams" to Schema.integer("Estimated dietary fiber in grams (0-120)"),
                "nutritionTag" to Schema.string("Short 2-word nutrition highlight e.g. High Protein, Light Meal, Energy Rich, Balanced Bowl"),
            )
        )
    }

    private fun getOrCreateModel(
        modelName: String,
        taskKey: String,
        schema: Schema,
    ): GenerativeModel {
        val cacheKey = "$taskKey::$modelName"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                }
            )
        }
    }

    private suspend fun <T> executeWithModelFailover(
        taskKey: String,
        schema: Schema,
        prompt: String,
        perAttemptTimeoutMs: Long = 28_000L,
        initialStatus: String = "Building your personal plan...",
        onStatusUpdate: (String) -> Unit = {},
        parser: (JSONObject) -> T,
    ): T {
        var lastError: Throwable? = null

        for ((index, modelName) in modelCascade.withIndex()) {
            try {
                if (index == 0) {
                    onStatusUpdate(initialStatus)
                } else {
                    onStatusUpdate("Busy right now — switching to a backup server...")
                }

                val model = getOrCreateModel(modelName, taskKey, schema)
                val response = withTimeout(perAttemptTimeoutMs) {
                    model.generateContent(prompt)
                }
                val raw = response.text
                if (raw.isNullOrBlank()) {
                    throw IllegalStateException("Empty response from server.")
                }
                return parser(JSONObject(raw))
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "[$taskKey] Engine $modelName timed out, failing over...", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "[$taskKey] Engine $modelName failed (${e.message}), failing over...", e)
                lastError = e
            }

            if (index < modelCascade.lastIndex) {
                delay(250L)
            }
        }

        Log.e(TAG, "[$taskKey] All engines in failover cascade exhausted", lastError)
        throw IllegalStateException(
            "Servers are busy right now. Please tap again in a moment."
        )
    }

    suspend fun generateSixtyDayPlan(
        userId: String,
        displayName: String,
        hobbies: List<String>,
        values: List<String>,
        interests: List<String>,
        mainGoal: String,
        targetDays: Int = 60,
        age: Long = 25L,
        gender: GenderOption = GenderOption.OTHER,
        heightCm: Long = 170L,
        weightKg: Double = 70.0,
        targetWeightKg: Double = 70.0,
        intensity: CommitmentIntensity,
        onStatusUpdate: (String) -> Unit = {},
    ): GeneratedSixtyDayPlan {
        val safeTargetDays = targetDays.coerceIn(10, 120)
        val checkpointCount = ((safeTargetDays + 9) / 10).coerceIn(1, 12)
        val checkpointRanges = (0 until checkpointCount).map { idx ->
            val startDay = idx * 10 + 1
            val endDay = min((idx + 1) * 10, safeTargetDays)
            "Days $startDay-$endDay"
        }
        val wellness = calculateWellnessEstimate(
            age = age,
            genderKey = gender.key,
            heightCm = heightCm,
            weightKg = weightKg,
            targetWeightKg = targetWeightKg,
            intensityKey = intensity.key,
        )
        val wellnessSummary = when (wellness.mode) {
            WeightGoalMode.LOSS -> "Lose weight from $weightKg kg to $targetWeightKg kg (~${wellness.dailyTargetCalories} kcal/day)"
            WeightGoalMode.GAIN -> "Gain weight from $weightKg kg to $targetWeightKg kg (~${wellness.dailyTargetCalories} kcal/day)"
            WeightGoalMode.MAINTAIN -> "Maintain weight around $weightKg kg (~${wellness.dailyTargetCalories} kcal/day)"
        }

        val prompt = """
            You are a friendly, down-to-earth goal coach for Better Life, a simple personal goal and habit app.
            Use clear, everyday English. Avoid sci-fi, fantasy, cosmic, or dramatic words.
            Create a practical $safeTargetDays-day plan centered on the user's ONE Main Goal while supporting Health, Mindset, and Motivation.
            User profile:
            - Name: $displayName
            - ONE Main Goal: $mainGoal
            - Chosen Timeline: $safeTargetDays days ($checkpointCount road checkpoints, 10 days per checkpoint)
            - Body & Wellness Focus: Age $age, ${gender.label}, ${heightCm}cm, $wellnessSummary
            - Hobbies: ${hobbies.joinToString(", ")}
            - Core Values: ${values.joinToString(", ")}
            - Interests: ${interests.joinToString(", ")}
            - Daily Pace: ${intensity.label} (${intensity.subtitle})

            Requirements:
            1. Keep the ONE Main Goal as the main focus of every checkpoint.
            2. Clearly explain in simple words what the user will achieve and improve in $safeTargetDays days.
            3. Create EXACTLY $checkpointCount road checkpoints (10 days each): ${checkpointRanges.joinToString(", ")}.
            4. Create 4 easy-to-do daily habits: strictly one each for main_goal, health, mindset, motivation, inspired by their hobbies/values/interests and wellness focus.
            5. Create a warm starter badge celebrating their Day 1 start.
        """.trimIndent()

        return executeWithModelFailover(
            taskKey = "plan",
            schema = planSchema,
            prompt = prompt,
            onStatusUpdate = onStatusUpdate,
        ) { json ->
            val outcomesArr = json.getJSONArray("projectedOutcomes")
            val outcomes = (0 until outcomesArr.length()).map { outcomesArr.getString(it) }

            val phasesArr = json.getJSONArray("phases")
            val parsedPhases = (0 until phasesArr.length()).map { i ->
                val p = phasesArr.getJSONObject(i)
                val msArr = p.getJSONArray("keyMilestones")
                val milestones = (0 until msArr.length()).map { msArr.getString(it) }
                RoadmapPhase(
                    userId = userId,
                    phaseNumber = (i + 1).toLong(),
                    dayRangeLabel = checkpointRanges.getOrElse(i) {
                        p.optString("dayRangeLabel", "Days ${i * 10 + 1}-${(i + 1) * 10}")
                    },
                    title = p.getString("title"),
                    focusArea = p.getString("focusArea"),
                    expectedAchievement = p.getString("expectedAchievement"),
                    keyMilestones = milestones,
                    dailyFocusTemplate = p.getString("dailyFocusTemplate"),
                )
            }

            // Guarantee exact 10-day checkpoints matching the chosen targetDays
            val normalizedPhases = (0 until checkpointCount).map { idx ->
                val expectedRange = checkpointRanges[idx]
                val existing = parsedPhases.getOrNull(idx)
                if (existing != null) {
                    existing.copy(
                        phaseNumber = (idx + 1).toLong(),
                        dayRangeLabel = expectedRange,
                    )
                } else {
                    RoadmapPhase(
                        userId = userId,
                        phaseNumber = (idx + 1).toLong(),
                        dayRangeLabel = expectedRange,
                        title = "Checkpoint ${idx + 1}",
                        focusArea = mainGoal.take(120),
                        expectedAchievement = "Complete 10 more steady days toward $mainGoal.",
                        keyMilestones = listOf(
                            "Stay consistent across $expectedRange",
                            "Finish daily habits and challenges",
                            "Review progress and keep momentum",
                        ),
                        dailyFocusTemplate = "One focused daily session on your main goal plus your health habit.",
                    )
                }
            }

            val habitsArr = json.getJSONArray("habits")
            val habits = (0 until habitsArr.length()).map { i ->
                val h = habitsArr.getJSONObject(i)
                HabitItem(
                    userId = userId,
                    title = h.getString("title"),
                    pillar = HabitPillar.fromKey(h.optString("pillar", "main_goal")).key,
                    microAction = h.getString("microAction"),
                    auraReward = h.optLong("auraReward", 30L).coerceIn(10L, 100L),
                )
            }

            val b = json.getJSONObject("genesisBadge")
            val genesisBadge = CustomBadge(
                userId = userId,
                title = b.getString("title"),
                lore = b.getString("lore"),
                rarity = BadgeRarity.fromKey(b.optString("rarity", "solar")).key,
                emblemType = BadgeEmblemType.fromKey(b.optString("emblemType", "compass")).key,
                triggerReason = "Day 1 Start",
                auraBonus = b.optLong("auraBonus", 60L).coerceIn(20L, 150L),
            )

            GeneratedSixtyDayPlan(
                targetDays = safeTargetDays,
                visionHeadline = json.getString("visionHeadline"),
                sixtyDayProjection = json.getString("sixtyDayProjection"),
                projectedOutcomes = outcomes,
                phases = normalizedPhases,
                habits = habits,
                genesisBadge = genesisBadge,
            )
        }
    }

    suspend fun generateDailyQuestAndNarrative(
        profile: UserProfile,
        dateKey: String,
        currentPhase: RoadmapPhase?,
        previousQuestTitles: List<String>,
        onStatusUpdate: (String) -> Unit = {},
    ): DailyQuest {
        val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
        val prompt = """
            Write today's simple, encouraging daily note and challenge for ${profile.displayName}.
            Use plain, warm, everyday English (no sci-fi, fantasy, or dramatic words).
            Date: $dateKey | Day ${profile.currentDay} of $safeTargetDays | Aura Level ${profile.auraLevel} | Streak: ${profile.currentStreak} days.
            ONE Main Goal: ${profile.mainGoal}
            Current Checkpoint: ${currentPhase?.dayRangeLabel ?: "Days 1-10"} — ${currentPhase?.title ?: "Getting Started"} (${currentPhase?.focusArea ?: "Daily consistency"})
            Hobbies: ${profile.hobbies.joinToString(", ")}
            Values: ${profile.values.joinToString(", ")}
            Interests: ${profile.interests.joinToString(", ")}
            Do not repeat these past challenges: ${previousQuestTitles.joinToString(", ")}

            Make today's short story relatable to their hobbies and interests, and give one clear, doable challenge that moves them closer to their Main Goal while supporting Health, Mindset, and Motivation.
        """.trimIndent()

        return executeWithModelFailover(
            taskKey = "quest",
            schema = questSchema,
            prompt = prompt,
            onStatusUpdate = onStatusUpdate,
        ) { json ->
            DailyQuest(
                userId = profile.userId,
                dateKey = dateKey,
                dayNumber = profile.currentDay.coerceIn(1L, safeTargetDays),
                eventTitle = json.getString("eventTitle"),
                eventNarrative = json.getString("eventNarrative"),
                challengeTitle = json.getString("challengeTitle"),
                challengePrompt = json.getString("challengePrompt"),
                healthTip = json.getString("healthTip"),
                mindsetAnchor = json.getString("mindsetAnchor"),
                auraReward = json.optLong("auraReward", 120L).coerceIn(50L, 300L),
                questStatus = "active",
                reflectionNote = "",
            )
        }
    }

    suspend fun generateCustomBadge(
        profile: UserProfile,
        triggerReason: String,
        reflectionNote: String,
    ): CustomBadge {
        val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
        val prompt = """
            Create a unique, meaningful custom badge for ${profile.displayName} in plain, warm English (no fantasy or sci-fi jargon).
            Main Goal: ${profile.mainGoal}
            Values: ${profile.values.joinToString(", ")} | Hobbies: ${profile.hobbies.joinToString(", ")}
            Day ${profile.currentDay}/$safeTargetDays | Streak: ${profile.currentStreak} days | Aura Level: ${profile.auraLevel}
            Completed: $triggerReason
            User Note: ${reflectionNote.ifBlank { "Completed today's step." }}

            Use higher tier (celestial or mythic) if streak >= 7 or day >= 20, otherwise radiant or solar.
        """.trimIndent()

        return executeWithModelFailover(
            taskKey = "badge",
            schema = badgeSchema,
            prompt = prompt,
        ) { json ->
            CustomBadge(
                userId = profile.userId,
                title = json.getString("title"),
                lore = json.getString("lore"),
                rarity = BadgeRarity.fromKey(json.optString("rarity", "solar")).key,
                emblemType = BadgeEmblemType.fromKey(json.optString("emblemType", "star")).key,
                triggerReason = triggerReason,
                auraBonus = json.optLong("auraBonus", 75L).coerceIn(25L, 200L),
            )
        }
    }

    suspend fun generateLeaderboardPulse(
        profile: UserProfile,
        rank: Int,
        totalCompetitors: Int,
        topRivalName: String?,
        topRivalLevel: Long?,
    ): LeaderboardPulse {
        val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
        val rivalClause = if (topRivalName != null && topRivalLevel != null) {
            "Current leader is $topRivalName at Aura Level $topRivalLevel."
        } else {
            "They are currently leading the Aura Leaderboard."
        }
        val prompt = """
            Write a short, friendly leaderboard update for ${profile.displayName} in simple everyday words.
            Stats: Rank #$rank of $totalCompetitors | Aura Level ${profile.auraLevel} (${profile.auraXp} pts) | Streak ${profile.currentStreak} days | Day ${profile.currentDay}/$safeTargetDays.
            Main Goal: ${profile.mainGoal}
            $rivalClause
            Keep it upbeat, friendly, and easy to read.
        """.trimIndent()

        return executeWithModelFailover(
            taskKey = "pulse",
            schema = pulseSchema,
            prompt = prompt,
            perAttemptTimeoutMs = 20_000L,
        ) { json ->
            LeaderboardPulse(
                headline = json.getString("headline"),
                competitiveNarrative = json.getString("competitiveNarrative"),
                accountabilityPrompt = json.getString("accountabilityPrompt"),
            )
        }
    }

    suspend fun analyzeFoodEntry(
        foodDescription: String,
        mealType: MealType,
        onStatusUpdate: (String) -> Unit = {},
    ): FoodAnalysisResult {
        val cleaned = foodDescription.trim().take(240)
        val prompt = """
            You are a practical nutrition calculator for Better Life.
            Estimate realistic total calories and macronutrients (protein, carbs, fats, dietary fiber) for the user's logged food item(s).
            Meal time: ${mealType.label}
            Food eaten: "$cleaned"

            Rules:
            - Use standard serving sizes if quantities are omitted, or multiply accurately when quantities are specified (e.g., "2 eggs", "1 cup rice", "250g chicken").
            - Make sure calories align roughly with (protein*4 + carbs*4 + fat*9).
            - Return a clean short mealName (2-5 words) and a helpful 2-word nutritionTag (e.g. "High Protein", "Carb Fuel", "Balanced Meal", "Light Snack").
        """.trimIndent()

        return executeWithModelFailover(
            taskKey = "food",
            schema = foodSchema,
            prompt = prompt,
            perAttemptTimeoutMs = 20_000L,
            initialStatus = "Calculating calories & macros...",
            onStatusUpdate = onStatusUpdate,
        ) { json ->
            val p = json.optLong("proteinGrams", 0L).coerceIn(0L, 1000L)
            val c = json.optLong("carbsGrams", 0L).coerceIn(0L, 1000L)
            val f = json.optLong("fatGrams", 0L).coerceIn(0L, 1000L)
            val fiber = json.optLong("fiberGrams", 0L).coerceIn(0L, 500L)
            val macroCals = (p * 4L + c * 4L + f * 9L).coerceIn(10L, 10000L)
            val cals = json.optLong("calories", macroCals).coerceIn(0L, 10000L)
            FoodAnalysisResult(
                mealName = json.optString("mealName", cleaned.take(40)).trim().ifBlank { cleaned.take(40) }.take(120),
                calories = cals,
                proteinGrams = p,
                carbsGrams = c,
                fatGrams = f,
                fiberGrams = fiber,
                nutritionTag = json.optString("nutritionTag", "Logged Meal").trim().ifBlank { "Logged Meal" }.take(40),
            )
        }
    }

    private companion object {
        const val TAG = "PurposeEngine"
    }
}
