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
import com.example.data.firebase.AppCheckDiagnostics
import com.example.data.firebase.probeAppCheckDiagnostic
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.Locale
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

class PurposeAiService(
    private val personalKeyStore: PersonalAiKeyStore? = null,
) {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    suspend fun testPersonalApiKey(rawKey: String): Result<Unit> {
        val cleaned = rawKey.trim().replace(Regex("\\s+"), "")
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("Please paste your API key first."))
        }
        if (!cleaned.startsWith("AIza") || cleaned.length < 25) {
            return Result.failure(
                IllegalArgumentException(
                    "That doesn't look like a Google AI key yet — make sure it starts with \"AIza\"."
                )
            )
        }
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12_000
                    readTimeout = 12_000
                    setRequestProperty("x-goog-api-key", cleaned)
                }
                val code = connection.responseCode
                if (code in 200..299) {
                    Result.success(Unit)
                } else {
                    val errBody = runCatching {
                        connection.errorStream?.bufferedReader()?.use { it.readText() }
                    }.getOrNull().orEmpty()
                    val apiMsg = extractRestErrorMessage(errBody)
                    val friendly = when (code) {
                        400, 401, 403 -> "Key rejected by Google AI ($apiMsg). Double-check that you copied the full key."
                        else -> "Verification returned HTTP $code ($apiMsg). Please try again."
                    }
                    Result.failure(IllegalStateException(friendly))
                }
            } catch (e: IOException) {
                Result.failure(
                    IllegalStateException("Check your internet connection and tap Save & Activate again.")
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(scrubInternalBranding(e.message ?: "Could not verify key."))
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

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
        level: ThinkingLevel,
        taskKey: String,
        schema: Schema,
        maxTokens: Int,
    ): GenerativeModel {
        val cacheKey = "$taskKey::$modelName"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                    maxOutputTokens = maxTokens
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            )
        }
    }

    private fun isTransientAiFailure(error: Exception): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException) {
            return true
        }
        if (error is ServerException) {
            val message = error.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || "appcheck" in message || "recaptcha" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun scrubInternalBranding(raw: String): String =
        raw.replace(Regex("(?i)\\b(?:gemini|vertex(?:\\s+ai)?|generative\\s+ai|generativemodel)\\b"), "service")
            .replace(Regex("\\s+"), " ")
            .trim()

    private suspend fun buildDiagnosticException(
        taskKey: String,
        error: Throwable,
    ): IllegalStateException {
        val raw = (error.message ?: error.localizedMessage ?: error.javaClass.simpleName).trim()
        val lower = raw.lowercase(Locale.US)
        val isAppCheckSuspect = "403" in lower ||
            "app check" in lower ||
            "appcheck" in lower ||
            "attestation" in lower ||
            "recaptcha" in lower ||
            "permission" in lower ||
            "forbidden" in lower ||
            "unauthenticated" in lower ||
            AppCheckDiagnostics.initError != null ||
            !AppCheckDiagnostics.isProviderInstalled

        val appCheckProbe = if (isAppCheckSuspect) probeAppCheckDiagnostic() else null
        val cleanedRaw = scrubInternalBranding(raw)

        val userMessage = when {
            appCheckProbe != null || "app check" in lower || "appcheck" in lower || "attestation" in lower || "recaptcha" in lower || "403" in lower -> {
                val detail = appCheckProbe ?: cleanedRaw.ifBlank { "HTTP 403 attestation failure" }
                "App verification failed (${AppCheckDiagnostics.mode}): $detail. Verify reCAPTCHA Enterprise in Firebase Console -> App Check for this app."
            }
            error is TimeoutCancellationException || error is RequestTimeoutException -> {
                "Request timed out after primary and backup attempts. Check your internet connection and tap to retry."
            }
            error is ResponseStoppedException -> {
                "Response was cut short before finishing ($cleanedRaw). Please try again."
            }
            error is IOException || "unable to resolve host" in lower || "failed to connect" in lower || "network" in lower -> {
                "Network error: ${cleanedRaw.ifBlank { "Unable to reach servers" }}. Check your internet connection and try again."
            }
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) -> {
                "Request rejected by server: $cleanedRaw"
            }
            isTransientAiFailure(error as? Exception ?: Exception(raw)) -> {
                "Service temporarily busy ($cleanedRaw). Please try again in a moment."
            }
            cleanedRaw.isNotBlank() -> {
                "Could not complete $taskKey: $cleanedRaw"
            }
            else -> {
                "Could not complete $taskKey (${error.javaClass.simpleName}). Please try again."
            }
        }
        return IllegalStateException(userMessage, error)
    }

    private fun restSchemaForTask(taskKey: String): JSONObject = when (taskKey) {
        "plan" -> jsonObjectOf(
            "type" to "OBJECT",
            "properties" to jsonObjectOf(
                "visionHeadline" to restStringSchema("Punchy 3-5 word goal headline"),
                "sixtyDayProjection" to restStringSchema("1 short sentence (max 15 words) of what they will achieve"),
                "projectedOutcomes" to jsonObjectOf(
                    "type" to "ARRAY",
                    "description" to "4 crisp outcome chips, 3-6 words each",
                    "items" to restStringSchema(),
                ),
                "phases" to jsonObjectOf(
                    "type" to "ARRAY",
                    "description" to "Ordered 10-day road checkpoints covering Days 1-10, Days 11-20, up to full goal duration",
                    "items" to jsonObjectOf(
                        "type" to "OBJECT",
                        "properties" to jsonObjectOf(
                            "phaseNumber" to restIntSchema("Checkpoint number starting at 1"),
                            "dayRangeLabel" to restStringSchema("10-day range e.g. Days 1-10"),
                            "title" to restStringSchema("Short 2-4 word checkpoint title"),
                            "focusArea" to restStringSchema("2-5 word core focus"),
                            "expectedAchievement" to restStringSchema("Short 4-8 word outcome"),
                            "keyMilestones" to jsonObjectOf(
                                "type" to "ARRAY",
                                "description" to "3 crisp milestones, 4-7 words each",
                                "items" to restStringSchema(),
                            ),
                            "dailyFocusTemplate" to restStringSchema("Short 4-7 word daily cue"),
                        ),
                        "required" to jsonArrayOf(
                            "phaseNumber",
                            "dayRangeLabel",
                            "title",
                            "focusArea",
                            "expectedAchievement",
                            "keyMilestones",
                            "dailyFocusTemplate",
                        ),
                    ),
                ),
                "habits" to jsonObjectOf(
                    "type" to "ARRAY",
                    "description" to "Exactly 4 simple daily habits: one each for main_goal, health, mindset, motivation",
                    "items" to jsonObjectOf(
                        "type" to "OBJECT",
                        "properties" to jsonObjectOf(
                            "title" to restStringSchema("2-4 word actionable habit title"),
                            "pillar" to restEnumSchema(
                                listOf("main_goal", "health", "mindset", "motivation"),
                                "Growth pillar",
                            ),
                            "microAction" to restStringSchema("Short 5-10 word micro-action"),
                            "auraReward" to restIntSchema("Aura XP reward between 20 and 50"),
                        ),
                        "required" to jsonArrayOf("title", "pillar", "microAction", "auraReward"),
                    ),
                ),
                "genesisBadge" to jsonObjectOf(
                    "type" to "OBJECT",
                    "properties" to jsonObjectOf(
                        "title" to restStringSchema("2-4 word uplifting badge title"),
                        "lore" to restStringSchema("1 short encouraging sentence under 14 words"),
                        "rarity" to restEnumSchema(listOf("radiant", "solar", "celestial", "mythic")),
                        "emblemType" to restEnumSchema(listOf("compass", "crown", "phoenix", "prism", "lotus", "star")),
                        "auraBonus" to restIntSchema("Bonus points between 40 and 100"),
                    ),
                    "required" to jsonArrayOf("title", "lore", "rarity", "emblemType", "auraBonus"),
                ),
            ),
            "required" to jsonArrayOf(
                "visionHeadline",
                "sixtyDayProjection",
                "projectedOutcomes",
                "phases",
                "habits",
                "genesisBadge",
            ),
        )
        "quest" -> jsonObjectOf(
            "type" to "OBJECT",
            "properties" to jsonObjectOf(
                "eventTitle" to restStringSchema("Punchy 3-5 word title for today's boost"),
                "eventNarrative" to restStringSchema("1 short motivating sentence (max 16 words) tying their goal and hobby together"),
                "challengeTitle" to restStringSchema("Short 3-5 word challenge title"),
                "challengePrompt" to restStringSchema("Clear 1-sentence action step (max 16 words) for today"),
                "healthTip" to restStringSchema("Crisp 4-8 word health tip"),
                "mindsetAnchor" to restStringSchema("Crisp 4-8 word calm mindset cue"),
                "auraReward" to restIntSchema("Aura points reward between 90 and 180"),
            ),
            "required" to jsonArrayOf(
                "eventTitle",
                "eventNarrative",
                "challengeTitle",
                "challengePrompt",
                "healthTip",
                "mindsetAnchor",
                "auraReward",
            ),
        )
        "badge" -> jsonObjectOf(
            "type" to "OBJECT",
            "properties" to jsonObjectOf(
                "title" to restStringSchema("Short 2-4 word badge title"),
                "lore" to restStringSchema("1 short celebratory sentence under 14 words"),
                "rarity" to restEnumSchema(listOf("radiant", "solar", "celestial", "mythic")),
                "emblemType" to restEnumSchema(listOf("compass", "crown", "phoenix", "prism", "lotus", "star")),
                "auraBonus" to restIntSchema("Bonus Aura points between 40 and 150"),
            ),
            "required" to jsonArrayOf("title", "lore", "rarity", "emblemType", "auraBonus"),
        )
        "pulse" -> jsonObjectOf(
            "type" to "OBJECT",
            "properties" to jsonObjectOf(
                "headline" to restStringSchema("Short 3-5 word leaderboard headline"),
                "competitiveNarrative" to restStringSchema("1 short motivating sentence (max 15 words) about rank and streak"),
                "accountabilityPrompt" to restStringSchema("Short 1-line check-in note under 12 words"),
            ),
            "required" to jsonArrayOf("headline", "competitiveNarrative", "accountabilityPrompt"),
        )
        else -> jsonObjectOf(
            "type" to "OBJECT",
            "properties" to jsonObjectOf(
                "mealName" to restStringSchema("Short clean dish name, 2-5 words"),
                "calories" to restIntSchema("Realistic estimated total calories (kcal) between 10 and 4500"),
                "proteinGrams" to restIntSchema("Estimated protein in grams (0-400)"),
                "carbsGrams" to restIntSchema("Estimated carbohydrates in grams (0-600)"),
                "fatGrams" to restIntSchema("Estimated fat in grams (0-300)"),
                "fiberGrams" to restIntSchema("Estimated dietary fiber in grams (0-120)"),
                "nutritionTag" to restStringSchema("Short 2-word nutrition highlight e.g. High Protein, Light Meal"),
            ),
            "required" to jsonArrayOf(
                "mealName",
                "calories",
                "proteinGrams",
                "carbsGrams",
                "fatGrams",
                "fiberGrams",
                "nutritionTag",
            ),
        )
    }

    private fun extractRestErrorMessage(errorBody: String): String {
        if (errorBody.isBlank()) return "Unknown server error"
        return runCatching {
            val errObj = JSONObject(errorBody).optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty().trim()
            scrubInternalBranding(msg).ifBlank { "Server error" }
        }.getOrElse {
            scrubInternalBranding(errorBody.take(180))
        }
    }

    private class RestApiException(
        val statusCode: Int,
        message: String,
    ) : Exception(message)

    private suspend fun <T> callRestGenerateContent(
        apiKey: String,
        modelName: String,
        taskKey: String,
        prompt: String,
        maxTokens: Int,
        timeoutMs: Long,
        parser: (JSONObject) -> T,
    ): T = withTimeout(timeoutMs) {
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = timeoutMs.toInt()
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("x-goog-api-key", apiKey)
                }

                val requestPayload = jsonObjectOf(
                    "contents" to JSONArray().put(
                        jsonObjectOf(
                            "role" to "user",
                            "parts" to JSONArray().put(jsonObjectOf("text" to prompt)),
                        )
                    ),
                    "generationConfig" to jsonObjectOf(
                        "responseMimeType" to "application/json",
                        "responseSchema" to restSchemaForTask(taskKey),
                        "maxOutputTokens" to maxTokens,
                    ),
                )

                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(requestPayload.toString())
                }

                val statusCode = connection.responseCode
                if (statusCode in 200..299) {
                    val rawBody = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val root = JSONObject(rawBody)
                    val candidates = root.optJSONArray("candidates")
                        ?: throw IllegalStateException("Server returned no candidates.")
                    val firstCandidate = candidates.optJSONObject(0)
                        ?: throw IllegalStateException("Server returned an empty response.")
                    val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
                    val textBuilder = StringBuilder()
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            textBuilder.append(parts.optJSONObject(i)?.optString("text").orEmpty())
                        }
                    }
                    val cleanedJson = textBuilder.toString()
                        .trim()
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()
                    if (cleanedJson.isBlank()) {
                        throw IllegalStateException("Server returned an empty JSON response.")
                    }
                    parser(JSONObject(cleanedJson))
                } else {
                    val errorBody = runCatching {
                        connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull().orEmpty()
                    val apiMsg = extractRestErrorMessage(errorBody)
                    throw RestApiException(statusCode, apiMsg)
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private suspend fun <T> executeViaPersonalApiKey(
        apiKey: String,
        taskKey: String,
        prompt: String,
        maxTokens: Int,
        initialStatus: String,
        onStatusUpdate: (String) -> Unit,
        parser: (JSONObject) -> T,
    ): T {
        fun isTransientRest(error: Exception): Boolean = when (error) {
            is SocketTimeoutException, is TimeoutCancellationException -> true
            is RestApiException -> error.statusCode == 429 || error.statusCode in 500..599
            else -> false
        }

        fun formatRestFailure(error: Throwable): IllegalStateException {
            return when (error) {
                is RestApiException -> {
                    when (error.statusCode) {
                        400, 401, 403 -> IllegalStateException(
                            "Your personal API key was rejected (${error.message}). Open Setup Free AI Key to check or replace it.",
                            error,
                        )
                        429 -> IllegalStateException(
                            "Your personal API key reached its temporary rate limit (${error.message}). Wait a few seconds and tap retry.",
                            error,
                        )
                        else -> IllegalStateException(
                            "Server returned HTTP ${error.statusCode}: ${error.message}",
                            error,
                        )
                    }
                }
                is TimeoutCancellationException, is SocketTimeoutException -> IllegalStateException(
                    "Request timed out using your personal key. Check your internet connection and tap to retry.",
                    error,
                )
                is IOException -> IllegalStateException(
                    "Network error: unable to reach Google AI servers. Check your internet connection.",
                    error,
                )
                else -> IllegalStateException(
                    "Could not complete $taskKey: ${scrubInternalBranding(error.message ?: error.javaClass.simpleName)}",
                    error,
                )
            }
        }

        try {
            onStatusUpdate(initialStatus)
            return callRestGenerateContent(
                apiKey = apiKey,
                modelName = REST_PRIMARY_MODEL,
                taskKey = taskKey,
                prompt = prompt,
                maxTokens = maxTokens,
                timeoutMs = PRIMARY_TIMEOUT_MS,
                parser = parser,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (!isTransientRest(e)) {
                Log.e(TAG, "[$taskKey] Personal API key primary failed (non-transient): ${e.message}", e)
                throw formatRestFailure(e)
            }
            Log.w(TAG, "[$taskKey] Personal API key primary transient failure (${e.message}); trying fallback", e)
        }

        return try {
            onStatusUpdate("Switching to fast backup server...")
            callRestGenerateContent(
                apiKey = apiKey,
                modelName = REST_FALLBACK_MODEL,
                taskKey = taskKey,
                prompt = prompt,
                maxTokens = maxTokens,
                timeoutMs = FALLBACK_TIMEOUT_MS,
                parser = parser,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "[$taskKey] Personal API key fallback failed: ${e.message}", e)
            throw formatRestFailure(e)
        }
    }

    private suspend fun <T> executeWithModelFailover(
        taskKey: String,
        schema: Schema,
        prompt: String,
        maxTokens: Int = 4096,
        initialStatus: String = "Building your personal plan...",
        onStatusUpdate: (String) -> Unit = {},
        parser: (JSONObject) -> T,
    ): T {
        val personalKey = personalKeyStore?.getApiKey()
        if (!personalKey.isNullOrBlank()) {
            return executeViaPersonalApiKey(
                apiKey = personalKey,
                taskKey = taskKey,
                prompt = prompt,
                maxTokens = maxTokens,
                initialStatus = initialStatus,
                onStatusUpdate = onStatusUpdate,
                parser = parser,
            )
        }

        val primaryModel = getOrCreateModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            taskKey = taskKey,
            schema = schema,
            maxTokens = maxTokens,
        )
        val fallbackModel = getOrCreateModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            taskKey = taskKey,
            schema = schema,
            maxTokens = maxTokens,
        )

        suspend fun runStream(model: GenerativeModel, timeoutMs: Long): T {
            val raw = withTimeout(timeoutMs) {
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (raw.isBlank()) {
                throw IllegalStateException("Server returned an empty response.")
            }
            return parser(JSONObject(raw))
        }

        try {
            onStatusUpdate(initialStatus)
            return runStream(primaryModel, PRIMARY_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "[$taskKey] Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to backup", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "[$taskKey] Non-transient error on primary model: ${e.message}", e)
                throw buildDiagnosticException(taskKey, e)
            }
            Log.w(TAG, "[$taskKey] Transient failure on primary model (${e.message}); switching to backup", e)
        }

        return try {
            onStatusUpdate("Switching to fast backup server...")
            runStream(fallbackModel, FALLBACK_TIMEOUT_MS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "[$taskKey] Backup model also failed: ${e.message}", e)
            throw buildDiagnosticException(taskKey, e)
        }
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
            maxTokens = 8192,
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

    companion object {
        private const val TAG = "PurposeEngine"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val REST_PRIMARY_MODEL = "gemini-2.5-flash"
        private const val REST_FALLBACK_MODEL = "gemini-2.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        fun isAppCheckOrKeyError(message: String?): Boolean {
            if (message.isNullOrBlank()) return false
            val lower = message.lowercase(Locale.US)
            return "app verification" in lower ||
                "app check" in lower ||
                "appcheck" in lower ||
                "recaptcha" in lower ||
                "403" in lower ||
                "api key" in lower ||
                "personal api key" in lower
        }

        private fun jsonObjectOf(vararg pairs: Pair<String, Any>): JSONObject =
            JSONObject().apply {
                for ((k, v) in pairs) put(k, v)
            }

        private fun jsonArrayOf(vararg items: Any): JSONArray =
            JSONArray().apply {
                for (item in items) put(item)
            }

        private fun restStringSchema(description: String? = null): JSONObject =
            JSONObject().apply {
                put("type", "STRING")
                if (!description.isNullOrBlank()) put("description", description)
            }

        private fun restIntSchema(description: String? = null): JSONObject =
            JSONObject().apply {
                put("type", "INTEGER")
                if (!description.isNullOrBlank()) put("description", description)
            }

        private fun restEnumSchema(values: List<String>, description: String? = null): JSONObject =
            JSONObject().apply {
                put("type", "STRING")
                put("enum", JSONArray().apply { values.forEach { put(it) } })
                if (!description.isNullOrBlank()) put("description", description)
            }

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
