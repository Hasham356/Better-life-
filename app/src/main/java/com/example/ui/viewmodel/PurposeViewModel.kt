package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeneratedSixtyDayPlan
import com.example.data.ai.LeaderboardPulse
import com.example.data.ai.PersonalAiKeyStore
import com.example.data.ai.PurposeAiService
import com.example.data.firebase.PurposeRepository
import com.example.data.model.AccountabilityPost
import com.example.data.model.CommitmentIntensity
import com.example.data.model.CustomBadge
import com.example.data.model.DailyQuest
import com.example.data.model.FoodLogEntry
import com.example.data.model.GenderOption
import com.example.data.model.HabitItem
import com.example.data.model.LeaderboardCheer
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MealType
import com.example.data.model.RoadmapPhase
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PurposeDashboardData(
    val profile: UserProfile?,
    val phases: List<RoadmapPhase>,
    val habits: List<HabitItem>,
    val quests: List<DailyQuest>,
    val badges: List<CustomBadge>,
    val foodLogs: List<FoodLogEntry> = emptyList(),
)

class PurposeViewModel(
    private val repository: PurposeRepository,
    private val aiService: PurposeAiService,
    private val personalKeyStore: PersonalAiKeyStore,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    val todayDateKey: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun sanitizeMessage(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return fallback
        val scrubbed = trimmed
            .replace(Regex("(?i)\\b(?:gemini|vertex(?:\\s+ai)?|generative\\s+ai|generativemodel)\\b"), "service")
            .replace(Regex("\\s+"), " ")
            .trim()
        return scrubbed.ifBlank { fallback }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(sanitizeMessage(rootError.message, "Failed to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private val coreDashboardFlow: Flow<PurposeDashboardData> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeRoadmapPhases(currentUserId),
        repository.observeHabits(currentUserId),
        repository.observeDailyQuests(currentUserId),
        repository.observeBadges(currentUserId),
    ) { profile, phases, habits, quests, badges ->
        PurposeDashboardData(profile, phases, habits, quests, badges)
    }

    val dashboardState: StateFlow<UiState<PurposeDashboardData>> = combine(
        coreDashboardFlow,
        repository.observeFoodLogs(currentUserId),
    ) { core, foodLogs ->
        core.copy(foodLogs = foodLogs)
    }.toUiState("purpose dashboard")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId).toUiState("leaderboard")

    val incomingCheersState: StateFlow<UiState<List<LeaderboardCheer>>> =
        repository.observeIncomingCheers(currentUserId).toUiState("incoming cheers")

    val accountabilityPostsState: StateFlow<UiState<List<AccountabilityPost>>> =
        repository.observeAccountabilityPosts(currentUserId).toUiState("accountability feed")

    private val _planPreviewState = MutableStateFlow<UiState<GeneratedSixtyDayPlan>?>(null)
    val planPreviewState: StateFlow<UiState<GeneratedSixtyDayPlan>?> = _planPreviewState.asStateFlow()

    private val _generationStatus = MutableStateFlow("Building your personal plan...")
    val generationStatus: StateFlow<String> = _generationStatus.asStateFlow()

    private val _dailyQuestGenState = MutableStateFlow<UiState<DailyQuest>?>(null)
    val dailyQuestGenState: StateFlow<UiState<DailyQuest>?> = _dailyQuestGenState.asStateFlow()

    private val _unlockedBadgePopup = MutableStateFlow<CustomBadge?>(null)
    val unlockedBadgePopup: StateFlow<CustomBadge?> = _unlockedBadgePopup.asStateFlow()

    private val _leaderboardPulseState = MutableStateFlow<UiState<LeaderboardPulse>?>(null)
    val leaderboardPulseState: StateFlow<UiState<LeaderboardPulse>?> = _leaderboardPulseState.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val _isAnalyzingFood = MutableStateFlow(false)
    val isAnalyzingFood: StateFlow<Boolean> = _isAnalyzingFood.asStateFlow()

    private val _foodStatus = MutableStateFlow("")
    val foodStatus: StateFlow<String> = _foodStatus.asStateFlow()

    val hasPersonalKey: StateFlow<Boolean> = personalKeyStore.hasPersonalKey
    val maskedKeyPreview: StateFlow<String?> = personalKeyStore.maskedKeyPreview

    private val _isVerifyingPersonalKey = MutableStateFlow(false)
    val isVerifyingPersonalKey: StateFlow<Boolean> = _isVerifyingPersonalKey.asStateFlow()

    private val _personalKeyError = MutableStateFlow<String?>(null)
    val personalKeyError: StateFlow<String?> = _personalKeyError.asStateFlow()

    private var lastRequestedDateKey: String? = null

    fun clearActionError() {
        _actionError.value = null
    }

    fun clearPersonalKeyError() {
        _personalKeyError.value = null
    }

    fun saveAndVerifyPersonalKey(rawKey: String, onSuccess: () -> Unit) {
        if (_isVerifyingPersonalKey.value) return
        val formatCheck = personalKeyStore.validateFormat(rawKey)
        val cleaned = formatCheck.getOrElse { err ->
            _personalKeyError.value = err.message ?: "Please enter a valid Google AI Studio key."
            return
        }
        viewModelScope.launch {
            _isVerifyingPersonalKey.value = true
            _personalKeyError.value = null
            val testResult = aiService.testPersonalApiKey(cleaned)
            testResult.onSuccess {
                val saveRes = personalKeyStore.saveApiKey(cleaned)
                saveRes.onSuccess {
                    if (_planPreviewState.value is UiState.Error) {
                        _planPreviewState.value = null
                    }
                    if (_dailyQuestGenState.value is UiState.Error) {
                        _dailyQuestGenState.value = null
                    }
                    _actionError.value = null
                    _isVerifyingPersonalKey.value = false
                    onSuccess()
                }.onFailure { err ->
                    _personalKeyError.value = err.message ?: "Could not save key on device."
                    _isVerifyingPersonalKey.value = false
                }
            }.onFailure { err ->
                _personalKeyError.value = err.message ?: "Key verification failed."
                _isVerifyingPersonalKey.value = false
            }
        }
    }

    fun removePersonalKey() {
        personalKeyStore.clearApiKey()
        _personalKeyError.value = null
    }

    fun dismissUnlockedBadge() {
        _unlockedBadgePopup.value = null
    }

    fun generateOnboardingPlan(
        displayName: String,
        hobbies: List<String>,
        values: List<String>,
        interests: List<String>,
        mainGoal: String,
        targetDays: Int,
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
    ) {
        if (_planPreviewState.value is UiState.Loading) return
        val safeDays = targetDays.coerceIn(10, 120)
        viewModelScope.launch {
            _generationStatus.value = "Building your $safeDays-day plan..."
            _planPreviewState.value = UiState.Loading
            try {
                val safeName = displayName.trim().ifBlank { initialDisplayName.ifBlank { "Friend" } }
                val plan = aiService.generateSixtyDayPlan(
                    userId = currentUserId,
                    displayName = safeName,
                    hobbies = hobbies,
                    values = values,
                    interests = interests,
                    mainGoal = mainGoal.trim(),
                    targetDays = safeDays,
                    age = age,
                    gender = gender,
                    heightCm = heightCm,
                    weightKg = weightKg,
                    targetWeightKg = targetWeightKg,
                    intensity = intensity,
                    onStatusUpdate = { status -> _generationStatus.value = status },
                )
                _planPreviewState.value = UiState.Success(plan)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Onboarding plan generation failed", e)
                _planPreviewState.value = UiState.Error(
                    sanitizeMessage(
                        e.localizedMessage,
                        "Unable to create your $safeDays-day plan right now. Please tap to try again."
                    )
                )
            }
        }
    }

    fun commitPlanAndEnterApp(
        displayName: String,
        hobbies: List<String>,
        values: List<String>,
        interests: List<String>,
        mainGoal: String,
        targetDays: Int,
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
        plan: GeneratedSixtyDayPlan,
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val safeName = displayName.trim().ifBlank { initialDisplayName.ifBlank { "Friend" } }
            val safeDays = targetDays.coerceIn(10, 120).toLong()
            val profile = UserProfile(
                userId = currentUserId,
                displayName = safeName,
                hobbies = hobbies,
                values = values,
                interests = interests,
                mainGoal = mainGoal.trim(),
                targetDays = safeDays,
                age = age.coerceIn(13L, 120L),
                gender = gender.key,
                heightCm = heightCm.coerceIn(100L, 250L),
                weightKg = weightKg.coerceIn(25.0, 350.0),
                startingWeightKg = weightKg.coerceIn(25.0, 350.0),
                targetWeightKg = targetWeightKg.coerceIn(25.0, 350.0),
                commitmentIntensity = intensity.key,
                onboardingDone = true,
                visionHeadline = plan.visionHeadline,
                sixtyDayProjection = plan.sixtyDayProjection,
                projectedOutcomes = plan.projectedOutcomes,
                currentDay = 1L,
                auraXp = plan.genesisBadge.auraBonus,
                auraLevel = 1L,
                currentStreak = 1L,
                longestStreak = 1L,
                lastActiveDate = todayDateKey,
                goalProgress = 4L,
                healthProgress = 6L,
                mindsetProgress = 6L,
                motivationProgress = 10L,
                latestBadgeTitle = plan.genesisBadge.title,
            )
            val result = repository.saveOnboardingBundle(
                profile = profile,
                phases = plan.phases,
                habits = plan.habits,
                firstBadge = plan.genesisBadge,
            )
            _isBusyAction.value = false
            result.onSuccess {
                _planPreviewState.value = null
                _unlockedBadgePopup.value = plan.genesisBadge
            }.onFailure { err ->
                _actionError.value = sanitizeMessage(
                    err.localizedMessage,
                    "Could not save your plan. Please try again."
                )
            }
        }
    }

    fun updateBodyProfile(
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.updateBodyProfile(
                age = age,
                gender = gender.key,
                heightCm = heightCm,
                weightKg = weightKg,
                targetWeightKg = targetWeightKg,
                commitmentIntensity = intensity.key,
            )
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Could not update your stats.")
            }
        }
    }

    fun quickLogWeight(profile: UserProfile, newWeightKg: Double) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.logCurrentWeight(
                newWeightKg = newWeightKg,
                existingStartingWeightKg = profile.startingWeightKg,
                previousWeightKg = profile.weightKg,
            )
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Could not save your weigh-in.")
            }
        }
    }

    fun logFoodItem(foodDescription: String, mealType: MealType) {
        val cleaned = foodDescription.trim()
        if (cleaned.isEmpty() || _isAnalyzingFood.value) return
        viewModelScope.launch {
            _isAnalyzingFood.value = true
            _foodStatus.value = "Calculating calories & macros..."
            try {
                val analysis = aiService.analyzeFoodEntry(
                    foodDescription = cleaned,
                    mealType = mealType,
                    onStatusUpdate = { status -> _foodStatus.value = status },
                )
                val saveRes = repository.addFoodLog(
                    dateKey = todayDateKey,
                    mealType = mealType,
                    foodDescription = cleaned,
                    mealName = analysis.mealName,
                    calories = analysis.calories,
                    proteinGrams = analysis.proteinGrams,
                    carbsGrams = analysis.carbsGrams,
                    fatGrams = analysis.fatGrams,
                    fiberGrams = analysis.fiberGrams,
                    nutritionTag = analysis.nutritionTag,
                )
                saveRes.onFailure { err ->
                    _actionError.value = sanitizeMessage(err.localizedMessage, "Could not save your meal.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Food calorie detection failed", e)
                _actionError.value = sanitizeMessage(
                    e.localizedMessage,
                    "Could not analyze that meal right now. Please try again."
                )
            } finally {
                _isAnalyzingFood.value = false
                _foodStatus.value = ""
            }
        }
    }

    fun deleteFoodLog(logId: String) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.deleteFoodLog(logId)
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Could not remove meal.")
            }
        }
    }

    fun ensureTodayQuestGenerated(data: PurposeDashboardData) {
        val profile = data.profile ?: return
        if (!profile.onboardingDone) return
        val today = todayDateKey
        val existingToday = data.quests.firstOrNull { it.dateKey == today }
        if (existingToday != null) return
        if (lastRequestedDateKey == today && _dailyQuestGenState.value is UiState.Loading) return

        lastRequestedDateKey = today
        generateTodayQuest(profile, data.phases, data.quests)
    }

    fun generateTodayQuest(
        profile: UserProfile,
        phases: List<RoadmapPhase>,
        previousQuests: List<DailyQuest>,
    ) {
        val today = todayDateKey
        val phaseNum = ((profile.currentDay - 1L) / 10L) + 1L
        val currentPhase = phases.firstOrNull { it.phaseNumber == phaseNum } ?: phases.firstOrNull()
        viewModelScope.launch {
            _generationStatus.value = "Creating today's challenge..."
            _dailyQuestGenState.value = UiState.Loading
            try {
                val quest = aiService.generateDailyQuestAndNarrative(
                    profile = profile,
                    dateKey = today,
                    currentPhase = currentPhase,
                    previousQuestTitles = previousQuests.take(5).map { it.challengeTitle },
                    onStatusUpdate = { status -> _generationStatus.value = status },
                )
                val saveRes = repository.saveDailyQuest(quest)
                saveRes.onSuccess {
                    _dailyQuestGenState.value = UiState.Success(quest)
                }.onFailure { err ->
                    _dailyQuestGenState.value = UiState.Error(
                        sanitizeMessage(err.localizedMessage, "Failed to save today's challenge.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily quest generation failed", e)
                _dailyQuestGenState.value = UiState.Error(
                    sanitizeMessage(e.localizedMessage, "Unable to load today's challenge right now.")
                )
            }
        }
    }

    fun completeHabit(habit: HabitItem, profile: UserProfile) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.toggleHabitCompletion(habit, todayDateKey, profile)
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Failed to record habit.")
            }
        }
    }

    fun completeDailyChallenge(
        quest: DailyQuest,
        reflectionNote: String,
        profile: UserProfile,
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            try {
                val badge = aiService.generateCustomBadge(
                    profile = profile,
                    triggerReason = "Day ${quest.dayNumber} Challenge: ${quest.challengeTitle}",
                    reflectionNote = reflectionNote,
                )
                val res = repository.completeDailyQuestAndAwardBadge(
                    quest = quest,
                    reflectionNote = reflectionNote,
                    todayDateKey = todayDateKey,
                    currentProfile = profile,
                    badge = badge,
                )
                res.onSuccess {
                    _unlockedBadgePopup.value = badge
                }.onFailure { err ->
                    _actionError.value = sanitizeMessage(err.localizedMessage, "Failed to complete challenge.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create custom badge", e)
                _actionError.value = sanitizeMessage(
                    e.localizedMessage,
                    "Unable to save your badge right now. Please try again."
                )
            } finally {
                _isBusyAction.value = false
            }
        }
    }

    fun refreshLeaderboardPulse(profile: UserProfile, entries: List<LeaderboardEntry>) {
        if (_leaderboardPulseState.value is UiState.Loading) return
        viewModelScope.launch {
            _leaderboardPulseState.value = UiState.Loading
            try {
                val myIndex = entries.indexOfFirst { it.userId == currentUserId }
                val rank = if (myIndex >= 0) myIndex + 1 else 1
                val topOther = entries.firstOrNull { it.userId != currentUserId }
                val pulse = aiService.generateLeaderboardPulse(
                    profile = profile,
                    rank = rank,
                    totalCompetitors = maxOf(1, entries.size),
                    topRivalName = topOther?.displayName,
                    topRivalLevel = topOther?.auraLevel,
                )
                _leaderboardPulseState.value = UiState.Success(pulse)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Leaderboard update failed", e)
                _leaderboardPulseState.value = UiState.Error(
                    sanitizeMessage(e.localizedMessage, "Could not refresh leaderboard update.")
                )
            }
        }
    }

    fun sendCheer(targetEntry: LeaderboardEntry, fromProfile: UserProfile) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.sendLeaderboardCheer(
                targetUid = targetEntry.userId,
                fromName = fromProfile.displayName,
                message = "Keep going on Day ${targetEntry.currentDay} — cheering you on!",
            )
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Failed to send cheer.")
            }
        }
    }

    fun postAccountabilityCheckIn(profile: UserProfile, message: String) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.publishAccountabilityPost(profile, message)
            _isBusyAction.value = false
            res.onFailure { err ->
                _actionError.value = sanitizeMessage(err.localizedMessage, "Could not post your check-in.")
            }
        }
    }

    private companion object {
        const val TAG = "PurposeVM"
    }
}
