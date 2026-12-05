package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlackWhiteBurgundyColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = BurgundyMain,
    onPrimaryContainer = PureWhite,
    secondary = BurgundyMain,
    onSecondary = PureWhite,
    secondaryContainer = BurgundySoftWash,
    onSecondaryContainer = BurgundyDeep,
    tertiary = InkCharcoal,
    onTertiary = PureWhite,
    tertiaryContainer = SoftStone,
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
    surfaceContainerHigh = SoftTrack,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
    error = BurgundyMain,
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
        colorScheme = BlackWhiteBurgundyColorScheme,
        typography = MyPurposeTypography,
        shapes = MyPurposeShapes,
        content = content,
    )
}
