package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.OrbitalAmbientBackground
import com.example.ui.theme.IconDarkSurface
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.SkyNodeBlue
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OpeningSplashScreen(
    onFinished: () -> Unit,
) {
    val iconScale = remember { Animatable(0.38f) }
    val iconAlpha = remember { Animatable(0f) }
    val iconRotation = remember { Animatable(-8f) }
    val haloReveal = remember { Animatable(0.25f) }
    var showTitle by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "opening_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "opening_orbit_angle",
    )
    val ripplePulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "opening_ripple_pulse",
    )

    LaunchedEffect(Unit) {
        launch {
            iconAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            iconRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            haloReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            )
        }
        delay(320L)
        showTitle = true
        delay(1580L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished,
            )
            .testTag("opening_icon_splash"),
        contentAlignment = Alignment.Center,
    ) {
        OrbitalAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val reveal = haloReveal.value

                    // Expanding subtle outer halo
                    drawCircle(
                        color = PastelPeach.copy(alpha = 0.28f * reveal),
                        radius = maxR * 0.72f * ripplePulse * reveal,
                        center = center,
                    )

                    // Crisp editorial outer orbit circle
                    drawCircle(
                        color = SoftBorder.copy(alpha = reveal),
                        radius = maxR * 0.80f * reveal,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )

                    // Rotating WarmGold & soft intersecting ellipses
                    rotate(orbitAngle * 0.65f, pivot = center) {
                        drawOval(
                            color = WarmGold.copy(alpha = 0.80f * reveal),
                            topLeft = Offset(
                                center.x - maxR * 0.90f * reveal,
                                center.y - maxR * 0.56f * reveal,
                            ),
                            size = Size(
                                maxR * 1.80f * reveal,
                                maxR * 1.12f * reveal,
                            ),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    rotate(-orbitAngle * 0.45f, pivot = center) {
                        drawOval(
                            color = InkBlack.copy(alpha = 0.16f * reveal),
                            topLeft = Offset(
                                center.x - maxR * 0.58f * reveal,
                                center.y - maxR * 0.90f * reveal,
                            ),
                            size = Size(
                                maxR * 1.16f * reveal,
                                maxR * 1.80f * reveal,
                            ),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Sky blue orbital nodes
                    val ringR = maxR * 0.80f * reveal
                    drawCircle(
                        color = SkyNodeBlue.copy(alpha = reveal),
                        radius = 5.dp.toPx(),
                        center = Offset(center.x - ringR, center.y),
                    )
                    drawCircle(
                        color = SkyNodeBlue.copy(alpha = reveal),
                        radius = 5.dp.toPx(),
                        center = Offset(center.x + ringR, center.y),
                    )

                    // 4-point sparkles
                    drawSplashStar(
                        center = Offset(center.x + maxR * 0.68f, center.y - maxR * 0.66f),
                        radius = 7.dp.toPx() * reveal,
                        color = InkBlack.copy(alpha = reveal),
                    )
                    drawSplashStar(
                        center = Offset(center.x - maxR * 0.70f, center.y + maxR * 0.64f),
                        radius = 5.dp.toPx() * reveal,
                        color = InkBlack.copy(alpha = reveal),
                    )
                }

                // Animated Better Life app icon badge matching the adaptive icon
                Surface(
                    color = IconDarkSurface,
                    shape = RoundedCornerShape(34.dp),
                    border = BorderStroke(2.dp, InkBlack.copy(alpha = 0.14f)),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                            rotationZ = iconRotation.value
                            alpha = iconAlpha.value
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_better_life_logo),
                            contentDescription = stringResource(id = R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(animationSpec = tween(480)) +
                    slideInVertically(
                        animationSpec = tween(480, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 3 },
                    ),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = R.string.tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSplashStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    if (radius <= 0.5f) return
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
