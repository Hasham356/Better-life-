package com.example.ui.components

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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RoadmapPhase
import com.example.ui.theme.CleanEmerald
import com.example.ui.theme.FlameRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PastelLemon
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMist
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyNodeBlue
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.theme.SoftTrack
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class Road3DNodeState(
    val phase: RoadmapPhase,
    val index: Int,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val isFinal: Boolean,
    val isSelected: Boolean,
)

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val depth: Float,
    val scale: Float,
)

private data class Prop3D(
    val pos: Vec3,
    val kind: Int, // 0 = pine tree, 1 = mountain peak, 2 = milestone pillar
    val size: Float,
    val color: Color,
)

private data class DepthDrawItem(
    val depth: Float,
    val draw: DrawScope.() -> Unit,
)

/**
 * Interactive overhead slightly-tilted 3D roadmap landscape with true perspective projection,
 * extruded 3D winding highway, depth-sorted 3D checkpoint pedestals, animated traveler beacon,
 * and interactive vector checkpoint pins.
 */
@Composable
fun Interactive3DRoadmapStage(
    nodes: List<Road3DNodeState>,
    currentDay: Long,
    targetDays: Long,
    selectedPhaseNumber: Long,
    cameraFocusY: Float,
    tiltAngleDeg: Float,
    yawOffsetDeg: Float,
    onCameraDrag: (deltaForward: Float, deltaYaw: Float) -> Unit,
    onSelectNode: (RoadmapPhase) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "road3d_anim")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_phase",
    )
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "flow_phase",
    )

    val animatedCamY by animateFloatAsState(
        targetValue = cameraFocusY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "cam_y",
    )
    val animatedTilt by animateFloatAsState(
        targetValue = tiltAngleDeg.coerceIn(30f, 64f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "cam_tilt",
    )
    val animatedYaw by animateFloatAsState(
        targetValue = yawOffsetDeg.coerceIn(-28f, 28f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "cam_yaw",
    )

    val nodeCount = nodes.size.coerceAtLeast(1)
    val spacingY = 1.35f
    val totalLengthY = ((nodeCount - 1).coerceAtLeast(1)) * spacingY + 1.1f

    // Continuous 3D spline function along normalized progress t in 0..1
    fun roadPointAt(tNorm: Float): Vec3 {
        val t = tNorm.coerceIn(0f, 1f)
        val wy = t * ((nodeCount - 1).coerceAtLeast(1) * spacingY)
        val waves = (nodeCount.coerceAtLeast(2) * 0.65f) * PI.toFloat()
        val wx = sin(t * waves + 0.35f) * 0.85f
        val wz = 0.14f + t * 0.68f + 0.06f * sin(t * waves * 0.5f)
        return Vec3(wx, wy, wz)
    }

    val safeDays = targetDays.coerceIn(10L, 120L).toFloat()
    val playerProgressNorm = ((currentDay - 1L).toFloat() / (safeDays - 1f).coerceAtLeast(1f))
        .coerceIn(0f, 1f)

    val checkpointWorlds = remember(nodes) {
        nodes.mapIndexed { idx, node ->
            val t = if (nodeCount <= 1) 0.5f else idx.toFloat() / (nodeCount - 1).toFloat()
            node to roadPointAt(t)
        }
    }

    val scenicProps = remember(nodeCount) {
        val list = mutableListOf<Prop3D>()
        val steps = (nodeCount * 3).coerceAtLeast(6)
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val p = roadPointAt(t)
            val side = if (i % 2 == 0) 1f else -1f
            val treeOffset = 0.72f + ((i * 37) % 5) * 0.14f
            list.add(
                Prop3D(
                    pos = Vec3(p.x + side * treeOffset, p.y + 0.18f, 0f),
                    kind = 0,
                    size = 0.24f + (i % 3) * 0.05f,
                    color = if (i % 3 == 0) PastelMint else PastelSky,
                )
            )
            if (i % 2 == 1) {
                list.add(
                    Prop3D(
                        pos = Vec3(p.x - side * (treeOffset + 0.45f), p.y - 0.1f, 0f),
                        kind = 1,
                        size = 0.38f + (i % 2) * 0.15f,
                        color = PastelMist,
                    )
                )
            }
        }
        // Summit mountains framing the finish
        val summit = roadPointAt(1f)
        list.add(Prop3D(Vec3(summit.x - 1.25f, summit.y + 1.05f, 0f), kind = 1, size = 0.95f, color = PastelMist))
        list.add(Prop3D(Vec3(summit.x + 1.15f, summit.y + 1.20f, 0f), kind = 1, size = 1.10f, color = PastelPeach))
        list.add(Prop3D(Vec3(summit.x, summit.y + 1.45f, 0f), kind = 1, size = 1.25f, color = PastelLemon))
        list
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(PastelSky.copy(alpha = 0.55f), SoftStone, PureWhite)
                )
            )
            .border(1.5.dp, SoftBorder, RoundedCornerShape(30.dp))
            .pointerInput(totalLengthY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val forwardDelta = (dragAmount.y / size.height.toFloat()) * 4.2f
                    val yawDelta = (dragAmount.x / size.width.toFloat()) * 28f
                    onCameraDrag(forwardDelta, yawDelta)
                }
            }
            .testTag("roadmap_3d_stage")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val camTarget = Vec3(0f, animatedCamY, 0.25f)
        val pitchRad = animatedTilt * (PI.toFloat() / 180f)
        val yawRad = animatedYaw * (PI.toFloat() / 180f)
        val camDist = 5.4f
        val fovScale = minOf(widthPx, heightPx) * 1.48f

        fun project(w: Vec3): ProjectedPoint {
            val dx = w.x - camTarget.x
            val dy = w.y - camTarget.y
            val dz = w.z - camTarget.z

            val rx = dx * cos(yawRad) - dy * sin(yawRad)
            val ry = dx * sin(yawRad) + dy * cos(yawRad)
            val rz = dz

            val vy = ry * sin(pitchRad) + rz * cos(pitchRad)
            val depth = (camDist + ry * cos(pitchRad) - rz * sin(pitchRad)).coerceAtLeast(1.1f)
            val pScale = fovScale / depth
            val sx = widthPx * 0.5f + rx * pScale
            val sy = heightPx * 0.56f - vy * pScale
            return ProjectedPoint(sx, sy, depth, pScale)
        }

        // Compute projected screen anchors for interactive vector checkpoint pins
        val projectedCheckpoints = remember(
            checkpointWorlds,
            animatedCamY,
            animatedTilt,
            animatedYaw,
            widthPx,
            heightPx,
            pulsePhase,
        ) {
            checkpointWorlds.map { (node, worldPos) ->
                val bob = if (node.isCurrent) 0.05f * pulsePhase else 0f
                val topAnchor = project(Vec3(worldPos.x, worldPos.y, worldPos.z + 0.34f + bob))
                node to topAnchor
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val drawQueue = mutableListOf<DepthDrawItem>()

            // 1. Overhead tilted 3D Terrain Grid on z = 0
            val gridMinY = -0.8f
            val gridMaxY = totalLengthY + 1.8f
            var gy = gridMinY
            while (gy <= gridMaxY) {
                val pLeft = project(Vec3(-2.6f, gy, 0f))
                val pRight = project(Vec3(2.6f, gy, 0f))
                if (pLeft.depth > 1.2f && pRight.depth > 1.2f) {
                    drawLine(
                        color = SoftBorder.copy(alpha = 0.72f),
                        start = Offset(pLeft.sx, pLeft.sy),
                        end = Offset(pRight.sx, pRight.sy),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                gy += 0.65f
            }
            for (gxIdx in -4..4) {
                val gx = gxIdx * 0.65f
                val pStart = project(Vec3(gx, gridMinY, 0f))
                val pEnd = project(Vec3(gx, gridMaxY, 0f))
                drawLine(
                    color = SoftBorder.copy(alpha = 0.52f),
                    start = Offset(pStart.sx, pStart.sy),
                    end = Offset(pEnd.sx, pEnd.sy),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // 2. Extruded 3D Winding Highway segments
            val roadSamples = (nodeCount * 14).coerceIn(28, 120)
            val roadHalfW = 0.22f
            val roadThickness = 0.14f

            for (i in 0 until roadSamples) {
                val t0 = i.toFloat() / roadSamples.toFloat()
                val t1 = (i + 1).toFloat() / roadSamples.toFloat()
                val p0 = roadPointAt(t0)
                val p1 = roadPointAt(t1)
                val dirX = p1.x - p0.x
                val dirY = p1.y - p0.y
                val len = kotlin.math.sqrt(dirX * dirX + dirY * dirY).coerceAtLeast(0.0001f)
                val nx = -dirY / len
                val ny = dirX / len

                val l0 = Vec3(p0.x + nx * roadHalfW, p0.y + ny * roadHalfW, p0.z)
                val r0 = Vec3(p0.x - nx * roadHalfW, p0.y - ny * roadHalfW, p0.z)
                val l1 = Vec3(p1.x + nx * roadHalfW, p1.y + ny * roadHalfW, p1.z)
                val r1 = Vec3(p1.x - nx * roadHalfW, p1.y - ny * roadHalfW, p1.z)

                val l0Base = Vec3(l0.x, l0.y, (l0.z - roadThickness).coerceAtLeast(0.01f))
                val r0Base = Vec3(r0.x, r0.y, (r0.z - roadThickness).coerceAtLeast(0.01f))
                val l1Base = Vec3(l1.x, l1.y, (l1.z - roadThickness).coerceAtLeast(0.01f))
                val r1Base = Vec3(r1.x, r1.y, (r1.z - roadThickness).coerceAtLeast(0.01f))

                val sL0 = project(Vec3(l0.x, l0.y, 0f))
                val sR0 = project(Vec3(r0.x, r0.y, 0f))
                val sL1 = project(Vec3(l1.x, l1.y, 0f))
                val sR1 = project(Vec3(r1.x, r1.y, 0f))

                val pL0 = project(l0)
                val pR0 = project(r0)
                val pL1 = project(l1)
                val pR1 = project(r1)

                val pL0B = project(l0Base)
                val pR0B = project(r0Base)
                val pL1B = project(l1Base)
                val pR1B = project(r1Base)

                val pC0 = project(p0)
                val pC1 = project(p1)
                val avgDepth = (pC0.depth + pC1.depth) * 0.5f

                val isCompletedSeg = t1 <= playerProgressNorm + 0.015f
                val isCurrentSeg = t0 <= playerProgressNorm && t1 >= playerProgressNorm

                val deckColor = when {
                    isCompletedSeg -> CleanEmerald
                    isCurrentSeg -> InkBlack
                    else -> InkCharcoal.copy(alpha = 0.82f)
                }
                val wallColor = when {
                    isCompletedSeg -> CleanEmerald.copy(alpha = 0.65f)
                    else -> InkBlack
                }

                drawQueue.add(
                    DepthDrawItem(depth = avgDepth + 0.08f) {
                        // Ground shadow beneath elevated 3D highway
                        val shadowPath = Path().apply {
                            moveTo(sL0.sx, sL0.sy)
                            lineTo(sR0.sx, sR0.sy)
                            lineTo(sR1.sx, sR1.sy)
                            lineTo(sL1.sx, sL1.sy)
                            close()
                        }
                        drawPath(shadowPath, color = InkBlack.copy(alpha = 0.09f))

                        // Left & right extruded 3D bridge side walls
                        val leftWall = Path().apply {
                            moveTo(pL0.sx, pL0.sy)
                            lineTo(pL1.sx, pL1.sy)
                            lineTo(pL1B.sx, pL1B.sy)
                            lineTo(pL0B.sx, pL0B.sy)
                            close()
                        }
                        drawPath(leftWall, color = wallColor)

                        val rightWall = Path().apply {
                            moveTo(pR0.sx, pR0.sy)
                            lineTo(pR1.sx, pR1.sy)
                            lineTo(pR1B.sx, pR1B.sy)
                            lineTo(pR0B.sx, pR0B.sy)
                            close()
                        }
                        drawPath(rightWall, color = wallColor)

                        // Top road deck surface
                        val deckPath = Path().apply {
                            moveTo(pL0.sx, pL0.sy)
                            lineTo(pR0.sx, pR0.sy)
                            lineTo(pR1.sx, pR1.sy)
                            lineTo(pL1.sx, pL1.sy)
                            close()
                        }
                        drawPath(deckPath, color = deckColor)

                        // Crisp white curb edge lines
                        drawLine(
                            color = PureWhite.copy(alpha = 0.55f),
                            start = Offset(pL0.sx, pL0.sy),
                            end = Offset(pL1.sx, pL1.sy),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                        drawLine(
                            color = PureWhite.copy(alpha = 0.55f),
                            start = Offset(pR0.sx, pR0.sy),
                            end = Offset(pR1.sx, pR1.sy),
                            strokeWidth = 1.4.dp.toPx(),
                        )

                        // Animated dashed lane marking
                        if (i % 2 == 0) {
                            drawLine(
                                color = if (isCompletedSeg) PureWhite else PureWhite.copy(alpha = 0.72f),
                                start = Offset(pC0.sx, pC0.sy),
                                end = Offset(pC1.sx, pC1.sy),
                                strokeWidth = (1.9f * (pC0.scale / 110f)).coerceIn(1.2f, 3.5f).dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                )
            }

            // Animated glowing energy beads flowing along the 3D completed path
            for (beadIdx in 0..3) {
                val beadNorm = ((flowPhase + beadIdx * 0.25f) % 1f) * playerProgressNorm.coerceAtLeast(0.18f)
                val wp = roadPointAt(beadNorm)
                val sp = project(Vec3(wp.x, wp.y, wp.z + 0.03f))
                drawQueue.add(
                    DepthDrawItem(depth = sp.depth - 0.02f) {
                        val r = (0.045f * sp.scale).coerceIn(3.dp.toPx(), 9.dp.toPx())
                        drawCircle(color = WarmGold, radius = r * 1.45f, center = Offset(sp.sx, sp.sy), alpha = 0.4f)
                        drawCircle(color = PureWhite, radius = r, center = Offset(sp.sx, sp.sy))
                    }
                )
            }

            // 3. Scenic 3D Trees and Mountain Peaks
            scenicProps.forEach { prop ->
                val base = project(prop.pos)
                drawQueue.add(
                    DepthDrawItem(depth = base.depth) {
                        if (prop.kind == 0) {
                            // 3D Low-poly tree with shadow + trunk + 2 layered cones
                            val shadowP = project(Vec3(prop.pos.x + 0.08f, prop.pos.y - 0.04f, 0f))
                            val rx = prop.size * 0.45f * base.scale
                            val ry = rx * 0.5f
                            drawOval(
                                color = InkBlack.copy(alpha = 0.08f),
                                topLeft = Offset(shadowP.sx - rx, shadowP.sy - ry),
                                size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                            )
                            val trunkTop = project(Vec3(prop.pos.x, prop.pos.y, prop.size * 0.45f))
                            drawLine(
                                color = InkBlack,
                                start = Offset(base.sx, base.sy),
                                end = Offset(trunkTop.sx, trunkTop.sy),
                                strokeWidth = (0.04f * base.scale).coerceIn(2f, 6f),
                                cap = StrokeCap.Round,
                            )
                            val canopyMid = project(Vec3(prop.pos.x, prop.pos.y, prop.size * 0.95f))
                            val canopyApex = project(Vec3(prop.pos.x, prop.pos.y, prop.size * 1.55f))
                            val wBot = prop.size * 0.55f * base.scale
                            val conePath = Path().apply {
                                moveTo(canopyApex.sx, canopyApex.sy)
                                lineTo(trunkTop.sx + wBot, trunkTop.sy)
                                lineTo(trunkTop.sx - wBot, trunkTop.sy)
                                close()
                            }
                            drawPath(conePath, color = prop.color)
                            drawPath(
                                conePath,
                                color = InkBlack,
                                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
                            )
                            // Highlight facet
                            val shadeFacet = Path().apply {
                                moveTo(canopyApex.sx, canopyApex.sy)
                                lineTo(trunkTop.sx + wBot, trunkTop.sy)
                                lineTo(canopyMid.sx, trunkTop.sy)
                                close()
                            }
                            drawPath(shadeFacet, color = InkBlack.copy(alpha = 0.08f))
                        } else {
                            // 3D Faceted Mountain Peak
                            val peak = project(Vec3(prop.pos.x, prop.pos.y, prop.size * 1.25f))
                            val halfW = prop.size * 0.85f * base.scale
                            val leftB = project(Vec3(prop.pos.x - prop.size * 0.85f, prop.pos.y, 0f))
                            val rightB = project(Vec3(prop.pos.x + prop.size * 0.85f, prop.pos.y, 0f))
                            val frontB = project(Vec3(prop.pos.x, prop.pos.y - prop.size * 0.45f, 0f))

                            val leftFace = Path().apply {
                                moveTo(peak.sx, peak.sy)
                                lineTo(leftB.sx, leftB.sy)
                                lineTo(frontB.sx, frontB.sy)
                                close()
                            }
                            val rightFace = Path().apply {
                                moveTo(peak.sx, peak.sy)
                                lineTo(frontB.sx, frontB.sy)
                                lineTo(rightB.sx, rightB.sy)
                                close()
                            }
                            drawPath(leftFace, color = prop.color)
                            drawPath(rightFace, color = prop.color.copy(alpha = 0.72f))
                            drawPath(rightFace, color = InkBlack.copy(alpha = 0.09f))
                            val outline = Path().apply {
                                moveTo(leftB.sx, leftB.sy)
                                lineTo(peak.sx, peak.sy)
                                lineTo(rightB.sx, rightB.sy)
                                lineTo(frontB.sx, frontB.sy)
                                close()
                            }
                            drawPath(
                                outline,
                                color = InkBlack.copy(alpha = 0.65f),
                                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round),
                            )
                            // Snow cap
                            val capL = Offset(
                                peak.sx + (leftB.sx - peak.sx) * 0.34f,
                                peak.sy + (leftB.sy - peak.sy) * 0.34f,
                            )
                            val capF = Offset(
                                peak.sx + (frontB.sx - peak.sx) * 0.30f,
                                peak.sy + (frontB.sy - peak.sy) * 0.30f,
                            )
                            val capR = Offset(
                                peak.sx + (rightB.sx - peak.sx) * 0.34f,
                                peak.sy + (rightB.sy - peak.sy) * 0.34f,
                            )
                            val capPath = Path().apply {
                                moveTo(peak.sx, peak.sy)
                                lineTo(capL.sxOrX(), capL.y)
                                lineTo(capF.x, capF.y)
                                lineTo(capR.x, capR.y)
                                close()
                            }
                            drawPath(capPath, color = PureWhite)
                            val unusedCheck = halfW // keeps compiler clean without unused warning
                            if (unusedCheck < 0f) Unit
                        }
                    }
                )
            }

            // 4. 3D Extruded Checkpoint Island Pedestals
            checkpointWorlds.forEach { (node, pos) ->
                val radiusW = if (node.isSelected || node.isCurrent) 0.31f else 0.26f
                val pillarH = if (node.isSelected) 0.24f else 0.17f
                val groundShadow = project(Vec3(pos.x + 0.04f, pos.y - 0.03f, 0f))
                val bottomCenter = project(Vec3(pos.x, pos.y, (pos.z - 0.14f).coerceAtLeast(0.02f)))
                val topCenter = project(Vec3(pos.x, pos.y, pos.z + pillarH))
                val rightEdge = project(Vec3(pos.x + radiusW, pos.y, pos.z + pillarH))

                val rx = kotlin.math.abs(rightEdge.sx - topCenter.sx).coerceAtLeast(16.dp.toPx())
                val ry = (rx * cos(pitchRad) * 0.85f).coerceIn(rx * 0.36f, rx * 0.78f)

                val topColor = when {
                    node.isSelected -> WarmGold
                    node.isCompleted -> CleanEmerald
                    node.isCurrent -> PastelPeach
                    node.isFinal -> PastelLemon
                    else -> PureWhite
                }
                val sideColor = when {
                    node.isCompleted -> CleanEmerald.copy(alpha = 0.72f)
                    node.isSelected -> InkBlack
                    node.isCurrent -> InkBlack
                    else -> SoftBorder
                }

                drawQueue.add(
                    DepthDrawItem(depth = topCenter.depth - 0.04f) {
                        // Ground shadow oval
                        drawOval(
                            color = InkBlack.copy(alpha = 0.15f),
                            topLeft = Offset(groundShadow.sx - rx * 1.15f, groundShadow.sy - ry * 1.15f),
                            size = androidx.compose.ui.geometry.Size(rx * 2.3f, ry * 2.3f),
                        )

                        // Active pulsing 3D halo ring
                        if (node.isCurrent || node.isSelected) {
                            val haloScale = 1.25f + 0.25f * pulsePhase
                            drawOval(
                                color = if (node.isSelected) WarmGold else InkBlack.copy(alpha = 0.38f),
                                topLeft = Offset(topCenter.sx - rx * haloScale, topCenter.sy - ry * haloScale),
                                size = androidx.compose.ui.geometry.Size(rx * 2f * haloScale, ry * 2f * haloScale),
                                style = Stroke(width = 2.2.dp.toPx()),
                            )
                        }

                        // Extruded 3D Cylinder Skirt (left edge -> bottom arc -> right edge -> top)
                        val bodyPath = Path().apply {
                            moveTo(topCenter.sx - rx, topCenter.sy)
                            lineTo(bottomCenter.sx - rx, bottomCenter.sy)
                            arcTo(
                                rect = Rect(
                                    bottomCenter.sx - rx,
                                    bottomCenter.sy - ry,
                                    bottomCenter.sx + rx,
                                    bottomCenter.sy + ry,
                                ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = -180f,
                                forceMoveTo = false,
                            )
                            lineTo(topCenter.sx + rx, topCenter.sy)
                            close()
                        }
                        drawPath(bodyPath, color = sideColor)
                        drawPath(
                            bodyPath,
                            color = InkBlack,
                            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round),
                        )

                        // Cylinder top cap
                        drawOval(
                            color = topColor,
                            topLeft = Offset(topCenter.sx - rx, topCenter.sy - ry),
                            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                        )
                        drawOval(
                            color = InkBlack,
                            topLeft = Offset(topCenter.sx - rx, topCenter.sy - ry),
                            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.8.dp.toPx()),
                        )

                        // Inner glow ring on top cap
                        drawOval(
                            color = PureWhite.copy(alpha = 0.65f),
                            topLeft = Offset(topCenter.sx - rx * 0.68f, topCenter.sy - ry * 0.68f),
                            size = androidx.compose.ui.geometry.Size(rx * 1.36f, ry * 1.36f),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )

                        // Vertical stem holding the floating vector marker
                        val pinHead = project(Vec3(pos.x, pos.y, pos.z + 0.34f + if (node.isCurrent) 0.05f * pulsePhase else 0f))
                        drawLine(
                            color = InkBlack,
                            start = Offset(topCenter.sx, topCenter.sy),
                            end = Offset(pinHead.sx, pinHead.sy),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                )
            }

            // 5. Animated 3D Player Avatar Beacon at exact currentDay along road
            val playerWorld = roadPointAt(playerProgressNorm)
            val bobOffset = 0.06f * sin(pulsePhase * PI.toFloat())
            val playerShadow = project(Vec3(playerWorld.x, playerWorld.y, playerWorld.z + 0.02f))
            val playerOrb = project(Vec3(playerWorld.x, playerWorld.y, playerWorld.z + 0.24f + bobOffset))
            drawQueue.add(
                DepthDrawItem(depth = playerOrb.depth - 0.1f) {
                    val pr = (0.09f * playerOrb.scale).coerceIn(7.dp.toPx(), 15.dp.toPx())
                    drawOval(
                        color = InkBlack.copy(alpha = 0.25f),
                        topLeft = Offset(playerShadow.sx - pr * 0.9f, playerShadow.sy - pr * 0.45f),
                        size = androidx.compose.ui.geometry.Size(pr * 1.8f, pr * 0.9f),
                    )
                    drawLine(
                        color = FlameRed,
                        start = Offset(playerShadow.sx, playerShadow.sy),
                        end = Offset(playerOrb.sx, playerOrb.sy),
                        strokeWidth = 2.dp.toPx(),
                    )
                    drawCircle(
                        color = FlameRed.copy(alpha = 0.28f),
                        radius = pr * (1.45f + 0.25f * pulsePhase),
                        center = Offset(playerOrb.sx, playerOrb.sy),
                    )
                    drawCircle(
                        color = FlameRed,
                        radius = pr,
                        center = Offset(playerOrb.sx, playerOrb.sy),
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = pr,
                        center = Offset(playerOrb.sx, playerOrb.sy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = pr * 0.32f,
                        center = Offset(playerOrb.sx - pr * 0.25f, playerOrb.sy - pr * 0.25f),
                    )
                }
            )

            // Execute Painter's Algorithm (back to front)
            drawQueue.sortByDescending { it.depth }
            drawQueue.forEach { item ->
                item.draw(this)
            }
        }

        // Interactive Floating Vector Checkpoint Pins overlaid at exact 3D projected coordinates!
        val sortedOverlayNodes = remember(projectedCheckpoints) {
            projectedCheckpoints.sortedByDescending { it.second.depth }
        }
        sortedOverlayNodes.forEach { (node, proj) ->
            // Skip pins behind camera or far out of bounds
            if (proj.sx in -60f..(widthPx + 60f) && proj.sy in -60f..(heightPx + 60f)) {
                val depthScale = (proj.scale / 140f).coerceIn(0.76f, 1.18f)
                val badgePx = with(density) { 42.dp.toPx() }
                val isSelected = node.phase.phaseNumber == selectedPhaseNumber

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (proj.sx - badgePx / 2f).roundToInt(),
                                y = (proj.sy - badgePx / 2f).roundToInt(),
                            )
                        }
                        .graphicsLayer {
                            scaleX = depthScale
                            scaleY = depthScale
                        }
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> WarmGold
                                node.isCompleted -> CleanEmerald
                                node.isCurrent -> InkBlack
                                else -> PureWhite
                            }
                        )
                        .border(
                            width = if (isSelected) 2.5.dp else 1.8.dp,
                            color = InkBlack,
                            shape = CircleShape,
                        )
                        .clickable { onSelectNode(node.phase) }
                        .testTag("roadmap_phase_${node.phase.phaseNumber}"),
                    contentAlignment = Alignment.Center,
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
                        contentDescription = "Checkpoint ${node.phase.phaseNumber}",
                        tint = when {
                            isSelected -> InkBlack
                            node.isCompleted || node.isCurrent -> PureWhite
                            else -> InkBlack
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Compact floating label under each 3D pin
                Surface(
                    color = if (isSelected) InkBlack else PureWhite.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isSelected) InkBlack else SoftBorder),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (proj.sx - with(density) { 26.dp.toPx() }).roundToInt(),
                                y = (proj.sy + badgePx * 0.44f).roundToInt(),
                            )
                        }
                        .graphicsLayer {
                            scaleX = depthScale.coerceAtMost(1.05f)
                            scaleY = depthScale.coerceAtMost(1.05f)
                        },
                ) {
                    Text(
                        text = "#${node.index + 1} D${(node.phase.phaseNumber - 1L) * 10L + 1L}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) PureWhite else InkBlack,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

private fun Offset.sxOrX(): Float = x
