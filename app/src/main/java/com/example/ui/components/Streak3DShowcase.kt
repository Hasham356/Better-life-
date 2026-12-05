package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BurgundyBright
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.BurgundySoftWash
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class StreakTier(
    val minDays: Long,
    val title: String,
    val multiplierText: String,
    val tagline: String,
) {
    SPARK(0L, "Spark", "1.0x", "Complete 1 habit or challenge to ignite your chain"),
    EMBER(3L, "Ember Crest", "1.1x", "3+ days of steady daily discipline"),
    BLAZE(7L, "Blaze Prism", "1.25x", "A full week of unbroken daily momentum"),
    INFERNO(14L, "Inferno Crown", "1.5x", "Two weeks strong — habit circuit locked in"),
    ETERNAL(30L, "Eternal Spire", "2.0x", "30+ days — elite mastery & radiant crest"),
}

fun streakTierFor(streakDays: Long): StreakTier =
    StreakTier.entries.lastOrNull { streakDays >= it.minDays } ?: StreakTier.SPARK

fun nextStreakMilestone(streakDays: Long, targetDays: Long): Long {
    val safeTarget = targetDays.coerceIn(10L, 120L)
    val base = listOf(3L, 7L, 14L, 21L, 30L, 45L, 60L, 90L, 120L)
    val milestones = (base.filter { it <= safeTarget } + safeTarget).distinct().sorted()
    return milestones.firstOrNull { it > streakDays } ?: milestones.last()
}

private data class Vec3D(val x: Float, val y: Float, val z: Float) {
    operator fun minus(o: Vec3D) = Vec3D(x - o.x, y - o.y, z - o.z)
    operator fun plus(o: Vec3D) = Vec3D(x + o.x, y + o.y, z + o.z)
    fun cross(o: Vec3D) = Vec3D(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun dot(o: Vec3D): Float = x * o.x + y * o.y + z * o.z
    fun normalized(): Vec3D {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.0001f)
        return Vec3D(x / len, y / len, z / len)
    }
}

private data class Projected3D(
    val sx: Float,
    val sy: Float,
    val depth: Float,
    val viewPos: Vec3D,
)

private data class FacetDraw(
    val depth: Float,
    val draw: DrawScope.() -> Unit,
)

/**
 * True perspective-projected 3D streak monument rendered on Compose Canvas:
 * - Octagonal beveled 3D pedestal with chronometer rim notches & ground cast shadow
 * - Depth-sorted 3D orbital rings & orbiting octahedron micro-satellites
 * - Faceted 3D flame crystal shaded dynamically via 3D surface normals
 * - Rising diamond ember particles & twinkle stars scaled by streak tier
 * - Interactive drag-to-rotate 360° yaw & tilt with smooth spring recovery
 */
@Composable
fun Interactive3DStreakObject(
    streakDays: Long,
    isIgnitedToday: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
    interactive: Boolean = true,
    onDarkSurface: Boolean = true,
) {
    val tier = streakTierFor(streakDays)
    val infiniteTransition = rememberInfiniteTransition(label = "streak_3d_anim")

    val idleSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isIgnitedToday) 9500 else 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "streak_3d_spin",
    )
    val floatBob by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "streak_3d_bob",
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "streak_3d_particles",
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "streak_3d_pulse",
    )

    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

    val smoothYaw by animateFloatAsState(
        targetValue = dragYaw,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 240f),
        label = "drag_yaw",
    )
    val smoothPitch by animateFloatAsState(
        targetValue = dragPitch,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "drag_pitch",
    )

    val interactionModifier = if (interactive) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = { dragPitch = 0f },
                onDragCancel = { dragPitch = 0f },
            ) { change, dragAmount ->
                change.consume()
                dragYaw += dragAmount.x * 0.85f
                dragPitch = (dragPitch + dragAmount.y * 0.28f).coerceIn(-22f, 22f)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(interactionModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.56f
            val unit = this.size.minDimension * 0.30f

            val yawRad = ((idleSpin + smoothYaw) * PI / 180.0).toFloat()
            val pitchRad = ((23f + smoothPitch) * PI / 180.0).toFloat()
            val camDist = 4.6f
            val lightDir = Vec3D(-0.48f, 0.72f, -0.50f).normalized()

            fun transformAndProject(v: Vec3D, applySpin: Boolean = true): Projected3D {
                val rx: Float
                val rz: Float
                if (applySpin) {
                    val cY = cos(yawRad)
                    val sY = sin(yawRad)
                    rx = v.x * cY - v.z * sY
                    rz = v.x * sY + v.z * cY
                } else {
                    rx = v.x
                    rz = v.z
                }
                val ry = v.y

                val cP = cos(pitchRad)
                val sP = sin(pitchRad)
                val py = ry * cP - rz * sP
                val pz = ry * sP + rz * cP

                val depth = (camDist + pz).coerceAtLeast(1.4f)
                val scale = (camDist / depth) * unit
                return Projected3D(
                    sx = cx + rx * scale,
                    sy = cy - py * scale,
                    depth = depth,
                    viewPos = Vec3D(rx, py, pz),
                )
            }

            // 1. Ground Cast Shadow beneath 3D pedestal & floating flame
            val shadowScale = (1.0f - floatBob * 0.06f)
            val shadowProj = transformAndProject(Vec3D(0f, -0.82f, 0f), applySpin = false)
            drawOval(
                color = InkBlack.copy(alpha = if (onDarkSurface) 0.34f else 0.16f),
                topLeft = Offset(
                    shadowProj.sx - unit * 0.92f * shadowScale,
                    shadowProj.sy - unit * 0.24f * shadowScale,
                ),
                size = Size(unit * 1.84f * shadowScale, unit * 0.48f * shadowScale),
            )

            // 2. 3D Extruded Octagonal Pedestal Base
            val pedSides = 8
            val pedRadius = 0.88f
            val pedTopY = -0.48f
            val pedBotY = -0.74f
            val pedTopPts = (0 until pedSides).map { i ->
                val a = (i.toFloat() / pedSides) * 2f * PI.toFloat()
                transformAndProject(Vec3D(cos(a) * pedRadius, pedTopY, sin(a) * pedRadius))
            }
            val pedBotPts = (0 until pedSides).map { i ->
                val a = (i.toFloat() / pedSides) * 2f * PI.toFloat()
                transformAndProject(Vec3D(cos(a) * pedRadius * 1.04f, pedBotY, sin(a) * pedRadius * 1.04f))
            }

            // Draw front-facing side walls of the 3D pedestal sorted back-to-front
            val pedWalls = (0 until pedSides).map { i ->
                val next = (i + 1) % pedSides
                val avgDepth = (pedTopPts[i].depth + pedTopPts[next].depth + pedBotPts[i].depth + pedBotPts[next].depth) * 0.25f
                val faceNormal = (pedTopPts[next].viewPos - pedTopPts[i].viewPos)
                    .cross(pedBotPts[i].viewPos - pedTopPts[i].viewPos)
                    .normalized()
                val shade = (faceNormal.dot(lightDir) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val wallColor = lerp(InkBlack, InkCharcoal, shade)
                avgDepth to Pair(i, next) to wallColor
            }.sortedByDescending { it.first.first }

            pedWalls.forEach { (pairDepthIdx, wallColor) ->
                val (i, next) = pairDepthIdx.second
                val p = Path().apply {
                    moveTo(pedTopPts[i].sx, pedTopPts[i].sy)
                    lineTo(pedTopPts[next].sx, pedTopPts[next].sy)
                    lineTo(pedBotPts[next].sx, pedBotPts[next].sy)
                    lineTo(pedBotPts[i].sx, pedBotPts[i].sy)
                    close()
                }
                drawPath(p, color = wallColor)
                drawPath(
                    p,
                    color = if (onDarkSurface) PureWhite.copy(alpha = 0.14f) else InkBlack,
                    style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
                )
            }

            // Pedestal top cap deck
            val pedDeckPath = Path().apply {
                pedTopPts.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.sx, pt.sy) else lineTo(pt.sx, pt.sy)
                }
                close()
            }
            drawPath(
                pedDeckPath,
                color = if (isIgnitedToday) BurgundyDeep else InkCharcoal,
            )
            drawPath(
                pedDeckPath,
                color = PureWhite.copy(alpha = if (isIgnitedToday) 0.52f else 0.28f),
                style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Round),
            )

            // Bezel chronometer notch ticks around pedestal top rim
            for (i in 0 until pedSides) {
                val outerPt = pedTopPts[i]
                val a = (i.toFloat() / pedSides) * 2f * PI.toFloat()
                val innerPt = transformAndProject(
                    Vec3D(cos(a) * pedRadius * 0.76f, pedTopY, sin(a) * pedRadius * 0.76f)
                )
                drawLine(
                    color = PureWhite.copy(alpha = if (isIgnitedToday) 0.55f else 0.25f),
                    start = Offset(outerPt.sx, outerPt.sy),
                    end = Offset(innerPt.sx, innerPt.sy),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Pulsing ignition energy ring on pedestal deck
            val ringCenterProj = transformAndProject(Vec3D(0f, pedTopY + 0.02f, 0f), applySpin = false)
            val ringR = unit * 0.55f * (0.85f + 0.18f * pulseGlow)
            drawOval(
                color = if (isIgnitedToday) {
                    PureWhite.copy(alpha = 0.55f * pulseGlow)
                } else {
                    BurgundyBright.copy(alpha = 0.6f * pulseGlow)
                },
                topLeft = Offset(ringCenterProj.sx - ringR, ringCenterProj.sy - ringR * 0.34f),
                size = Size(ringR * 2f, ringR * 0.68f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = if (isIgnitedToday) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                ),
            )

            // 3. Collect Depth-Sorted 3D Crystal Flame Facets + 3D Orbital Rings + 3D Satellites
            val drawQueue = mutableListOf<FacetDraw>()
            val bobY = floatBob * 0.085f

            // Build faceted 3D flame crystal vertices
            val crystalSegments = 8
            val beltRadius = if (tier.minDays >= 14L) 0.54f else 0.48f
            val beltY = 0.02f + bobY
            val apexHeight = when {
                tier.minDays >= 30L -> 1.18f
                tier.minDays >= 14L -> 1.06f
                tier.minDays >= 7L -> 0.96f
                else -> 0.88f
            } + bobY
            val keelY = -0.34f + bobY

            val apexWorld = Vec3D(0.03f, apexHeight, 0f)
            val keelWorld = Vec3D(0f, keelY, 0f)
            val beltWorld = (0 until crystalSegments).map { i ->
                val a = (i.toFloat() / crystalSegments) * 2f * PI.toFloat()
                // Subtle flame ripple modulation on alternating vertices
                val rMod = beltRadius * if (i % 2 == 0) 1.08f else 0.90f
                val yMod = beltY + if (i % 2 == 0) 0.04f else -0.04f
                Vec3D(cos(a) * rMod, yMod, sin(a) * rMod)
            }

            val apexProj = transformAndProject(apexWorld)
            val keelProj = transformAndProject(keelWorld)
            val beltProj = beltWorld.map { transformAndProject(it) }

            // Upper & lower crystal facets with true normal-based lighting
            fun addCrystalTriangle(p0: Projected3D, p1: Projected3D, p2: Projected3D, isUpper: Boolean) {
                val e1 = p1.viewPos - p0.viewPos
                val e2 = p2.viewPos - p0.viewPos
                val normal = e1.cross(e2)
                // Back-face culling for clean solid 3D convex crystal
                if (normal.z >= 0.02f) return
                val n = normal.normalized()
                val diffuse = (n.dot(lightDir) * 0.5f + 0.5f).coerceIn(0f, 1f)

                val baseDark = if (isIgnitedToday) BurgundyDeep else InkBlack
                val baseMid = if (isIgnitedToday) BurgundyMain else InkCharcoal
                val baseLight = if (isIgnitedToday) BurgundyBright else MutedInk

                val fillColor = when {
                    !isIgnitedToday -> lerp(baseDark, baseLight, diffuse * 0.85f)
                    diffuse > 0.78f -> lerp(baseLight, PureWhite, (diffuse - 0.78f) * 2.1f)
                    diffuse > 0.42f -> lerp(baseMid, baseLight, (diffuse - 0.42f) / 0.36f)
                    else -> lerp(baseDark, baseMid, diffuse / 0.42f)
                }

                val avgDepth = (p0.depth + p1.depth + p2.depth) / 3f
                drawQueue.add(
                    FacetDraw(depth = avgDepth) {
                        val tri = Path().apply {
                            moveTo(p0.sx, p0.sy)
                            lineTo(p1.sx, p1.sy)
                            lineTo(p2.sx, p2.sy)
                            close()
                        }
                        drawPath(tri, color = fillColor)
                        drawPath(
                            tri,
                            color = if (isIgnitedToday) {
                                PureWhite.copy(alpha = if (isUpper) 0.42f else 0.24f)
                            } else {
                                PureWhite.copy(alpha = 0.20f)
                            },
                            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
                        )
                    }
                )
            }

            for (i in 0 until crystalSegments) {
                val next = (i + 1) % crystalSegments
                addCrystalTriangle(apexProj, beltProj[i], beltProj[next], isUpper = true)
                addCrystalTriangle(keelProj, beltProj[next], beltProj[i], isUpper = false)
            }

            // Inner glowing core diamond floating in front/center of crystal belly
            val coreCenter = transformAndProject(Vec3D(0f, 0.16f + bobY, 0f))
            drawQueue.add(
                FacetDraw(depth = coreCenter.depth + 0.05f) {
                    val coreR = unit * (0.14f + 0.03f * pulseGlow)
                    drawFourPointStar(
                        center = Offset(coreCenter.sx, coreCenter.sy),
                        radius = coreR,
                        color = if (isIgnitedToday) PureWhite.copy(alpha = 0.90f) else BurgundyBright,
                    )
                }
            )

            // 3D Crown Halo / Secondary Orbital Ring for Blaze (7d+) & higher
            val ringCount = when {
                tier.minDays >= 30L -> 2
                tier.minDays >= 3L -> 1
                else -> 0
            }
            for (rIdx in 0 until ringCount) {
                val ringSegs = 28
                val tiltAngle = if (rIdx == 0) 0.36f else -0.44f
                val rRadius = if (rIdx == 0) 0.92f else 1.08f
                val ringY = 0.16f + bobY
                val spinOffset = (idleSpin * (if (rIdx == 0) 1.1f else -0.8f) * PI / 180.0).toFloat()

                for (s in 0 until ringSegs) {
                    val a0 = (s.toFloat() / ringSegs) * 2f * PI.toFloat() + spinOffset
                    val a1 = ((s + 1).toFloat() / ringSegs) * 2f * PI.toFloat() + spinOffset
                    fun ringPoint(a: Float): Vec3D {
                        val lx = cos(a) * rRadius
                        val lz = sin(a) * rRadius
                        val ly = sin(a) * rRadius * sin(tiltAngle)
                        return Vec3D(lx, ringY + ly, lz * cos(tiltAngle))
                    }
                    val p0 = transformAndProject(ringPoint(a0), applySpin = false)
                    val p1 = transformAndProject(ringPoint(a1), applySpin = false)
                    val avgD = (p0.depth + p1.depth) * 0.5f
                    drawQueue.add(
                        FacetDraw(depth = avgD) {
                            drawLine(
                                color = if (rIdx == 0) {
                                    PureWhite.copy(alpha = if (isIgnitedToday) 0.62f else 0.28f)
                                } else {
                                    BurgundySoftWash.copy(alpha = 0.72f)
                                },
                                start = Offset(p0.sx, p0.sy),
                                end = Offset(p1.sx, p1.sy),
                                strokeWidth = if (avgD < camDist) 1.7.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    )
                }
            }

            // Orbiting 3D Micro-Octahedron Satellites (3D gems orbiting the flame!)
            val satCount = when {
                tier.minDays >= 30L -> 4
                tier.minDays >= 14L -> 3
                tier.minDays >= 3L -> 2
                else -> 1
            }
            for (satIdx in 0 until satCount) {
                val baseAngle = (satIdx.toFloat() / satCount) * 2f * PI.toFloat()
                val satAngle = baseAngle + (idleSpin * 1.4f * PI / 180.0).toFloat()
                val satOrbitR = 0.88f + (satIdx % 2) * 0.16f
                val satY = 0.14f + bobY + sin(satAngle * 2f) * 0.16f
                val satPos = Vec3D(cos(satAngle) * satOrbitR, satY, sin(satAngle) * satOrbitR)
                val satProj = transformAndProject(satPos, applySpin = false)
                val satSize = unit * 0.11f * (camDist / satProj.depth)

                drawQueue.add(
                    FacetDraw(depth = satProj.depth) {
                        val center = Offset(satProj.sx, satProj.sy)
                        // Mini 3D shaded diamond with dark left facet & bright right facet
                        val leftHalf = Path().apply {
                            moveTo(center.x, center.y - satSize * 1.35f)
                            lineTo(center.x - satSize, center.y)
                            lineTo(center.x, center.y + satSize * 1.35f)
                            close()
                        }
                        val rightHalf = Path().apply {
                            moveTo(center.x, center.y - satSize * 1.35f)
                            lineTo(center.x + satSize, center.y)
                            lineTo(center.x, center.y + satSize * 1.35f)
                            close()
                        }
                        drawPath(leftHalf, color = if (satIdx % 2 == 0) InkBlack else BurgundyDeep)
                        drawPath(rightHalf, color = if (satIdx % 2 == 0) PureWhite else BurgundyBright)
                        drawLine(
                            color = PureWhite.copy(alpha = 0.65f),
                            start = Offset(center.x, center.y - satSize * 1.35f),
                            end = Offset(center.x, center.y + satSize * 1.35f),
                            strokeWidth = 0.9.dp.toPx(),
                        )
                    }
                )
            }

            // Execute Painter's algorithm (back to front)
            drawQueue.sortByDescending { it.depth }
            drawQueue.forEach { it.draw(this) }

            // 4. Tiny Details: Rising Ember Diamond Particles & Twinkle Stars
            val emberCount = if (isIgnitedToday) 6 else 2
            for (eIdx in 0 until emberCount) {
                val p = (particlePhase + eIdx / emberCount.toFloat()) % 1f
                val angle = eIdx * 1.7f
                val driftX = sin(p * 2f * PI.toFloat() + angle) * unit * 0.24f + cos(angle) * unit * 0.42f
                val riseY = cy + unit * 0.35f - p * unit * 1.75f
                val alpha = (1f - p) * sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val r = unit * (0.065f * (1f - p * 0.45f))
                drawFourPointStar(
                    center = Offset(cx + driftX, riseY),
                    radius = r,
                    color = if (eIdx % 2 == 0) PureWhite.copy(alpha = alpha) else BurgundyBright.copy(alpha = alpha),
                )
            }

            if (tier.minDays >= 7L && isIgnitedToday) {
                drawFourPointStar(
                    center = Offset(cx + unit * 0.95f, cy - unit * 0.92f),
                    radius = 5.5.dp.toPx() * (0.7f + 0.3f * pulseGlow),
                    color = PureWhite.copy(alpha = 0.85f),
                )
                drawFourPointStar(
                    center = Offset(cx - unit * 0.98f, cy - unit * 0.68f),
                    radius = 4.dp.toPx() * (1.1f - 0.3f * pulseGlow),
                    color = PureWhite.copy(alpha = 0.7f),
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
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

/**
 * Compact 3D Streak Momentum card for the Today Dashboard, featuring:
 * - Live miniature 3D flame crystal monument
 * - Animated rolling streak digit + Tier multiplier chip
 * - 7-day micro diamond chain showing unbroken days + today's ignition slot
 * - Next milestone circular progress ring
 */
@Composable
fun StreakMomentumStrip(
    streakDays: Long,
    longestStreak: Long,
    targetDays: Long,
    isIgnitedToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tier = streakTierFor(streakDays)
    val nextMilestone = nextStreakMilestone(streakDays, targetDays)
    val daysRemaining = (nextMilestone - streakDays).coerceAtLeast(0L)
    val milestoneProgress by animateFloatAsState(
        targetValue = (streakDays.toFloat() / nextMilestone.coerceAtLeast(1L).toFloat()).coerceIn(0.05f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "streak_strip_progress",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "streak_strip_pulse")
    val sparkAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "spark_alpha",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (isIgnitedToday) 1.5.dp else 1.3.dp,
            color = if (isIgnitedToday) BurgundyMain else InkBlack.copy(alpha = 0.78f),
        ),
        shape = RoundedCornerShape(26.dp),
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_streak_momentum_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: 3D Pedestal Monument inside crisp circular obsidian frame
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(InkBlack, BurgundyDeep)
                        )
                    )
                    .border(1.2.dp, BurgundyMain, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Interactive3DStreakObject(
                    streakDays = streakDays,
                    isIgnitedToday = isIgnitedToday,
                    size = 70.dp,
                    interactive = false,
                    onDarkSurface = true,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Middle: Streak count, tier pill, ignited status & 7-day diamond chain
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedContent(
                        targetState = streakDays,
                        transitionSpec = {
                            (slideInVertically { -it } + fadeIn()) togetherWith
                                (slideOutVertically { it } + fadeOut())
                        },
                        label = "streak_count_anim",
                    ) { count ->
                        Text(
                            text = "${count}d Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                    }
                    Surface(
                        color = BurgundySoftWash,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "${tier.title} • ${tier.multiplierText}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BurgundyMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                // 7-slot micro flame chain (6 past/active slots + today's ignition slot)
                val litPastCount = if (isIgnitedToday) {
                    (streakDays - 1L).coerceIn(0L, 6L).toInt()
                } else {
                    streakDays.coerceIn(0L, 6L).toInt()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (slot in 0 until 6) {
                        val filled = slot >= (6 - litPastCount)
                        Box(
                            modifier = Modifier
                                .size(width = 16.dp, height = 7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (filled) InkBlack else SoftStone)
                                .border(
                                    0.8.dp,
                                    if (filled) InkBlack else SoftBorder,
                                    RoundedCornerShape(4.dp),
                                )
                        )
                    }
                    // Today's ignition anchor slot
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (isIgnitedToday) BurgundyMain
                                else BurgundySoftWash.copy(alpha = sparkAlpha)
                            )
                            .border(
                                1.dp,
                                BurgundyMain,
                                RoundedCornerShape(5.dp),
                            )
                    )
                }

                Text(
                    text = if (isIgnitedToday) {
                        "Ignited today • Best ${longestStreak}d"
                    } else {
                        "Complete 1 habit today to keep your flame alive"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isIgnitedToday) BurgundyMain else MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Circular milestone countdown ring
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 3.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    drawArc(
                        color = SoftStone,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = 4.dp.toPx()),
                    )
                    drawArc(
                        color = BurgundyMain,
                        startAngle = -90f,
                        sweepAngle = 360f * milestoneProgress,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${nextMilestone}D",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                    )
                    Text(
                        text = if (daysRemaining == 0L) "MAX" else "-${daysRemaining}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurgundyMain,
                    )
                }
            }
        }
    }
}

/**
 * Full Interactive 3D Streak Monument Hero Card for ArenaScreen with drag-to-rotate 3D crest,
 * telemetry pills, next-milestone progress bar, and 3D extruded milestone pedestals.
 */
@Composable
fun StreakMonumentHeroCard(
    streakDays: Long,
    longestStreak: Long,
    auraLevel: Long,
    targetDays: Long,
    isIgnitedToday: Boolean,
    milestones: List<Long>,
    onInspect3D: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tier = streakTierFor(streakDays)
    val nextMilestone = nextStreakMilestone(streakDays, targetDays)
    val daysToNext = (nextMilestone - streakDays).coerceAtLeast(0L)
    val nextProgress = (streakDays.toFloat() / nextMilestone.coerceAtLeast(1L).toFloat()).coerceIn(0.05f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = BurgundyMain),
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.5.dp, InkBlack.copy(alpha = 0.25f)),
        modifier = modifier.testTag("arena_streak_monument_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(BurgundyMain, BurgundyDeep)
                    )
                )
                .drawBehind {
                    // Subtle architectural micro-dot matrix texture
                    val step = 18.dp.toPx()
                    var x = step * 0.5f
                    while (x < size.width) {
                        var y = step * 0.5f
                        while (y < size.height) {
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.05f),
                                radius = 1.1.dp.toPx(),
                                center = Offset(x, y),
                            )
                            y += step
                        }
                        x += step
                    }
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Header Row: Tier Badge + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = InkBlack,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_flame),
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = tier.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                }

                Surface(
                    color = if (isIgnitedToday) PureWhite else InkBlack.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = if (isIgnitedToday) null else BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = if (isIgnitedToday) "IGNITED TODAY" else "READY FOR SPARK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isIgnitedToday) BurgundyMain else PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Center 3D Interactive Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(InkBlack.copy(alpha = 0.24f))
                    .border(1.dp, PureWhite.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = streakDays,
                                transitionSpec = {
                                    (slideInVertically { -it } + fadeIn()) togetherWith
                                        (slideOutVertically { it } + fadeOut())
                                },
                                label = "arena_streak_digits",
                            ) { count ->
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.displayLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                            }
                            Text(
                                text = if (streakDays == 1L) "DAY STREAK" else "DAY STREAK",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tier.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f),
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Interactive3DStreakObject(
                            streakDays = streakDays,
                            isIgnitedToday = isIgnitedToday,
                            size = 152.dp,
                            interactive = true,
                            onDarkSurface = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Drag 3D crest to spin",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.72f),
                        )
                        Surface(
                            onClick = onInspect3D,
                            color = PureWhite,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_3d_streak_vault_button"),
                        ) {
                            Text(
                                text = "Tiers & 3D Vault",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // 3 Micro Telemetry Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StreakMicroStatPill(
                    label = "BEST",
                    value = "${longestStreak}d",
                    modifier = Modifier.weight(1f),
                )
                StreakMicroStatPill(
                    label = "PACE BONUS",
                    value = tier.multiplierText,
                    modifier = Modifier.weight(1f),
                )
                StreakMicroStatPill(
                    label = "AURA",
                    value = "LV $auraLevel",
                    modifier = Modifier.weight(1f),
                )
            }

            // Next Milestone Animated Progress Track
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (daysToNext == 0L) "Top Milestone Reached!" else "Next Crest: ${nextMilestone}D (+${nextMilestone * 15} pts)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                    )
                    Text(
                        text = if (daysToNext == 0L) "100%" else "${daysToNext}d left",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.85f),
                    )
                }
                AnimatedStatBar(
                    progress = nextProgress,
                    accentColor = PureWhite,
                    trackColor = PureWhite.copy(alpha = 0.22f),
                    height = 7.dp,
                )
            }

            // 3D Milestone Pedestal Chain
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                milestones.forEach { milestone ->
                    val reached = longestStreak >= milestone
                    val isNextTarget = !reached && milestone == nextMilestone
                    Milestone3DPedestalCard(
                        milestoneDays = milestone,
                        reached = reached,
                        isNextTarget = isNextTarget,
                        onClick = onInspect3D,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakMicroStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PureWhite.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.72f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
            )
        }
    }
}

@Composable
private fun Milestone3DPedestalCard(
    milestoneDays: Long,
    reached: Boolean,
    isNextTarget: Boolean,
    onClick: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "milestone_gem_$milestoneDays")
    val gemHover by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gem_hover",
    )

    Surface(
        onClick = onClick,
        color = when {
            reached -> InkBlack
            isNextTarget -> PureWhite
            else -> PureWhite.copy(alpha = 0.90f)
        },
        border = when {
            isNextTarget -> BorderStroke(2.dp, InkBlack)
            reached -> BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.4f))
            else -> BorderStroke(1.dp, SoftBorder)
        },
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Mini 3D Isometric Faceted Diamond + Pedestal Plinth
            Canvas(
                modifier = Modifier
                    .size(30.dp)
                    .graphicsLayer {
                        translationY = if (reached || isNextTarget) gemHover else 0f
                    }
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.45f
                val r = size.minDimension * 0.34f

                // Mini 3D Plinth base at bottom
                val plinthW = r * 1.2f
                val plinthY = size.height * 0.84f
                drawOval(
                    color = if (reached) PureWhite.copy(alpha = 0.22f) else InkBlack.copy(alpha = 0.14f),
                    topLeft = Offset(cx - plinthW, plinthY - r * 0.3f),
                    size = Size(plinthW * 2f, r * 0.6f),
                )

                // 3D 4-facet Octahedron Diamond
                val topPt = Offset(cx, cy - r * 1.15f)
                val botPt = Offset(cx, cy + r * 0.95f)
                val leftPt = Offset(cx - r * 0.88f, cy)
                val rightPt = Offset(cx + r * 0.88f, cy)
                val midPt = Offset(cx, cy + r * 0.14f)

                val topLeftFace = Path().apply {
                    moveTo(topPt.x, topPt.y); lineTo(leftPt.x, leftPt.y); lineTo(midPt.x, midPt.y); close()
                }
                val topRightFace = Path().apply {
                    moveTo(topPt.x, topPt.y); lineTo(midPt.x, midPt.y); lineTo(rightPt.x, rightPt.y); close()
                }
                val botLeftFace = Path().apply {
                    moveTo(leftPt.x, leftPt.y); lineTo(botPt.x, botPt.y); lineTo(midPt.x, midPt.y); close()
                }
                val botRightFace = Path().apply {
                    moveTo(midPt.x, midPt.y); lineTo(botPt.x, botPt.y); lineTo(rightPt.x, rightPt.y); close()
                }

                when {
                    reached -> {
                        drawPath(topLeftFace, BurgundyBright)
                        drawPath(topRightFace, PureWhite)
                        drawPath(botLeftFace, BurgundyDeep)
                        drawPath(botRightFace, BurgundyMain)
                    }
                    isNextTarget -> {
                        drawPath(topLeftFace, BurgundyMain)
                        drawPath(topRightFace, BurgundyBright)
                        drawPath(botLeftFace, InkBlack)
                        drawPath(botRightFace, BurgundyDeep)
                    }
                    else -> {
                        drawPath(topLeftFace, SoftStone)
                        drawPath(topRightFace, PureWhite)
                        drawPath(botLeftFace, SoftBorder)
                        drawPath(botRightFace, SoftStone)
                    }
                }
                val outline = Path().apply {
                    moveTo(topPt.x, topPt.y); lineTo(rightPt.x, rightPt.y); lineTo(botPt.x, botPt.y); lineTo(leftPt.x, leftPt.y); close()
                }
                drawPath(
                    outline,
                    color = if (reached) PureWhite.copy(alpha = 0.7f) else InkBlack.copy(alpha = 0.55f),
                    style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
                )
            }

            Text(
                text = "${milestoneDays}D",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (reached) PureWhite else InkBlack,
            )
            Text(
                text = when {
                    reached -> "Unlocked"
                    isNextTarget -> "Next"
                    else -> "+${milestoneDays * 15}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    reached -> PureWhite.copy(alpha = 0.8f)
                    isNextTarget -> BurgundyMain
                    else -> MutedInk
                },
            )
        }
    }
}

/**
 * Interactive 3D Streak Vault & Celebration Dialog — users can drag to spin their 3D crystal
 * monument and inspect all 5 Streak Tiers.
 */
@Composable
fun StreakDetail3DDialog(
    streakDays: Long,
    longestStreak: Long,
    targetDays: Long,
    isIgnitedToday: Boolean,
    isCelebration: Boolean = false,
    onDismiss: () -> Unit,
) {
    val tier = streakTierFor(streakDays)
    val nextMilestone = nextStreakMilestone(streakDays, targetDays)
    val remaining = (nextMilestone - streakDays).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(30.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = if (isCelebration || isIgnitedToday) BurgundyMain else InkBlack,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = when {
                            isCelebration -> "FLAME IGNITED!"
                            isIgnitedToday -> "STREAK SECURED TODAY"
                            else -> "3D STREAK VAULT"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(InkBlack, BurgundyDeep)
                            )
                        )
                        .border(1.5.dp, BurgundyMain, RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Interactive3DStreakObject(
                        streakDays = streakDays,
                        isIgnitedToday = isIgnitedToday,
                        size = 176.dp,
                        interactive = true,
                        onDarkSurface = true,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Drag above to rotate in 3D",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$streakDays-Day ${tier.title}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                    textAlign = TextAlign.Center,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (remaining > 0L) {
                        "$remaining more day${if (remaining == 1L) "" else "s"} to unlock your ${nextMilestone}D Crest • Best streak: ${longestStreak}d"
                    } else {
                        "Maximum milestone unlocked! Best streak: ${longestStreak}d"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Tier Evolution Ladder
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StreakTier.entries.forEach { t ->
                        val unlocked = longestStreak >= t.minDays || streakDays >= t.minDays
                        val active = tier == t
                        Surface(
                            color = when {
                                active -> BurgundySoftWash
                                unlocked -> SoftStone
                                else -> PureWhite
                            },
                            border = BorderStroke(
                                width = if (active) 1.4.dp else 1.dp,
                                color = if (active) BurgundyMain else SoftBorder,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active -> BurgundyMain
                                                    unlocked -> InkBlack
                                                    else -> SoftBorder
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${t.title} (${t.minDays}d+)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (unlocked) InkBlack else MutedInk,
                                    )
                                }
                                Text(
                                    text = t.multiplierText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) BurgundyMain else MutedInk,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = InkBlack,
                    contentColor = PureWhite,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("close_3d_streak_dialog_button"),
            ) {
                Text(
                    text = if (isCelebration) "Keep Going!" else "Done",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}
