package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AccountabilityPost
import com.example.data.model.CustomBadge
import com.example.data.model.DailyQuest
import com.example.data.model.FoodLogEntry
import com.example.data.model.HabitItem
import com.example.data.model.LeaderboardCheer
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MealType
import com.example.data.model.RoadmapPhase
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PurposeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun unwrapAndLogStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeRoadmapPhases(userId: String): Flow<List<RoadmapPhase>> = flow {
        val path = "users/$userId/roadmap_phases"
        emitAll(
            db.collection("users").document(userId).collection("roadmap_phases")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoadmapPhase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.phaseNumber }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeHabits(userId: String): Flow<List<HabitItem>> = flow {
        val path = "users/$userId/habits"
        emitAll(
            db.collection("users").document(userId).collection("habits")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HabitItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeDailyQuests(userId: String): Flow<List<DailyQuest>> = flow {
        val path = "users/$userId/daily_quests"
        emitAll(
            db.collection("users").document(userId).collection("daily_quests")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyQuest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeBadges(userId: String): Flow<List<CustomBadge>> = flow {
        val path = "users/$userId/badges"
        emitAll(
            db.collection("users").document(userId).collection("badges")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomBadge::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeFoodLogs(userId: String): Flow<List<FoodLogEntry>> = flow {
        val path = "users/$userId/food_logs"
        emitAll(
            db.collection("users").document(userId).collection("food_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard_entries"
        emitAll(
            db.collection("leaderboard_entries")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.auraLevel }
                            .thenByDescending { it.auraXp }
                            .thenByDescending { it.currentStreak }
                    )
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeIncomingCheers(userId: String): Flow<List<LeaderboardCheer>> = flow {
        val path = "leaderboard_entries/$userId/cheers"
        emitAll(
            db.collection("leaderboard_entries").document(userId).collection("cheers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardCheer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeAccountabilityPosts(userId: String): Flow<List<AccountabilityPost>> = flow {
        val path = "accountability_posts"
        emitAll(
            db.collection("accountability_posts")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AccountabilityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogStreamError(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun saveOnboardingBundle(
        profile: UserProfile,
        phases: List<RoadmapPhase>,
        habits: List<HabitItem>,
        firstBadge: CustomBadge?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        var opType = OperationType.WRITE
        return try {
            val uid = requireUserId()
            val cleanGoal = profile.mainGoal.trim().take(200)
            require(cleanGoal.length >= 3) { "Main goal must be between 3 and 200 characters." }
            val safeName = profile.displayName.trim().ifBlank { "Friend" }.take(50)
            val safeBadgeTitle = (firstBadge?.title ?: profile.latestBadgeTitle)
                .trim()
                .ifBlank { "Day 1 Starter" }
                .take(80)
            val safeCommitment = com.example.data.model.CommitmentIntensity.fromKey(profile.commitmentIntensity).key
            val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
            val safeGender = com.example.data.model.GenderOption.fromKey(profile.gender).key

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            opType = OperationType.GET
            val existingUser = userRef.get().await()

            val phasesCol = userRef.collection("roadmap_phases")
            docPath = "${userRef.path}/roadmap_phases"
            opType = OperationType.LIST
            val existingPhaseIds = phasesCol.get().await().documents.map { it.id }.toSet()

            val habitsCol = userRef.collection("habits")
            docPath = "${userRef.path}/habits"
            opType = OperationType.LIST
            val existingHabitIds = habitsCol.get().await().documents.map { it.id }.toSet()

            val badgeRef = userRef.collection("badges").document("badge_genesis")
            val existingBadgeExists = if (firstBadge != null) {
                docPath = badgeRef.path
                opType = OperationType.GET
                badgeRef.get().await().exists()
            } else {
                false
            }

            val lbRef = db.collection("leaderboard_entries").document(uid)
            docPath = lbRef.path
            opType = OperationType.GET
            val existingLb = lbRef.get().await()

            val batch = db.batch()
            docPath = userRef.path
            opType = OperationType.WRITE

            val userMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to safeName,
                "hobbies" to profile.hobbies.map { it.trim().take(160) }.filter { it.isNotBlank() }.take(10),
                "values" to profile.values.map { it.trim().take(160) }.filter { it.isNotBlank() }.take(10),
                "interests" to profile.interests.map { it.trim().take(160) }.filter { it.isNotBlank() }.take(10),
                "mainGoal" to cleanGoal,
                "targetDays" to safeTargetDays,
                "age" to profile.age.coerceIn(13L, 120L),
                "gender" to safeGender,
                "heightCm" to profile.heightCm.coerceIn(100L, 250L),
                "weightKg" to profile.weightKg.coerceIn(25.0, 350.0),
                "startingWeightKg" to (if (profile.startingWeightKg > 0.0) profile.startingWeightKg else profile.weightKg).coerceIn(25.0, 350.0),
                "targetWeightKg" to profile.targetWeightKg.coerceIn(25.0, 350.0),
                "commitmentIntensity" to safeCommitment,
                "onboardingDone" to true,
                "visionHeadline" to profile.visionHeadline.trim().take(160),
                "sixtyDayProjection" to profile.sixtyDayProjection.trim().take(1500),
                "projectedOutcomes" to profile.projectedOutcomes.map { it.trim().take(160) }.filter { it.isNotBlank() }.take(8),
                "currentDay" to profile.currentDay.coerceIn(1L, safeTargetDays),
                "auraXp" to profile.auraXp.coerceIn(0L, 10_000_000L),
                "auraLevel" to profile.auraLevel.coerceIn(1L, 999L),
                "currentStreak" to profile.currentStreak.coerceIn(0L, 3650L),
                "longestStreak" to profile.longestStreak.coerceIn(0L, 3650L),
                "lastActiveDate" to profile.lastActiveDate.trim().take(20),
                "goalProgress" to profile.goalProgress.coerceIn(0L, 100L),
                "healthProgress" to profile.healthProgress.coerceIn(0L, 100L),
                "mindsetProgress" to profile.mindsetProgress.coerceIn(0L, 100L),
                "motivationProgress" to profile.motivationProgress.coerceIn(0L, 100L),
                "latestBadgeTitle" to safeBadgeTitle,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!existingUser.exists()) {
                userMap["createdAt"] = FieldValue.serverTimestamp()
                batch.set(userRef, userMap.filterValues { it != null })
            } else {
                @Suppress("UNCHECKED_CAST")
                val updateMap = userMap
                    .filterKeys { it != "userId" }
                    .filterValues { it != null } as Map<String, Any>
                batch.update(userRef, updateMap)
            }

            val targetPhases = phases.take(12)
            val newPhaseIds = mutableSetOf<String>()
            targetPhases.forEachIndexed { idx, phase ->
                val phaseNum = (idx + 1).toLong()
                val phaseId = "phase_${idx + 1}"
                newPhaseIds.add(phaseId)
                val phaseRef = phasesCol.document(phaseId)
                val defaultEndDay = minOf((idx + 1) * 10, safeTargetDays.toInt())
                val safeRange = phase.dayRangeLabel.trim()
                    .ifBlank { "Days ${idx * 10 + 1}-$defaultEndDay" }
                    .take(30)
                val safeTitle = phase.title.trim().ifBlank { "Checkpoint $phaseNum" }.take(120)
                val safeFocus = phase.focusArea.trim().ifBlank { cleanGoal }.take(200)
                val safeExpected = phase.expectedAchievement.trim()
                    .ifBlank { "Build steady progress toward your main goal." }
                    .take(500)
                val safeMilestones = phase.keyMilestones
                    .map { it.trim().take(160) }
                    .filter { it.isNotBlank() }
                    .take(6)
                val safeTemplate = phase.dailyFocusTemplate.trim()
                    .ifBlank { "Complete one focused daily step on your main goal." }
                    .take(400)

                if (existingPhaseIds.contains(phaseId)) {
                    batch.update(
                        phaseRef,
                        mapOf(
                            "dayRangeLabel" to safeRange,
                            "title" to safeTitle,
                            "focusArea" to safeFocus,
                            "expectedAchievement" to safeExpected,
                            "keyMilestones" to safeMilestones,
                            "dailyFocusTemplate" to safeTemplate,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    batch.set(
                        phaseRef,
                        mapOf(
                            "userId" to uid,
                            "phaseNumber" to phaseNum,
                            "dayRangeLabel" to safeRange,
                            "title" to safeTitle,
                            "focusArea" to safeFocus,
                            "expectedAchievement" to safeExpected,
                            "keyMilestones" to safeMilestones,
                            "dailyFocusTemplate" to safeTemplate,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            existingPhaseIds.filterNot { it in newPhaseIds }.forEach { staleId ->
                batch.delete(phasesCol.document(staleId))
            }

            habits.take(6).forEachIndexed { idx, habit ->
                val habitId = "habit_${idx + 1}"
                val habitRef = habitsCol.document(habitId)
                val safeTitle = habit.title.trim().ifBlank { "Daily Step ${idx + 1}" }.take(120)
                val safePillar = com.example.data.model.HabitPillar.fromKey(habit.pillar).key
                val safeMicroAction = habit.microAction.trim()
                    .ifBlank { "Take 10 focused minutes for this habit." }
                    .take(240)
                val safeReward = habit.auraReward.coerceIn(5L, 200L)

                if (existingHabitIds.contains(habitId)) {
                    batch.update(
                        habitRef,
                        mapOf(
                            "title" to safeTitle,
                            "microAction" to safeMicroAction,
                            "completedDate" to "",
                            "totalCompletions" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    batch.set(
                        habitRef,
                        mapOf(
                            "userId" to uid,
                            "title" to safeTitle,
                            "pillar" to safePillar,
                            "microAction" to safeMicroAction,
                            "auraReward" to safeReward,
                            "completedDate" to "",
                            "totalCompletions" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            if (firstBadge != null && !existingBadgeExists) {
                val badgeMap = mapOf(
                    "userId" to uid,
                    "title" to firstBadge.title.trim().ifBlank { "Day 1 Starter" }.take(80),
                    "lore" to firstBadge.lore.trim().ifBlank { "Awarded for starting your 60-day journey." }.take(400),
                    "rarity" to com.example.data.model.BadgeRarity.fromKey(firstBadge.rarity).key,
                    "emblemType" to com.example.data.model.BadgeEmblemType.fromKey(firstBadge.emblemType).key,
                    "triggerReason" to firstBadge.triggerReason.trim().ifBlank { "Day 1 Start" }.take(160),
                    "auraBonus" to firstBadge.auraBonus.coerceIn(10L, 300L),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                batch.set(badgeRef, badgeMap)
            }

            val lbMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "visibility" to "public",
                "displayName" to safeName,
                "mainGoal" to cleanGoal,
                "auraLevel" to profile.auraLevel.coerceIn(1L, 999L),
                "auraXp" to profile.auraXp.coerceIn(0L, 10_000_000L),
                "currentStreak" to profile.currentStreak.coerceIn(0L, 3650L),
                "currentDay" to profile.currentDay.coerceIn(1L, safeTargetDays),
                "targetDays" to safeTargetDays,
                "latestBadgeTitle" to safeBadgeTitle,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!existingLb.exists()) {
                lbMap["createdAt"] = FieldValue.serverTimestamp()
                batch.set(lbRef, lbMap)
            } else {
                batch.update(
                    lbRef,
                    lbMap.filterKeys { it != "userId" && it != "visibility" }
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDailyQuest(quest: DailyQuest): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/daily_quests"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            val safeDateKey = quest.dateKey.trim().ifBlank { "day_1" }.take(20)
            val docId = "day_${safeDateKey.replace("-", "_")}"
            val docRef = db.collection("users").document(uid).collection("daily_quests").document(docId)
            docPath = docRef.path
            opType = OperationType.GET
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            opType = OperationType.CREATE
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to safeDateKey,
                "dayNumber" to quest.dayNumber.coerceIn(1L, 120L),
                "eventTitle" to quest.eventTitle.trim().ifBlank { "Today's Focus" }.take(120),
                "eventNarrative" to quest.eventNarrative.trim().ifBlank { "A fresh day to move closer to your goal." }.take(1200),
                "challengeTitle" to quest.challengeTitle.trim().ifBlank { "Daily Main Step" }.take(120),
                "challengePrompt" to quest.challengePrompt.trim().ifBlank { "Take one focused step toward your main goal today." }.take(500),
                "healthTip" to quest.healthTip.trim().ifBlank { "Drink a glass of water and stretch for 3 minutes." }.take(240),
                "mindsetAnchor" to quest.mindsetAnchor.trim().ifBlank { "Consistent small steps beat occasional sprints." }.take(240),
                "auraReward" to quest.auraReward.coerceIn(10L, 500L),
                "questStatus" to "active",
                "reflectionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitCompletion(
        habit: HabitItem,
        todayDateKey: String,
        currentProfile: UserProfile,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/${habit.id}"
        var opType = OperationType.UPDATE
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID must not be blank." }
            val safeDateKey = todayDateKey.trim().take(20)
            val alreadyDoneToday = habit.completedDate == safeDateKey
            if (alreadyDoneToday) return Result.success(Unit)

            val userRef = db.collection("users").document(uid)
            val habitRef = userRef.collection("habits").document(habit.id)
            val lbRef = db.collection("leaderboard_entries").document(uid)
            docPath = lbRef.path
            opType = OperationType.GET
            val existingLb = lbRef.get().await()

            val batch = db.batch()
            docPath = habitRef.path
            opType = OperationType.UPDATE

            batch.update(
                habitRef,
                mapOf(
                    "completedDate" to safeDateKey,
                    "totalCompletions" to (habit.totalCompletions + 1L).coerceIn(0L, 100_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val newXp = (currentProfile.auraXp + habit.auraReward).coerceIn(0L, 10_000_000L)
            val newLevel = ((newXp / 250L) + 1L).coerceIn(1L, 999L)
            val streakUpdated = currentProfile.lastActiveDate != safeDateKey
            val newStreak = (if (streakUpdated) currentProfile.currentStreak + 1L else currentProfile.currentStreak)
                .coerceIn(0L, 3650L)
            val newLongest = maxOf(currentProfile.longestStreak, newStreak).coerceIn(0L, 3650L)

            val goalBump = if (habit.pillar == "main_goal") 4L else 1L
            val healthBump = if (habit.pillar == "health") 5L else 0L
            val mindsetBump = if (habit.pillar == "mindset") 5L else 0L
            val motivationBump = if (habit.pillar == "motivation") 5L else 2L

            val newGoalProgress = (currentProfile.goalProgress + goalBump).coerceIn(0L, 100L)
            val newHealthProgress = (currentProfile.healthProgress + healthBump).coerceIn(0L, 100L)
            val newMindsetProgress = (currentProfile.mindsetProgress + mindsetBump).coerceIn(0L, 100L)
            val newMotivationProgress = (currentProfile.motivationProgress + motivationBump).coerceIn(0L, 100L)

            batch.update(
                userRef,
                mapOf(
                    "auraXp" to newXp,
                    "auraLevel" to newLevel,
                    "currentStreak" to newStreak,
                    "longestStreak" to newLongest,
                    "lastActiveDate" to safeDateKey,
                    "goalProgress" to newGoalProgress,
                    "healthProgress" to newHealthProgress,
                    "mindsetProgress" to newMindsetProgress,
                    "motivationProgress" to newMotivationProgress,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            if (existingLb.exists()) {
                batch.update(
                    lbRef,
                    mapOf(
                        "auraXp" to newXp,
                        "auraLevel" to newLevel,
                        "currentStreak" to newStreak,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                val safeTargetDays = currentProfile.targetDays.coerceIn(10L, 120L)
                batch.set(
                    lbRef,
                    mapOf(
                        "userId" to uid,
                        "visibility" to "public",
                        "displayName" to currentProfile.displayName.trim().ifBlank { "Friend" }.take(50),
                        "mainGoal" to currentProfile.mainGoal.trim().ifBlank { "Better Life" }.take(200),
                        "auraLevel" to newLevel,
                        "auraXp" to newXp,
                        "currentStreak" to newStreak,
                        "currentDay" to currentProfile.currentDay.coerceIn(1L, safeTargetDays),
                        "targetDays" to safeTargetDays,
                        "latestBadgeTitle" to currentProfile.latestBadgeTitle.trim().take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeDailyQuestAndAwardBadge(
        quest: DailyQuest,
        reflectionNote: String,
        todayDateKey: String,
        currentProfile: UserProfile,
        badge: CustomBadge,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/daily_quests/${quest.id}"
        var opType = OperationType.WRITE
        return try {
            val uid = requireUserId()
            require(quest.id.isNotBlank()) { "Quest ID must not be blank." }
            val safeDateKey = todayDateKey.trim().take(20)
            val safeBadgeTitle = badge.title.trim().ifBlank { "Daily Milestone" }.take(80)

            val userRef = db.collection("users").document(uid)
            val questRef = userRef.collection("daily_quests").document(quest.id)
            val lbRef = db.collection("leaderboard_entries").document(uid)
            docPath = lbRef.path
            opType = OperationType.GET
            val existingLb = lbRef.get().await()

            val batch = db.batch()
            docPath = questRef.path
            opType = OperationType.WRITE

            batch.update(
                questRef,
                mapOf(
                    "questStatus" to "completed",
                    "reflectionNote" to reflectionNote.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val safeBonus = badge.auraBonus.coerceIn(10L, 300L)
            val badgeId = "badge_${System.currentTimeMillis()}"
            val badgeRef = userRef.collection("badges").document(badgeId)
            batch.set(
                badgeRef,
                mapOf(
                    "userId" to uid,
                    "title" to safeBadgeTitle,
                    "lore" to badge.lore.trim().ifBlank { "Earned by completing today's daily challenge." }.take(400),
                    "rarity" to com.example.data.model.BadgeRarity.fromKey(badge.rarity).key,
                    "emblemType" to com.example.data.model.BadgeEmblemType.fromKey(badge.emblemType).key,
                    "triggerReason" to badge.triggerReason.trim().ifBlank { "Completed daily challenge" }.take(160),
                    "auraBonus" to safeBonus,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            val earnedXp = quest.auraReward + safeBonus
            val newXp = (currentProfile.auraXp + earnedXp).coerceIn(0L, 10_000_000L)
            val newLevel = ((newXp / 250L) + 1L).coerceIn(1L, 999L)
            val streakUpdated = currentProfile.lastActiveDate != safeDateKey
            val newStreak = (if (streakUpdated) currentProfile.currentStreak + 1L else maxOf(1L, currentProfile.currentStreak))
                .coerceIn(0L, 3650L)
            val newLongest = maxOf(currentProfile.longestStreak, newStreak).coerceIn(0L, 3650L)
            val safeTargetDays = currentProfile.targetDays.coerceIn(10L, 120L)
            val nextDay = if (currentProfile.lastActiveDate != safeDateKey) {
                (currentProfile.currentDay + 1L).coerceIn(1L, safeTargetDays)
            } else {
                currentProfile.currentDay.coerceIn(1L, safeTargetDays)
            }

            batch.update(
                userRef,
                mapOf(
                    "auraXp" to newXp,
                    "auraLevel" to newLevel,
                    "currentStreak" to newStreak,
                    "longestStreak" to newLongest,
                    "currentDay" to nextDay,
                    "lastActiveDate" to safeDateKey,
                    "goalProgress" to (currentProfile.goalProgress + 6L).coerceIn(0L, 100L),
                    "healthProgress" to (currentProfile.healthProgress + 4L).coerceIn(0L, 100L),
                    "mindsetProgress" to (currentProfile.mindsetProgress + 5L).coerceIn(0L, 100L),
                    "motivationProgress" to (currentProfile.motivationProgress + 6L).coerceIn(0L, 100L),
                    "latestBadgeTitle" to safeBadgeTitle,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            if (existingLb.exists()) {
                batch.update(
                    lbRef,
                    mapOf(
                        "auraXp" to newXp,
                        "auraLevel" to newLevel,
                        "currentStreak" to newStreak,
                        "currentDay" to nextDay,
                        "targetDays" to safeTargetDays,
                        "latestBadgeTitle" to safeBadgeTitle,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    lbRef,
                    mapOf(
                        "userId" to uid,
                        "visibility" to "public",
                        "displayName" to currentProfile.displayName.trim().ifBlank { "Friend" }.take(50),
                        "mainGoal" to currentProfile.mainGoal.trim().ifBlank { "Better Life" }.take(200),
                        "auraLevel" to newLevel,
                        "auraXp" to newXp,
                        "currentStreak" to newStreak,
                        "currentDay" to nextDay,
                        "targetDays" to safeTargetDays,
                        "latestBadgeTitle" to safeBadgeTitle,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendLeaderboardCheer(
        targetUid: String,
        fromName: String,
        message: String,
    ): Result<Unit> {
        var docPath = "leaderboard_entries/$targetUid/cheers"
        var opType = OperationType.WRITE
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank()) { "Target user ID required." }
            val safeFrom = fromName.trim().ifBlank { "Friend" }.take(50)
            val safeMessage = message.trim().ifBlank { "Cheering you on!" }.take(200)
            val cheerRef = db.collection("leaderboard_entries")
                .document(targetUid)
                .collection("cheers")
                .document(uid)
            docPath = cheerRef.path
            opType = OperationType.GET
            val existing = cheerRef.get().await()
            opType = if (existing.exists()) OperationType.UPDATE else OperationType.CREATE
            if (existing.exists()) {
                cheerRef.update(
                    mapOf(
                        "fromName" to safeFrom,
                        "message" to safeMessage,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                cheerRef.set(
                    mapOf(
                        "fromUid" to uid,
                        "fromName" to safeFrom,
                        "message" to safeMessage,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishAccountabilityPost(
        profile: UserProfile,
        message: String,
    ): Result<Unit> {
        var docPath = "accountability_posts"
        return try {
            val uid = requireUserId()
            val trimmed = message.trim().take(320)
            require(trimmed.length >= 3) { "Check-in must be between 3 and 320 characters." }
            val postRef = db.collection("accountability_posts").document()
            docPath = postRef.path
            postRef.set(
                mapOf(
                    "userId" to uid,
                    "visibility" to "public",
                    "authorName" to profile.displayName.trim().ifBlank { "Friend" }.take(50),
                    "authorAuraLevel" to profile.auraLevel.coerceIn(1L, 999L),
                    "mainGoal" to profile.mainGoal.trim().ifBlank { "Better Life" }.take(200),
                    "message" to trimmed,
                    "streakDays" to profile.currentStreak.coerceIn(0L, 3650L),
                    "dayNumber" to profile.currentDay.coerceIn(1L, profile.targetDays.coerceIn(10L, 120L)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateBodyProfile(
        age: Long,
        gender: String,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        commitmentIntensity: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "age" to age.coerceIn(13L, 120L),
                    "gender" to com.example.data.model.GenderOption.fromKey(gender).key,
                    "heightCm" to heightCm.coerceIn(100L, 250L),
                    "weightKg" to weightKg.coerceIn(25.0, 350.0),
                    "targetWeightKg" to targetWeightKg.coerceIn(25.0, 350.0),
                    "commitmentIntensity" to com.example.data.model.CommitmentIntensity.fromKey(commitmentIntensity).key,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun logCurrentWeight(
        newWeightKg: Double,
        existingStartingWeightKg: Double,
        previousWeightKg: Double,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val anchorStart = if (existingStartingWeightKg > 0.0) existingStartingWeightKg else previousWeightKg
            userRef.update(
                mapOf(
                    "weightKg" to newWeightKg.coerceIn(25.0, 350.0),
                    "startingWeightKg" to anchorStart.coerceIn(25.0, 350.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun addFoodLog(
        dateKey: String,
        mealType: MealType,
        foodDescription: String,
        mealName: String,
        calories: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatGrams: Long,
        fiberGrams: Long,
        nutritionTag: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_logs"
        return try {
            val uid = requireUserId()
            val cleanDesc = foodDescription.trim().take(240)
            require(cleanDesc.isNotEmpty()) { "Please enter what you ate." }
            val logId = "food_${System.currentTimeMillis()}"
            val logRef = db.collection("users").document(uid).collection("food_logs").document(logId)
            docPath = logRef.path
            logRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey.trim().ifBlank { "today" }.take(20),
                    "mealType" to mealType.key,
                    "foodDescription" to cleanDesc,
                    "mealName" to mealName.trim().ifBlank { cleanDesc.take(40) }.take(120),
                    "calories" to calories.coerceIn(0L, 10000L),
                    "proteinGrams" to proteinGrams.coerceIn(0L, 1000L),
                    "carbsGrams" to carbsGrams.coerceIn(0L, 1000L),
                    "fatGrams" to fatGrams.coerceIn(0L, 1000L),
                    "fiberGrams" to fiberGrams.coerceIn(0L, 500L),
                    "nutritionTag" to nutritionTag.trim().take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteFoodLog(logId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Food log ID required." }
            val logRef = db.collection("users").document(uid).collection("food_logs").document(logId)
            docPath = logRef.path
            logRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
