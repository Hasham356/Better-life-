package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyQuest
import com.example.data.model.HabitItem
import com.example.data.model.HabitPillar
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedAuraOrb
import com.example.ui.components.AnimatedStatBar
import com.example.ui.components.AnimatedStreakFlame
import com.example.ui.components.BlackCircleActionButton
import com.example.ui.components.MinimalWeekStrip
import com.example.ui.components.PillarRadialRingGrid
import com.example.ui.components.QuickFocusTimerCard
import com.example.ui.theme.CleanEmerald
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PastelLemon
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMist
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftCrimson
import com.example.ui.theme.SoftStone
import com.example.ui.viewmodel.PurposeDashboardData

@Composable
fun DashboardScreen(
    data: PurposeDashboardData,
    todayDateKey: String,
    dailyQuestGenState: UiState<DailyQuest>?,
    generationStatus: String,
    isBusyAction: Boolean,
    onEnsureTodayQuest: () -> Unit,
    onRegenerateQuest: () -> Unit,
    onCompleteHabit: (HabitItem) -> Unit,
    onCompleteQuest: (DailyQuest, String) -> Unit,
    onSignOut: () -> Unit,
) {
    val profile = data.profile ?: return
    val todayQuest = data.quests.firstOrNull { it.dateKey == todayDateKey }

    var showCompleteDialog by remember { mutableStateOf(false) }
    var reflectionInput by remember { mutableStateOf("") }

    LaunchedEffect(profile.userId, todayDateKey, todayQuest == null) {
        if (todayQuest == null) {
            onEnsureTodayQuest()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Screen-2 Header: "Start Your Day" + Week Calendar Strip
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start Your Day",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkBlack,
                    )
                    val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
                    Text(
                        text = "Hi ${profile.displayName} • Day ${profile.currentDay} of $safeTargetDays",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk,
                    )
                }
                Surface(
                    color = SoftStone,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedStreakFlame(streakDays = profile.currentStreak, size = 18.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${profile.currentStreak}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_arrow_left),
                        contentDescription = "Sign out",
                        tint = InkBlack,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        item {
            MinimalWeekStrip(
                currentDay = profile.currentDay,
                modifier = Modifier.widthIn(max = 620.dp),
            )
        }

        // Featured Peach Hero Card (Main Goal + Aura Level + 60-Day Progress)
        item {
            AuraHeroCard(
                profile = profile,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // Today's Story & Daily Challenge (Pastel Sky card with black action button)
        item {
            DailyAiQuestCard(
                todayQuest = todayQuest,
                genState = dailyQuestGenState,
                generationStatus = generationStatus,
                isBusy = isBusyAction,
                onRetry = onRegenerateQuest,
                onOpenComplete = { showCompleteDialog = true },
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // Live Interactive Focus Session Timer Widget
        item {
            QuickFocusTimerCard(
                mainGoal = profile.mainGoal,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 4 Core Growth Radial Rings Grid
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_sparkles),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Live Stats",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBlack,
                    )
                }
                PillarRadialRingGrid(
                    goalProgress = profile.goalProgress,
                    healthProgress = profile.healthProgress,
                    mindsetProgress = profile.mindsetProgress,
                    motivationProgress = profile.motivationProgress,
                )
            }
        }

        // Daily Actionable Habit Trackers Header
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Daily Habits",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack,
                )
                val completedCount = data.habits.count { it.completedDate == todayDateKey }
                Text(
                    text = "$completedCount of ${data.habits.size} done",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedInk,
                )
            }
        }

        items(data.habits, key = { it.id.ifBlank { it.title } }) { habit ->
            HabitTrackerRow(
                habit = habit,
                isDoneToday = habit.completedDate == todayDateKey,
                enabled = !isBusyAction,
                onComplete = { onCompleteHabit(habit) },
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }
    }

    if (showCompleteDialog && todayQuest != null) {
        AlertDialog(
            onDismissRequest = { if (!isBusyAction) showCompleteDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Finish Today's Challenge",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Add a quick note about \"${todayQuest.challengeTitle}\" to save your custom badge.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk,
                    )
                    OutlinedTextField(
                        value = reflectionInput,
                        onValueChange = { reflectionInput = it.take(360) },
                        label = { Text("Quick note (optional)") },
                        placeholder = { Text("How did it go today?") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = auricTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quest_reflection_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompleteDialog = false
                        onCompleteQuest(todayQuest, reflectionInput)
                        reflectionInput = ""
                    },
                    enabled = !isBusyAction,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = InkBlack,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier.testTag("confirm_complete_quest_button"),
                ) {
                    Text("Claim +${todayQuest.auraReward} pts & Badge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCompleteDialog = false },
                    enabled = !isBusyAction,
                ) {
                    Text("Cancel", color = MutedInk)
                }
            },
        )
    }
}

@Composable
private fun AuraHeroCard(
    profile: UserProfile,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastelPeach),
        shape = RoundedCornerShape(28.dp),
        modifier = modifier,
    ) {
        val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
        val totalCheckpoints = ((safeTargetDays + 9L) / 10L).coerceIn(1L, 12L)
        val activeCheckpoint = ((profile.currentDay - 1L) / 10L) + 1L
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = PureWhite,
                    shape = CircleShape,
                    modifier = Modifier.size(104.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedAuraOrb(
                            auraLevel = profile.auraLevel,
                            auraXp = profile.auraXp,
                            size = 98.dp,
                            centerTitle = "LV ${profile.auraLevel}",
                            centerSubtitle = "${profile.auraXp} pts",
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MAIN GOAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkBlack.copy(alpha = 0.65f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = profile.mainGoal,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBlack,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.visionHeadline.ifBlank { "${safeTargetDays}-Day Journey" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBlack.copy(alpha = 0.72f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Checkpoint $activeCheckpoint/$totalCheckpoints",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack.copy(alpha = 0.75f),
                )
                Text(
                    text = "${((profile.currentDay.toFloat() / safeTargetDays.toFloat()) * 100).toInt()}% • Day ${profile.currentDay}/$safeTargetDays",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedStatBar(
                progress = profile.currentDay.toFloat() / safeTargetDays.toFloat(),
                accentColor = InkBlack,
                trackColor = InkBlack.copy(alpha = 0.14f),
                height = 8.dp,
            )
        }
    }
}

@Composable
private fun DailyAiQuestCard(
    todayQuest: DailyQuest?,
    genState: UiState<DailyQuest>?,
    generationStatus: String,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onOpenComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardColor = if (todayQuest?.questStatus == "completed") PastelMint else PastelSky
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(28.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_sparkles),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TODAY'S CHALLENGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkBlack.copy(alpha = 0.7f),
                    )
                }
                if (todayQuest != null) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "+${todayQuest.auraReward} pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkBlack,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            when {
                todayQuest != null -> {
                    var showNarrative by remember(todayQuest.dateKey) { mutableStateOf(false) }
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(animationSpec = spring()),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = todayQuest.eventTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkBlack,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    onClick = { showNarrative = !showNarrative },
                                    color = PureWhite.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = if (showNarrative) "Hide note" else "Note",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkBlack,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showNarrative) {
                                Text(
                                    text = todayQuest.eventNarrative,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkBlack.copy(alpha = 0.84f),
                                )
                            }

                            Surface(
                                color = PureWhite.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(InkBlack),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.vec_target),
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = todayQuest.challengeTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkBlack,
                                        )
                                        Text(
                                            text = todayQuest.challengePrompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedInk,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MicroAnchorPill(
                                    iconRes = R.drawable.vec_heart,
                                    label = "HEALTH",
                                    text = todayQuest.healthTip,
                                    modifier = Modifier.weight(1f),
                                )
                                MicroAnchorPill(
                                    iconRes = R.drawable.vec_brain,
                                    label = "MINDSET",
                                    text = todayQuest.mindsetAnchor,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (todayQuest.questStatus == "completed") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(PureWhite.copy(alpha = 0.75f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.vec_check),
                                        contentDescription = "Completed",
                                        tint = CleanEmerald,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Done for today! Your new badge is saved in Badges.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CleanEmerald,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.vec_clock),
                                            contentDescription = null,
                                            tint = InkBlack,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Complete to unlock a badge",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkBlack.copy(alpha = 0.75f),
                                        )
                                    }
                                    BlackCircleActionButton(
                                        iconRes = if (isBusy) R.drawable.vec_refresh else R.drawable.vec_play,
                                        contentDescription = "Complete Challenge",
                                        onClick = onOpenComplete,
                                        enabled = !isBusy,
                                        size = 48.dp,
                                        modifier = Modifier.testTag("complete_daily_challenge_button"),
                                    )
                                }
                            }
                        }
                    }
                }
                genState is UiState.Error -> {
                    Text(
                        text = genState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftCrimson,
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        border = BorderStroke(1.dp, InkBlack),
                        modifier = Modifier.testTag("retry_daily_quest_button"),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_refresh),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Today's Challenge", color = InkBlack)
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = InkBlack, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = generationStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkBlack,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroAnchorPill(
    @DrawableRes iconRes: Int,
    label: String,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PureWhite.copy(alpha = 0.78f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedInk)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = InkBlack,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun HabitTrackerRow(
    habit: HabitItem,
    isDoneToday: Boolean,
    enabled: Boolean,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillar = HabitPillar.fromKey(habit.pillar)
    val cardColor = when {
        isDoneToday -> PastelMint
        pillar == HabitPillar.MAIN_GOAL -> PastelPeach
        pillar == HabitPillar.HEALTH -> PastelSky
        pillar == HabitPillar.MINDSET -> PastelMist
        else -> PastelLemon
    }

    val pillarIcon = when (pillar) {
        HabitPillar.MAIN_GOAL -> R.drawable.vec_flag
        HabitPillar.HEALTH -> R.drawable.vec_heart
        HabitPillar.MINDSET -> R.drawable.vec_brain
        HabitPillar.MOTIVATION -> R.drawable.vec_zap
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = pillarIcon),
                    contentDescription = pillar.label,
                    tint = if (isDoneToday) CleanEmerald else InkBlack,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBlack,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = habit.microAction,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBlack.copy(alpha = 0.74f),
                    maxLines = 2,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "+${habit.auraReward} pts",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "${pillar.label} • ${habit.totalCompletions}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkBlack.copy(alpha = 0.7f),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            BlackCircleActionButton(
                iconRes = if (isDoneToday) R.drawable.vec_check else R.drawable.vec_play,
                contentDescription = if (isDoneToday) "Completed today" else "Mark habit done",
                onClick = onComplete,
                enabled = enabled && !isDoneToday,
                size = 46.dp,
                containerColor = if (isDoneToday) CleanEmerald else InkBlack,
                iconTint = PureWhite,
                modifier = Modifier.testTag("habit_toggle_${habit.id}"),
            )
        }
    }
}
