package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MinimalPastelColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = PastelPeach,
    onPrimaryContainer = InkBlack,
    secondary = InkCharcoal,
    onSecondary = PureWhite,
    secondaryContainer = PastelSky,
    onSecondaryContainer = InkBlack,
    tertiary = InkCharcoal,
    onTertiary = PureWhite,
    tertiaryContainer = PastelLemon,
    onTertiaryContainer = InkBlack,
    background = PureWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftStone,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftStone,
    surfaceContainer = SoftStone,
    surfaceContainerHigh = PastelMist,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
    error = SoftCrimson,
    onError = PureWhite,
)

val MyPurposeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun MyPurposeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MinimalPastelColorScheme,
        typography = MyPurposeTypography,
        shapes = MyPurposeShapes,
        content = content,
    )
}
