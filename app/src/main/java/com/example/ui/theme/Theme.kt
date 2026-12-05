package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TohidDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepMidnight,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonViolet,
    onSecondary = DeepMidnight,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = NeonViolet,
    tertiary = SoftRose,
    onTertiary = DeepMidnight,
    tertiaryContainer = RoseContainer,
    onTertiaryContainer = SoftRose,
    background = DeepMidnight,
    onBackground = TextPrimary,
    surface = CyberNavy,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepMidnight,
    surfaceContainerLow = CyberNavy,
    surfaceContainer = CyberSurface,
    surfaceContainerHigh = CyberSurfaceElevated,
    surfaceContainerHighest = CyberSurfaceHigh,
    outline = CyberOutline,
    outlineVariant = CyberOutline.copy(alpha = 0.5f),
    error = CoralAlert,
    onError = DeepMidnight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TohidAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TohidDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
