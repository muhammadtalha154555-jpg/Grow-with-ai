package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOverlay = androidx.compose.ui.graphics.Color(0x22FFFFFF)

private val ViralDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepPurple,
    onPrimaryContainer = TextPrimary,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = CardSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = HyperCyan,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlass,
    outlineVariant = ColorOverlay,
    error = RoseAlert,
    onError = TextPrimary
)

val ViralShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ViralGrowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ViralDarkColorScheme,
        typography = ViralTypography,
        shapes = ViralShapes,
        content = content
    )
}
