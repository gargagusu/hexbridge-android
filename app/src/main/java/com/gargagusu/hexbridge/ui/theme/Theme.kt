package com.gargagusu.hexbridge.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HextechDarkColorScheme = darkColorScheme(
    primary = HextechTeal,
    onPrimary = InkOnAccent,
    primaryContainer = HextechTealContainer,
    onPrimaryContainer = HextechTeal,
    secondary = HextechGold,
    onSecondary = InkOnAccent,
    secondaryContainer = HextechGoldContainer,
    onSecondaryContainer = HextechGold,
    tertiary = HextechBlueAccent,
    onTertiary = InkOnAccent,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = CardSurface,
    onSurface = InkPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepNavyBg,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceElevated,
    outline = HairlineBorder,
    outlineVariant = HairlineBorderBright,
    error = StatWinLow,
    onError = InkOnAccent,
)

private val HextechShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LoLTierTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HextechDarkColorScheme,
        typography = Typography,
        shapes = HextechShapes,
        content = content,
    )
}
