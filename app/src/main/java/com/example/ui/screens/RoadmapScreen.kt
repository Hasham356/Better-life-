package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedStatBar
import com.example.ui.components.Interactive3DRoadmapStage
import com.example.ui.components.Road3DNodeState
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.theme.SoftTrack
import com.example.ui.viewmodel.PurposeDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoadmapScreen(
    data: PurposeDashboardData,
    todayDateKey: String = "",
) {
    val profile = data.profile ?: return
    val safeTargetDays = profile.targetDays.coerceIn(10L, 120L)
    val todayCompleted = data.quests.any { it.dateKey == todayDateKey && it.questStatus == "completed" }
    val activeCheckpointNumber = ((profile.currentDay - 1L) / 10L) + 1L
    val phases = data.phases

    var selectedPhaseNumber by remember(activeCheckpointNumber) {
        mutableLongStateOf(activeCheckpointNumber.coerceIn(1L, phases.size.coerceAtLeast(1).toLong()))
    }

    val spacingY = 1.35f
    val maxRoadY = ((phases.size - 1).coerceAtLeast(1)) * spacingY
    val initialFocusY = ((selectedPhaseNumber - 1L).coerceAtLeast(0L) * spacingY).toFloat()

    var cameraFocusY by remember(activeCheckpointNumber) { mutableFloatStateOf(initialFocusY) }
    var tiltAngleDeg by remember { mutableFloatStateOf(44f) }
    var yawOffsetDeg by remember { mutableFloatStateOf(-8f) }

    val completedCheckpoints = phases.count { phase ->
        val endDay = minOf(phase.phaseNumber * 10L, safeTargetDays)
        profile.currentDay > endDay || (profile.currentDay >= safeTargetDays && todayCompleted)
    }

    val nodes = remember(phases, profile.currentDay, safeTargetDays, todayCompleted, selectedPhaseNumber) {
        phases.mapIndexed { index, phase ->
            val startDay = (phase.phaseNumber - 1L) * 10L + 1L
            val endDay = minOf(phase.phaseNumber * 10L, safeTargetDays)
            val isCompleted = profile.currentDay > endDay || (profile.currentDay >= safeTargetDays && todayCompleted)
            val isCurrent = !isCompleted && profile.currentDay in startDay..endDay
            Road3DNodeState(
                phase = phase,
                index = index,
                isCompleted = isCompleted,
                isCurrent = isCurrent,
                isFinal = index == phases.lastIndex,
                isSelected = phase.phaseNumber == selectedPhaseNumber,
            )
        }
    }

    val selectedNode = nodes.firstOrNull { it.phase.phaseNumber == selectedPhaseNumber } ?: nodes.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Compact Vector HUD Header
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${safeTargetDays}-DAY 3D MAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                    )
                    Text(
                        text = profile.visionHeadline.ifBlank { "Your Goal Road" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = SoftStone,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_flag),
                                contentDescription = null,
                                tint = InkBlack,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$completedCheckpoints/${phases.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                            )
                        }
                    }
                    Surface(
                        color = InkBlack,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "D${profile.currentDay}/$safeTargetDays",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // True Overhead Slightly Tilted 3D Roadmap World
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                Interactive3DRoadmapStage(
                    nodes = nodes,
                    currentDay = profile.currentDay,
                    targetDays = safeTargetDays,
                    selectedPhaseNumber = selectedPhaseNumber,
                    cameraFocusY = cameraFocusY,
                    tiltAngleDeg = tiltAngleDeg,
                    yawOffsetDeg = yawOffsetDeg,
                    onCameraDrag = { deltaForward, deltaYaw ->
                        cameraFocusY = (cameraFocusY + deltaForward).coerceIn(-0.4f, maxRoadY + 0.5f)
                        yawOffsetDeg = (yawOffsetDeg + deltaYaw * 0.45f).coerceIn(-26f, 26f)
                    },
                    onSelectNode = { phase ->
                        selectedPhaseNumber = phase.phaseNumber
                        val idx = (phase.phaseNumber - 1L).coerceAtLeast(0L)
                        cameraFocusY = idx * spacingY
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Top-left interactive 3D Camera Tilt & Center controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            tiltAngleDeg = when {
                                tiltAngleDeg < 40f -> 46f
                                tiltAngleDeg < 54f -> 58f
                                else -> 35f
                            }
                        },
                        color = PureWhite.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_mountain),
                                contentDescription = "Toggle 3D tilt angle",
                                tint = InkBlack,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${tiltAngleDeg.toInt()}° 3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            selectedPhaseNumber = activeCheckpointNumber
                            cameraFocusY = ((activeCheckpointNumber - 1L).coerceAtLeast(0L) * spacingY)
                            yawOffsetDeg = -8f
                            tiltAngleDeg = 44f
                        },
                        color = InkBlack.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_compass),
                                contentDescription = "Center on current day",
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "My Spot",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                    }
                }

                // Subtle drag hint pill at bottom-right of 3D stage
                Surface(
                    color = PureWhite.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "Drag to pan & tilt • Tap pins",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Quick 10-Day Checkpoint Scrubber Strip
        if (nodes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    nodes.forEach { node ->
                        val selected = node.phase.phaseNumber == selectedPhaseNumber
                        Surface(
                            color = when {
                                selected -> InkBlack
                                node.isCompleted -> BurgundyMain
                                node.isCurrent -> PureWhite
                                else -> SoftStone
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (selected || node.isCurrent) 1.6.dp else 1.dp,
                                color = when {
                                    selected -> InkBlack
                                    node.isCompleted -> BurgundyDeep
                                    node.isCurrent -> BurgundyMain
                                    else -> SoftBorder
                                },
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedPhaseNumber = node.phase.phaseNumber
                                    cameraFocusY = node.index * spacingY
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = when {
                                            node.isCompleted -> R.drawable.vec_check
                                            node.isFinal -> R.drawable.vec_trophy
                                            node.isCurrent -> R.drawable.vec_flame
                                            else -> R.drawable.vec_map_pin
                                        }
                                    ),
                                    contentDescription = null,
                                    tint = when {
                                        selected || node.isCompleted -> PureWhite
                                        node.isCurrent -> BurgundyMain
                                        else -> InkBlack
                                    },
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "#${node.index + 1} · D${(node.phase.phaseNumber - 1L) * 10L + 1L}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected || node.isCompleted) PureWhite else InkBlack,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Vector-First Selected Checkpoint Inspector Card (No prose wall)
        if (selectedNode != null) {
            val phase = selectedNode.phase
            val startDay = (phase.phaseNumber - 1L) * 10L + 1L
            val endDay = minOf(phase.phaseNumber * 10L, safeTargetDays)
            val checkpointTotal = (endDay - startDay + 1L).coerceAtLeast(1L)
            val daysDone = when {
                selectedNode.isCompleted -> checkpointTotal
                selectedNode.isCurrent -> (profile.currentDay - startDay + 1L).coerceAtLeast(1L)
                else -> 0L
            }
            val isHighlighted = selectedNode.isCompleted || selectedNode.isCurrent
            val innerSurfaceColor = if (isHighlighted) PureWhite else SoftStone

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isHighlighted) BurgundyMain else PureWhite
                    ),
                    shape = RoundedCornerShape(26.dp),
                    border = if (isHighlighted) null else BorderStroke(1.4.dp, BurgundyMain),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(InkBlack),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = when {
                                            selectedNode.isCompleted -> R.drawable.vec_check
                                            selectedNode.isFinal -> R.drawable.vec_trophy
                                            selectedNode.isCurrent -> R.drawable.vec_flame
                                            else -> R.drawable.vec_map_pin
                                        }
                                    ),
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        color = innerSurfaceColor,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = phase.dayRangeLabel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkBlack,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                    Surface(
                                        color = when {
                                            selectedNode.isCompleted -> BurgundyDeep
                                            selectedNode.isCurrent -> InkBlack
                                            else -> SoftStone
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = when {
                                                selectedNode.isCompleted -> "DONE"
                                                selectedNode.isCurrent -> "ACTIVE"
                                                else -> "UPCOMING"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isHighlighted) PureWhite else InkBlack,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = phase.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isHighlighted) PureWhite else InkBlack,
                                )
                            }
                        }

                        AnimatedStatBar(
                            progress = daysDone.toFloat() / checkpointTotal.toFloat(),
                            accentColor = if (isHighlighted) PureWhite else BurgundyMain,
                            trackColor = if (isHighlighted) PureWhite.copy(alpha = 0.28f) else SoftTrack,
                            height = 7.dp,
                        )

                        // Visual Focus & Target Row (2 crisp pills instead of essay)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = innerSurfaceColor,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.vec_target),
                                        contentDescription = null,
                                        tint = BurgundyMain,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = phase.focusArea,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkBlack,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                color = innerSurfaceColor,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.vec_award),
                                        contentDescription = null,
                                        tint = BurgundyMain,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = phase.expectedAchievement,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkBlack,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Compact Milestone Chips with Vector Icons
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            phase.keyMilestones.forEachIndexed { mIdx, milestone ->
                                val iconId = when (mIdx % 3) {
                                    0 -> R.drawable.vec_check
                                    1 -> R.drawable.vec_sparkles
                                    else -> R.drawable.vec_zap
                                }
                                Surface(
                                    color = innerSurfaceColor,
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            painter = painterResource(id = iconId),
                                            contentDescription = null,
                                            tint = if (selectedNode.isCompleted) BurgundyMain else InkBlack,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = milestone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkBlack,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Visual Destination Outcomes Shelf
        if (profile.projectedOutcomes.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SoftStone),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_trophy),
                                contentDescription = null,
                                tint = InkBlack,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DAY $safeTargetDays FINISH LINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            profile.projectedOutcomes.take(4).forEach { outcome ->
                                Surface(
                                    color = PureWhite,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SoftBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.vec_sparkle),
                                            contentDescription = null,
                                            tint = InkBlack,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = outcome,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
