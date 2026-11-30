package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Deep Charcoal / Graphite surfaces
val CosmicObsidian = Color(0xFF0A0C10)
val CosmicDeepNavy = Color(0xFF0F131C)
val CosmicSurface = Color(0xF2131722)
val CosmicCard = Color(0xEB131722)
val CosmicCardElevated = Color(0xF51A202E)
val CosmicCardBorder = Color(0xFF272E40)
val GlassHighlightBorder = Color(0x45F43F5E)

val WallpaperScreenScrim = Brush.verticalGradient(
    colors = listOf(
        CosmicObsidian.copy(alpha = 0.88f),
        CosmicObsidian.copy(alpha = 0.78f),
        CosmicObsidian.copy(alpha = 0.94f)
    )
)

// Warm Rose / Coral & Mint / Emerald Accents
val RosePrimary = Color(0xFFF43F5E)
val CoralAccent = Color(0xFFFB7185)
val RoseSoftContainer = Color(0x33F43F5E)

val MintAccent = Color(0xFF10B981)
val MintSoft = Color(0xFF34D399)

// Semantic aliases aligned with Rose / Coral & Mint palette
val NeonCyan = MintAccent
val NeonCyanSoft = MintSoft
val ElectricViolet = CoralAccent
val NeonMagenta = CoralAccent
val CrownGold = RosePrimary
val CrownGoldSoft = RoseSoftContainer

val EmeraldGlow = MintAccent
val AmberGlow = Color(0xFFF59E0B)
val CrimsonAlert = Color(0xFFDC2626)

val TextPrimary = Color(0xFFF9FAFB)
val TextSecondary = Color(0xFF9CA3AF)
val TextMuted = Color(0xFF6B7280)
