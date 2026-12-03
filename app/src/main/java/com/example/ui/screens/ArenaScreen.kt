package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BadgeEmblemType
import com.example.data.model.BadgeRarity
import com.example.data.model.CustomBadge
import com.example.ui.components.AnimatedStreakFlame
import com.example.ui.components.DynamicBadgeCrest
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PastelLemon
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMist
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.viewmodel.PurposeDashboardData

private val baseStreakMilestones = listOf(3L, 7L, 14L, 21L, 30L, 45L, 60L, 90L, 120L)

@Composable
fun ArenaScreen(data: PurposeDashboardData) {
    val profile = data.profile ?: return
    val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
    val streakMilestones = remember(safeTargetDays) {
        (baseStreakMilestones.filter { it <= safeTargetDays } + safeTargetDays)
            .distinct()
            .sorted()
    }
    var selectedBadge by remember { mutableStateOf<CustomBadge?>(null) }
    var selectedRarityFilter by remember { mutableStateOf<BadgeRarity?>(null) }
    val badgePastels = listOf(PastelSky, PastelPeach, PastelLemon, PastelLilac, PastelMist)

    val filteredBadges = remember(data.badges, selectedRarityFilter) {
        if (selectedRarityFilter == null) {
            data.badges
        } else {
            data.badges.filter { BadgeRarity.fromKey(it.rarity) == selectedRarityFilter }
        }
    }
    val badgeRows = remember(filteredBadges) { filteredBadges.chunked(2) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "REWARDS & TROPHY CASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                    )
                    Text(
                        text = "Streaks & Badges",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkBlack,
                    )
                }
                Surface(
                    color = InkBlack,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_award),
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${data.badges.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                }
            }
        }

        // Streak & Consistency Rewards Chain
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PastelLemon),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PureWhite),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedStreakFlame(streakDays = profile.currentStreak, size = 26.dp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.currentStreak}-Day Streak",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkBlack,
                            )
                            Text(
                                text = "Best ${profile.longestStreak}d • Aura LV ${profile.auraLevel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkBlack.copy(alpha = 0.72f),
                            )
                        }
                        Icon(
                            painter = painterResource(id = R.drawable.vec_trophy),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        streakMilestones.forEach { milestone ->
                            val reached = profile.longestStreak >= milestone
                            Surface(
                                color = if (reached) InkBlack else PureWhite.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(16.dp),
                                border = if (reached) null else BorderStroke(1.dp, SoftBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            id = if (reached) R.drawable.vec_check else R.drawable.vec_flame
                                        ),
                                        contentDescription = null,
                                        tint = if (reached) PureWhite else InkBlack,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${milestone}D",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (reached) PureWhite else InkBlack,
                                    )
                                    Text(
                                        text = if (reached) "Done" else "+${milestone * 15}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reached) PureWhite.copy(alpha = 0.8f) else MutedInk,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Rarity Filter Row
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_award),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Badge Showcase",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBlack,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedRarityFilter == null,
                        onClick = { selectedRarityFilter = null },
                        label = { Text("All (${data.badges.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SoftStone,
                            labelColor = InkBlack,
                            selectedContainerColor = InkBlack,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                    BadgeRarity.entries.forEach { rarity ->
                        val count = data.badges.count { BadgeRarity.fromKey(it.rarity) == rarity }
                        FilterChip(
                            selected = selectedRarityFilter == rarity,
                            onClick = {
                                selectedRarityFilter = if (selectedRarityFilter == rarity) null else rarity
                            },
                            label = { Text("${rarity.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SoftStone,
                                labelColor = InkBlack,
                                selectedContainerColor = InkBlack,
                                selectedLabelColor = PureWhite,
                            ),
                        )
                    }
                }
            }
        }

        if (filteredBadges.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SoftStone),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_medal),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Complete today's challenge to unlock your next crest.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInk,
                        )
                    }
                }
            }
        } else {
            items(badgeRows) { pair ->
                Row(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEachIndexed { colIdx, badge ->
                        val colorIdx = data.badges.indexOf(badge).coerceAtLeast(colIdx)
                        BadgeShowcaseTile(
                            badge = badge,
                            cardColor = badgePastels[colorIdx % badgePastels.size],
                            onClick = { selectedBadge = badge },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (selectedBadge != null) {
        val b = selectedBadge!!
        val rarity = BadgeRarity.fromKey(b.rarity)
        AlertDialog(
            onDismissRequest = { selectedBadge = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(28.dp),
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DynamicBadgeCrest(
                        emblemType = BadgeEmblemType.fromKey(b.emblemType),
                        rarity = rarity,
                        size = 86.dp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = b.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${rarity.label.uppercase()} • +${b.auraBonus} PTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                    )
                    Text(
                        text = b.lore,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkBlack,
                    )
                    Text(
                        text = "Unlocked: ${b.triggerReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedInk,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedBadge = null }) {
                    Text("Close", color = InkBlack)
                }
            },
        )
    }
}

@Composable
private fun BadgeShowcaseTile(
    badge: CustomBadge,
    cardColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rarity = BadgeRarity.fromKey(badge.rarity)
    val emblem = BadgeEmblemType.fromKey(badge.emblemType)

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .testTag("badge_card_${badge.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = rarity.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkBlack.copy(alpha = 0.65f),
                )
                Surface(
                    color = PureWhite.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "+${badge.auraBonus}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            DynamicBadgeCrest(
                emblemType = emblem,
                rarity = rarity,
                size = 64.dp,
            )
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
