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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BadgeEmblemType
import com.example.data.model.BadgeRarity
import com.example.ui.theme.BurgundyBright
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.theme.SoftTrack
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OrbitalAmbientBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                onDrawBehind {
                    drawRect(color = PureWhite)
                }
            }
    )
}

/**
 * Clean black-and-white line-art hero illustration inspired by minimalist wellness editorial art,
 * combining web-fetched vector icons (clock, puzzle, calendar) around a calm seated figure.
 */
@Composable
fun MindfulFocusHeroIllustration(
    modifier: Modifier = Modifier,
    height: Dp = 250.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_y",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        // Sweeping editorial arcs + sparkles + seated black-and-white figure
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.58f
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Curved connecting arcs around top
            drawArc(
                color = InkBlack,
                startAngle = 212f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.34f, h * 0.08f),
                size = Size(w * 0.68f, h * 0.64f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = InkBlack,
                startAngle = 288f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.34f, h * 0.08f),
                size = Size(w * 0.68f, h * 0.64f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )

            // 4-point black sparkles
            drawFourPointStar(Offset(cx - w * 0.28f, h * 0.84f), 6.dp.toPx(), InkBlack)
            drawFourPointStar(Offset(cx + w * 0.24f, h * 0.28f), 5.dp.toPx(), InkBlack)
            drawFourPointStar(Offset(cx - w * 0.16f, h * 0.24f), 4.dp.toPx(), InkBlack)

            // Minimalist B&W seated figure
            val s = h / 250f
            // Hair (solid black silhouette)
            drawCircle(
                color = InkBlack,
                radius = 12f * s,
                center = Offset(cx, cy - 64f * s),
            )
            // Face outline (white fill + black outline)
            drawCircle(
                color = PureWhite,
                radius = 11f * s,
                center = Offset(cx, cy - 56f * s),
            )
            drawCircle(
                color = InkBlack,
                radius = 11f * s,
                center = Offset(cx, cy - 56f * s),
                style = stroke,
            )

            // Crossed legs (solid black)
            val legsPath = Path().apply {
                moveTo(cx - 34f * s, cy + 28f * s)
                cubicTo(cx - 56f * s, cy + 40f * s, cx - 54f * s, cy + 62f * s, cx - 10f * s, cy + 62f * s)
                lineTo(cx + 18f * s, cy + 62f * s)
                cubicTo(cx + 56f * s, cy + 62f * s, cx + 56f * s, cy + 40f * s, cx + 34f * s, cy + 28f * s)
                close()
            }
            drawPath(path = legsPath, color = InkBlack)

            // Shirt / Jacket (white fill + crisp black stroke)
            val torsoPath = Path().apply {
                moveTo(cx - 18f * s, cy - 38f * s)
                lineTo(cx + 18f * s, cy - 38f * s)
                lineTo(cx + 28f * s, cy + 30f * s)
                lineTo(cx - 28f * s, cy + 30f * s)
                close()
            }
            drawPath(path = torsoPath, color = PureWhite)
            drawPath(path = torsoPath, color = InkBlack, style = stroke)

            // Center lapel V-line
            drawLine(
                color = InkBlack,
                start = Offset(cx - 7f * s, cy - 38f * s),
                end = Offset(cx, cy - 12f * s),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = InkBlack,
                start = Offset(cx + 7f * s, cy - 38f * s),
                end = Offset(cx, cy - 12f * s),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Left & right arms resting calmly outward
            val leftArm = Path().apply {
                moveTo(cx - 18f * s, cy - 34f * s)
                cubicTo(cx - 50f * s, cy - 16f * s, cx - 64f * s, cy + 10f * s, cx - 66f * s, cy + 12f * s)
                lineTo(cx - 46f * s, cy + 16f * s)
                cubicTo(cx - 42f * s, cy + 2f * s, cx - 32f * s, cy - 12f * s, cx - 22f * s, cy - 12f * s)
            }
            drawPath(path = leftArm, color = PureWhite)
            drawPath(path = leftArm, color = InkBlack, style = stroke)

            val rightArm = Path().apply {
                moveTo(cx + 18f * s, cy - 34f * s)
                cubicTo(cx + 50f * s, cy - 16f * s, cx + 64f * s, cy + 10f * s, cx + 66f * s, cy + 12f * s)
                lineTo(cx + 46f * s, cy + 16f * s)
                cubicTo(cx + 42f * s, cy + 2f * s, cx + 32f * s, cy - 12f * s, cx + 22f * s, cy - 12f * s)
            }
            drawPath(path = rightArm, color = PureWhite)
            drawPath(path = rightArm, color = InkBlack, style = stroke)

            // Meditating hands
            drawCircle(color = PureWhite, radius = 6f * s, center = Offset(cx - 68f * s, cy + 12f * s))
            drawCircle(color = InkBlack, radius = 6f * s, center = Offset(cx - 68f * s, cy + 12f * s), style = stroke)
            drawCircle(color = PureWhite, radius = 6f * s, center = Offset(cx + 68f * s, cy + 12f * s))
            drawCircle(color = InkBlack, radius = 6f * s, center = Offset(cx + 68f * s, cy + 12f * s), style = stroke)
        }

        // Top-center puzzle badge (web-fetched vector)
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.6.dp, InkBlack),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (8 + floatOffset * 0.6f).dp)
                .size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.vec_puzzle),
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Left floating clock vector (web-fetched vector)
        Icon(
            painter = painterResource(id = R.drawable.vec_clock),
            contentDescription = null,
            tint = InkBlack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 26.dp, y = (-34 + floatOffset).dp)
                .size(48.dp),
        )

        // Right floating calendar vector (web-fetched vector)
        Icon(
            painter = painterResource(id = R.drawable.vec_calendar),
            contentDescription = null,
            tint = InkBlack,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-24).dp, y = (-32 - floatOffset).dp)
                .size(48.dp),
        )
    }
}

/**
 * Screen-3 inspired clean orbital progress ring on pure white with thin gold/gray intersecting arcs,
 * sky-blue node dots, and crisp black 4-point sparkles.
 */
@Composable
fun AnimatedAuraOrb(
    auraLevel: Long,
    auraXp: Long,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    centerTitle: String? = null,
    centerSubtitle: String? = null,
) {
    val xpInLevel = (auraXp % 250L).toFloat() / 250f
    val animatedProgress by animateFloatAsState(
        targetValue = xpInLevel.coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "aura_progress",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "aura_orb")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_rotation",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f
            val ringR = maxR * 0.72f

            // Subtle base circle
            drawCircle(
                color = SoftBorder,
                radius = ringR,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )

            // Burgundy progress arc
            drawArc(
                color = BurgundyMain,
                startAngle = -140f,
                sweepAngle = 260f * animatedProgress.coerceAtLeast(0.55f),
                useCenter = false,
                topLeft = Offset(center.x - ringR, center.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Sweeping intersecting oval orbits
            rotate(rotation * 0.35f, pivot = center) {
                drawOval(
                    color = BurgundyMain.copy(alpha = 0.65f),
                    topLeft = Offset(center.x - maxR * 0.86f, center.y - ringR * 0.65f),
                    size = Size(maxR * 1.72f, ringR * 1.3f),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
            rotate(-rotation * 0.25f, pivot = center) {
                drawOval(
                    color = SoftBorder,
                    topLeft = Offset(center.x - ringR * 0.68f, center.y - maxR * 0.86f),
                    size = Size(ringR * 1.36f, maxR * 1.72f),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }

            // Left & right burgundy node dots
            drawCircle(
                color = BurgundyBright,
                radius = 4.5.dp.toPx(),
                center = Offset(center.x - ringR, center.y),
            )
            drawCircle(
                color = BurgundyBright,
                radius = 4.5.dp.toPx(),
                center = Offset(center.x + ringR, center.y),
            )

            // Black 4-point sparkles in corners
            drawFourPointStar(
                center = Offset(center.x + maxR * 0.66f, center.y - maxR * 0.74f),
                radius = 7.dp.toPx(),
                color = InkBlack,
            )
            drawFourPointStar(
                center = Offset(center.x - maxR * 0.72f, center.y - maxR * 0.62f),
                radius = 4.dp.toPx(),
                color = InkBlack,
            )
            drawFourPointStar(
                center = Offset(center.x + maxR * 0.64f, center.y + maxR * 0.76f),
                radius = 4.5.dp.toPx(),
                color = InkBlack,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle ?: "LV $auraLevel",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
            )
            Text(
                text = centerSubtitle ?: "$auraXp pts",
                style = MaterialTheme.typography.labelMedium,
                color = MutedInk,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun AnimatedStreakFlame(
    streakDays: Long,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = BurgundyMain,
    isIgnitedToday: Boolean = streakDays > 0L,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "streak_flame")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(880, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flame_pulse",
    )
    val sway by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flame_sway",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (streakDays > 0L) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = tint.copy(alpha = if (isIgnitedToday) 0.22f else 0.12f),
                    radius = (this.size.minDimension * 0.48f) * pulse,
                )
            }
        }
        Icon(
            painter = painterResource(id = R.drawable.vec_flame),
            contentDescription = "Streak",
            tint = if (streakDays > 0) tint else tint.copy(alpha = 0.45f),
            modifier = Modifier
                .size(size * 0.86f)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                    rotationZ = if (isIgnitedToday) sway else 0f
                },
        )
    }
}

/**
 * Animated minimalist B&W vector illustration for Body & Calorie Goals page,
 * pairing scale/utensils/ruler icons with orbiting wellness nodes and sparkles.
 */
@Composable
fun BodyWellnessVectorIllustration(
    isWeightLoss: Boolean,
    isMaintain: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "body_wellness")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "body_float",
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "body_orbit",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val ringR = h * 0.36f

            drawCircle(
                color = InkBlack.copy(alpha = 0.14f),
                radius = ringR * 1.28f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx()),
            )
            rotate(orbitAngle * 0.4f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = BurgundyMain.copy(alpha = 0.85f),
                    topLeft = Offset(cx - ringR * 1.42f, cy - ringR * 0.72f),
                    size = Size(ringR * 2.84f, ringR * 1.44f),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }
            drawFourPointStar(Offset(cx - w * 0.32f, cy - h * 0.28f), 5.dp.toPx(), InkBlack)
            drawFourPointStar(Offset(cx + w * 0.31f, cy + h * 0.26f), 6.dp.toPx(), InkBlack)
            drawCircle(
                color = BurgundyBright,
                radius = 4.5.dp.toPx(),
                center = Offset(cx + ringR * 1.28f, cy),
            )
            drawCircle(
                color = BurgundyBright,
                radius = 4.dp.toPx(),
                center = Offset(cx - ringR * 1.28f, cy),
            )
        }

        // Center crisp circle with Scale or Trend icon
        Surface(
            color = PureWhite,
            shape = CircleShape,
            border = BorderStroke(2.dp, InkBlack),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(
                        id = when {
                            isMaintain -> R.drawable.vec_heart
                            isWeightLoss -> R.drawable.vec_trending_down
                            else -> R.drawable.vec_trending_up
                        }
                    ),
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        // Left floating scale badge
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, InkBlack),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 24.dp, y = floatOffset.dp)
                .size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.vec_scale),
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Right floating utensils/calories badge
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, InkBlack),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-24).dp, y = (-floatOffset).dp)
                .size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.vec_utensils),
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
fun AnimatedStatBar(
    progress: Float,
    accentColor: Color = InkBlack,
    trackColor: Color = SoftTrack,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0.03f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "stat_bar",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val corner = CornerRadius(this.size.height / 2f, this.size.height / 2f)
        drawRoundRect(
            color = trackColor,
            cornerRadius = corner,
        )
        val fillW = (this.size.width * animated).coerceAtLeast(this.size.height)
        drawRoundRect(
            color = accentColor,
            size = Size(fillW, this.size.height),
            cornerRadius = corner,
        )
    }
}

@Composable
fun DynamicBadgeCrest(
    emblemType: BadgeEmblemType,
    rarity: BadgeRarity,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val bgColor = when (rarity) {
        BadgeRarity.RADIANT -> BurgundyMain
        BadgeRarity.SOLAR -> BurgundyBright
        BadgeRarity.CELESTIAL -> BurgundyDeep
        BadgeRarity.MYTHIC -> InkBlack
    }
    val iconRes = when (emblemType) {
        BadgeEmblemType.COMPASS -> R.drawable.vec_compass
        BadgeEmblemType.CROWN -> R.drawable.vec_award
        BadgeEmblemType.PHOENIX -> R.drawable.vec_flame
        BadgeEmblemType.PRISM -> R.drawable.vec_sparkles
        BadgeEmblemType.LOTUS -> R.drawable.vec_yoga
        BadgeEmblemType.STAR -> R.drawable.vec_target
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, InkBlack, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = PureWhite,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
fun BlackCircleActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 46.dp,
    containerColor: Color = InkBlack,
    iconTint: Color = PureWhite,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (enabled) containerColor else SoftBorder,
        shape = CircleShape,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = if (enabled) iconTint else MutedInk,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}

/**
 * Screen-2 inspired 7-day soft stone week calendar strip with solid black pill for today.
 */
@Composable
fun MinimalWeekStrip(
    currentDay: Long,
    modifier: Modifier = Modifier,
    streakDays: Long = 0L,
    isIgnitedToday: Boolean = false,
) {
    val todayDow = remember(currentDay) {
        (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
    }
    val weekDays = remember(currentDay, streakDays, isIgnitedToday) {
        val letters = listOf("S", "M", "T", "W", "T", "F", "S")
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -todayDow)
        val priorStreakDays = if (isIgnitedToday) (streakDays - 1L).coerceAtLeast(0L) else streakDays.coerceAtLeast(0L)
        (0..6).map { index ->
            val dayNum = cal.get(Calendar.DAY_OF_MONTH)
            val isToday = index == todayDow
            val daysBeforeToday = todayDow - index
            val isPastStreakDay = daysBeforeToday in 1..priorStreakDays.toInt()
            cal.add(Calendar.DAY_OF_MONTH, 1)
            Triple(letters[index], dayNum.toString(), Pair(isToday, isPastStreakDay))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "week_strip_pulse")
    val sparkScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "week_spark",
    )

    Surface(
        color = SoftStone,
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            weekDays.forEach { (letter, number, flags) ->
                val (isToday, isPastStreakDay) = flags
                if (isToday) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isIgnitedToday) BurgundyMain else InkBlack)
                            .border(
                                1.2.dp,
                                if (isIgnitedToday) InkBlack else BurgundyMain,
                                RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.82f),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = number,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Icon(
                            painter = painterResource(
                                id = if (isIgnitedToday) R.drawable.vec_flame else R.drawable.vec_sparkle
                            ),
                            contentDescription = if (isIgnitedToday) "Ignited today" else "Today",
                            tint = PureWhite,
                            modifier = Modifier
                                .size(11.dp)
                                .graphicsLayer {
                                    scaleX = sparkScale
                                    scaleY = sparkScale
                                },
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPastStreakDay) BurgundyMain else MutedInk,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = number,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isPastStreakDay) FontWeight.Bold else FontWeight.Medium,
                            color = InkBlack,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(if (isPastStreakDay) 6.dp else 4.dp)
                                .clip(CircleShape)
                                .background(if (isPastStreakDay) BurgundyMain else SoftBorder)
                        )
                    }
                }
            }
        }
    }
}
