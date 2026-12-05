package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LeaderboardEntry
import com.example.ui.theme.BurgundyBright
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Live interactive orbital focus timer right on the Today tab so the user can run a real
 * timed session toward their main goal.
 */
@Composable
fun QuickFocusTimerCard(
    mainGoal: String,
    modifier: Modifier = Modifier,
) {
    val presetMinutes = remember { listOf(5, 15, 25) }
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (remainingSeconds == 0) {
            isRunning = false
        }
    }

    val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
    val progress = remainingSeconds.toFloat() / totalSeconds.toFloat()

    val infiniteTransition = rememberInfiniteTransition(label = "focus_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "focus_angle",
    )

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeLabel = String.format(Locale.US, "%02d:%02d", mins, secs)

    Card(
        colors = CardDefaults.cardColors(containerColor = SoftStone),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, SoftBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Animated orbital timer ring
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 7.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = PureWhite,
                        radius = (size.minDimension / 2f) - pad,
                        center = center,
                    )
                    drawArc(
                        color = SoftBorder,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 5.dp.toPx()),
                    )
                    if (isRunning) {
                        rotate(orbitAngle, pivot = center) {
                            drawOval(
                                color = BurgundyBright.copy(alpha = 0.85f),
                                topLeft = Offset(center.x - size.width * 0.45f, center.y - size.height * 0.30f),
                                size = Size(size.width * 0.90f, size.height * 0.60f),
                                style = Stroke(width = 1.4.dp.toPx()),
                            )
                        }
                    }
                    drawArc(
                        color = if (isRunning) BurgundyMain else InkBlack,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_clock),
                        contentDescription = null,
                        tint = if (isRunning) BurgundyMain else InkBlack,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "FOCUS ACTIVE" else "FOCUS SESSION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isRunning) BurgundyMain else MutedInk,
                    )
                }
                Text(
                    text = mainGoal,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetMinutes.forEach { m ->
                        val active = selectedMinutes == m
                        Surface(
                            color = if (active) InkBlack else PureWhite,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) InkBlack else SoftBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    isRunning = false
                                    selectedMinutes = m
                                    remainingSeconds = m * 60
                                },
                        ) {
                            Text(
                                text = "${m}m",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) PureWhite else InkBlack,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BlackCircleActionButton(
                    iconRes = if (isRunning) R.drawable.vec_pause else R.drawable.vec_play,
                    contentDescription = if (isRunning) "Pause focus timer" else "Start focus timer",
                    onClick = {
                        if (remainingSeconds == 0) remainingSeconds = selectedMinutes * 60
                        isRunning = !isRunning
                    },
                    containerColor = if (isRunning) BurgundyMain else InkBlack,
                    size = 46.dp,
                    modifier = Modifier.testTag("focus_timer_toggle"),
                )
                if (remainingSeconds < totalSeconds && !isRunning) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { remainingSeconds = selectedMinutes * 60 }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * 2x2 grid of animated radial progress rings with centered vector icons for the 4 growth pillars.
 */
@Composable
fun PillarRadialRingGrid(
    goalProgress: Long,
    healthProgress: Long,
    mindsetProgress: Long,
    motivationProgress: Long,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PillarRingTile(
                label = "Main Goal",
                value = goalProgress,
                iconRes = R.drawable.vec_flag,
                cardColor = PureWhite,
                borderColor = BurgundyMain,
                ringColor = BurgundyMain,
                modifier = Modifier.weight(1f),
            )
            PillarRingTile(
                label = "Health",
                value = healthProgress,
                iconRes = R.drawable.vec_heart,
                cardColor = SoftStone,
                borderColor = SoftBorder,
                ringColor = BurgundyMain,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PillarRingTile(
                label = "Mindset",
                value = mindsetProgress,
                iconRes = R.drawable.vec_brain,
                cardColor = SoftStone,
                borderColor = SoftBorder,
                ringColor = InkBlack,
                modifier = Modifier.weight(1f),
            )
            PillarRingTile(
                label = "Motivation",
                value = motivationProgress,
                iconRes = R.drawable.vec_zap,
                cardColor = PureWhite,
                borderColor = BurgundyMain,
                ringColor = InkBlack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PillarRingTile(
    label: String,
    value: Long,
    @DrawableRes iconRes: Int,
    cardColor: Color,
    borderColor: Color,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    val sweep by animateFloatAsState(
        targetValue = (value.coerceIn(0L, 100L) / 100f) * 360f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "pillar_ring_$label",
    )

    Surface(
        color = cardColor,
        border = BorderStroke(1.2.dp, borderColor),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 4.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.72f),
                        radius = (size.minDimension / 2f) - pad,
                    )
                    drawArc(
                        color = InkBlack.copy(alpha = 0.12f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 4.dp.toPx()),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep.coerceAtLeast(18f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    tint = InkBlack,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "$value%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack.copy(alpha = 0.76f),
                )
            }
        }
    }
}

/**
 * Animated Bezier weight projection graph from current kg to target kg over estimated weeks.
 */
@Composable
fun WeightTrajectoryChart(
    currentKg: Double,
    targetKg: Double,
    estimatedWeeks: Int,
    modifier: Modifier = Modifier,
) {
    val drawProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "weight_curve_progress",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "weight_dot_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot_pulse",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(
                            id = if (targetKg <= currentKg) R.drawable.vec_trending_down else R.drawable.vec_trending_up
                        ),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "WEIGHT TRAJECTORY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MutedInk,
                    )
                }
                Text(
                    text = "${estimatedWeeks}w projection",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                val padX = 20.dp.toPx()
                val padY = 18.dp.toPx()
                val w = size.width - padX * 2
                val h = size.height - padY * 2

                val isLoss = targetKg < currentKg - 0.2
                val isGain = targetKg > currentKg + 0.2

                val startY = when {
                    isLoss -> padY + h * 0.16f
                    isGain -> padY + h * 0.84f
                    else -> padY + h * 0.50f
                }
                val endY = when {
                    isLoss -> padY + h * 0.84f
                    isGain -> padY + h * 0.16f
                    else -> padY + h * 0.50f
                }

                // Subtle horizontal baseline ticks
                for (i in 0..2) {
                    val y = padY + (h / 2f) * i
                    drawLine(
                        color = SoftBorder,
                        start = Offset(padX, y),
                        end = Offset(padX + w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                    )
                }

                val curvePath = Path().apply {
                    moveTo(padX, startY)
                    cubicTo(
                        padX + w * 0.38f,
                        startY,
                        padX + w * 0.62f,
                        endY,
                        padX + w * drawProgress,
                        startY + (endY - startY) * drawProgress,
                    )
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(padX + w * drawProgress, size.height - padY * 0.4f)
                    lineTo(padX, size.height - padY * 0.4f)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(BurgundyMain.copy(alpha = 0.18f), PureWhite.copy(alpha = 0f))
                    ),
                )
                drawPath(
                    path = curvePath,
                    color = InkBlack,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                // Start dot & glowing Goal dot
                drawCircle(color = InkBlack, radius = 5.5.dp.toPx(), center = Offset(padX, startY))
                val goalPt = Offset(padX + w, endY)
                drawCircle(
                    color = BurgundyMain.copy(alpha = 0.24f),
                    radius = 9.dp.toPx() * pulse,
                    center = goalPt,
                )
                drawCircle(color = BurgundyMain, radius = 6.dp.toPx(), center = goalPt)
                drawCircle(
                    color = PureWhite,
                    radius = 2.5.dp.toPx(),
                    center = goalPt,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Now: ${String.format(Locale.US, "%.1f", currentKg)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack,
                )
                Text(
                    text = "Goal: ${String.format(Locale.US, "%.1f", targetKg)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BurgundyMain,
                )
            }
        }
    }
}

/**
 * Visual Top-3 Stepped Podium for the Aura Leaderboard so the community tab feels like a live game.
 */
@Composable
fun LeaderboardPodiumView(
    entries: List<LeaderboardEntry>,
    currentUserId: String,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val top1 = entries.getOrNull(0)
    val top2 = entries.getOrNull(1)
    val top3 = entries.getOrNull(2)

    Card(
        colors = CardDefaults.cardColors(containerColor = SoftStone),
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(26.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.vec_trophy),
                    contentDescription = null,
                    tint = BurgundyMain,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "TOP AURA PODIUM",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                PodiumSlot(
                    rank = 2,
                    entry = top2,
                    isCurrentUser = top2?.userId == currentUserId,
                    heightDp = 64,
                    cardColor = PureWhite,
                    modifier = Modifier.weight(1f),
                )
                PodiumSlot(
                    rank = 1,
                    entry = top1,
                    isCurrentUser = top1?.userId == currentUserId,
                    heightDp = 88,
                    cardColor = BurgundyMain,
                    modifier = Modifier.weight(1.1f),
                )
                PodiumSlot(
                    rank = 3,
                    entry = top3,
                    isCurrentUser = top3?.userId == currentUserId,
                    heightDp = 50,
                    cardColor = BurgundyDeep,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    entry: LeaderboardEntry?,
    isCurrentUser: Boolean,
    heightDp: Int,
    cardColor: Color,
    modifier: Modifier = Modifier,
) {
    val onCardText = if (cardColor == PureWhite) InkBlack else PureWhite
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (entry != null) {
            Box(
                modifier = Modifier
                    .size(if (rank == 1) 44.dp else 36.dp)
                    .clip(CircleShape)
                    .background(if (rank == 1) InkBlack else PureWhite)
                    .border(1.5.dp, InkBlack, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        id = when (rank) {
                            1 -> R.drawable.vec_trophy
                            2 -> R.drawable.vec_medal
                            else -> R.drawable.vec_award
                        }
                    ),
                    contentDescription = "Rank $rank",
                    tint = if (rank == 1) PureWhite else InkBlack,
                    modifier = Modifier.size(if (rank == 1) 22.dp else 18.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isCurrentUser) "You" else entry.displayName.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                border = BorderStroke(
                    width = if (isCurrentUser) 2.dp else 1.2.dp,
                    color = if (isCurrentUser) InkBlack else BurgundyMain,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp),
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onCardText,
                    )
                    Text(
                        text = "LV ${entry.auraLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onCardText.copy(alpha = 0.82f),
                    )
                }
            }
        } else {
            Surface(
                color = SoftStone,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedInk,
                    )
                }
            }
        }
    }
}
