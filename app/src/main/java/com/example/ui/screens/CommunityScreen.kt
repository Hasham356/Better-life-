package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.LeaderboardPulse
import com.example.data.model.AccountabilityPost
import com.example.data.model.LeaderboardCheer
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedStreakFlame
import com.example.ui.components.LeaderboardPodiumView
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.BurgundySoftWash
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.viewmodel.PurposeDashboardData

@Composable
fun CommunityScreen(
    profile: UserProfile,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    cheersState: UiState<List<LeaderboardCheer>>,
    postsState: UiState<List<AccountabilityPost>>,
    pulseState: UiState<LeaderboardPulse>?,
    isBusyAction: Boolean,
    onRefreshPulse: (List<LeaderboardEntry>) -> Unit,
    onSendCheer: (LeaderboardEntry) -> Unit,
    onPostCheckIn: (String) -> Unit,
) {
    var postDraft by remember { mutableStateOf("") }
    val entries = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val cheers = (cheersState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(profile.userId, entries.size) {
        if (pulseState == null && leaderboardState is UiState.Success) {
            onRefreshPulse(entries)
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
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Text(
                    text = "FRIENDS & ACCOUNTABILITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
                Text(
                    text = "Aura Leaderboard",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkBlack,
                )
            }
        }

        // Friendly Community Update Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SoftStone),
                border = BorderStroke(1.2.dp, BurgundyMain.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                tint = BurgundyMain,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GROUP UPDATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = BurgundyMain,
                            )
                        }
                        IconButton(
                            onClick = { onRefreshPulse(entries) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_refresh),
                                contentDescription = "Refresh update",
                                tint = InkBlack,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    when (pulseState) {
                        is UiState.Success -> {
                            Text(
                                text = pulseState.data.headline,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkBlack,
                            )
                            Text(
                                text = pulseState.data.competitiveNarrative,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkBlack.copy(alpha = 0.8f),
                            )
                            TextButton(
                                onClick = { postDraft = pulseState.data.accountabilityPrompt },
                                modifier = Modifier.testTag("use_ai_pledge_button"),
                            ) {
                                Text(
                                    text = "Use note: \"${pulseState.data.accountabilityPrompt}\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BurgundyMain,
                                )
                            }
                        }
                        is UiState.Error -> {
                            Text(
                                text = pulseState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BurgundyMain,
                            )
                        }
                        else -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = InkBlack, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Checking leaderboard...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkBlack,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Incoming cheers banner if any
        if (cheers.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BurgundyMain),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_heart),
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CHEERS RECEIVED (${cheers.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                            )
                        }
                        cheers.take(3).forEach { cheer ->
                            Text(
                                text = "${cheer.fromName}: \"${cheer.message}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }

        // Leaderboard Section
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rankings",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack,
                )
                Text(
                    text = "${entries.size} people",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedInk,
                )
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                item {
                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = leaderboardState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BurgundyMain,
                    )
                }
            }
            is UiState.Success -> {
                if (entries.isEmpty()) {
                    item {
                        Text(
                            text = "No members on the leaderboard yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInk,
                        )
                    }
                } else {
                    item {
                        LeaderboardPodiumView(
                            entries = entries,
                            currentUserId = profile.userId,
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth(),
                        )
                    }
                    itemsIndexed(entries, key = { _, item -> item.userId }) { index, entry ->
                        LeaderboardRowCard(
                            rank = index + 1,
                            entry = entry,
                            isCurrentUser = entry.userId == profile.userId,
                            enabled = !isBusyAction,
                            onCheer = { onSendCheer(entry) },
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Accountability Check-In Composer
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BurgundyMain),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Quick Check-In",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                    )
                    val quickPrompts = listOf(
                        "Day ${profile.currentDay} done!",
                        "Keeping my ${profile.currentStreak}d streak!",
                        "Step closer today!",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickPrompts.forEach { preset ->
                            Surface(
                                onClick = { postDraft = preset },
                                color = PureWhite,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkBlack,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = postDraft,
                        onValueChange = { postDraft = it.take(300) },
                        label = { Text("Share a win") },
                        placeholder = { Text("Day ${profile.currentDay} win...") },
                        minLines = 1,
                        maxLines = 2,
                        shape = RoundedCornerShape(18.dp),
                        colors = auricTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("accountability_post_input"),
                    )
                    Button(
                        onClick = {
                            if (postDraft.trim().length >= 3) {
                                onPostCheckIn(postDraft)
                                postDraft = ""
                            }
                        },
                        enabled = !isBusyAction && postDraft.trim().length >= 3,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InkBlack,
                            contentColor = PureWhite,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .height(48.dp)
                            .testTag("publish_post_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Post", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Feed items
        items(posts, key = { it.id.ifBlank { "${it.userId}_${it.dayNumber}_${it.message.hashCode()}" } }) { post ->
            AccountabilityPostCard(
                post = post,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    enabled: Boolean,
    onCheer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isCurrentUser -> BurgundySoftWash
        rank == 1 -> PureWhite
        else -> SoftStone
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = when {
            isCurrentUser -> BorderStroke(1.5.dp, BurgundyMain)
            rank == 1 -> BorderStroke(1.8.dp, BurgundyMain)
            else -> BorderStroke(1.dp, SoftBorder)
        },
        shape = RoundedCornerShape(22.dp),
        modifier = modifier,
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
                    .background(if (rank == 1) BurgundyMain else PureWhite),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rank == 1) PureWhite else InkBlack,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBlack,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedStreakFlame(streakDays = entry.currentStreak, size = 16.dp)
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${entry.currentStreak}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkBlack,
                    )
                }
                Text(
                    text = entry.mainGoal,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedInk,
                    maxLines = 1,
                )
                Text(
                    text = "Day ${entry.currentDay}/${entry.targetDays.coerceIn(10L, 120L)} • ${entry.auraXp} pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkBlack.copy(alpha = 0.7f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = InkBlack,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_trophy),
                            contentDescription = "Aura level",
                            tint = PureWhite,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "LV ${entry.auraLevel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                        )
                    }
                }
                if (!isCurrentUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onCheer,
                        enabled = enabled,
                        border = BorderStroke(1.dp, InkBlack),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("cheer_user_${entry.userId}"),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_heart),
                            contentDescription = "Send cheer",
                            tint = InkBlack,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cheer", style = MaterialTheme.typography.labelSmall, color = InkBlack)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountabilityPostCard(
    post: AccountabilityPost,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${post.authorName} • LV ${post.authorAuraLevel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBlack,
                )
                Text(
                    text = "DAY ${post.dayNumber} • ${post.streakDays}D",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
            }
            Text(
                text = post.message,
                style = MaterialTheme.typography.bodyLarge,
                color = InkBlack,
            )
            Text(
                text = "Goal: ${post.mainGoal}",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedInk,
            )
        }
    }
}
