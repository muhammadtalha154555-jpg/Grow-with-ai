package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF070612)
val MidnightSurface = Color(0xFF0D0B1E)
val CardSurface = Color(0xFF14112B)
val CardSurfaceElevated = Color(0xFF1C183A)
val BorderGlass = Color(0x33A78BFA)
val BorderElectric = Color(0x4438BDF8)

val NeonPurple = Color(0xFF8B5CF6)
val VividViolet = Color(0xFFA855F7)
val DeepPurple = Color(0xFF5B21B6)
val ElectricBlue = Color(0xFF38BDF8)
val CobaltBlue = Color(0xFF2563EB)
val HyperCyan = Color(0xFF22D3EE)

val EmeraldOk = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val RoseAlert = Color(0xFFF43F5E)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFB8B4D9)
val TextMuted = Color(0xFF817CA8)

val ViralBrandGradient = Brush.linearGradient(
    colors = listOf(VividViolet, NeonPurple, ElectricBlue)
)

val ViralAccentGradient = Brush.horizontalGradient(
    colors = listOf(NeonPurple, ElectricBlue)
)

val ViralCardGlowGradient = Brush.linearGradient(
    colors = listOf(
        CardSurfaceElevated.copy(alpha = 0.92f),
        CardSurface.copy(alpha = 0.88f)
    )
)

val ViralBorderGradient = Brush.linearGradient(
    colors = listOf(
        VividViolet.copy(alpha = 0.55f),
        ElectricBlue.copy(alpha = 0.45f)
    )
)
