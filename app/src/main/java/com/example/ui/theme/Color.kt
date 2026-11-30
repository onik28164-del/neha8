package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class NehastylePalette(
    val isDark: Boolean,
    val obsidian: Color,
    val deepNavy: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val glassHighlightBorder: Color,
    val electricBlue: Color,
    val electricCyan: Color,
    val electricPurple: Color,
    val softPrimaryContainer: Color,
    val mintAccent: Color,
    val mintSoft: Color,
    val emeraldGlow: Color,
    val amberGlow: Color,
    val crimsonAlert: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

object StaticThemeTokens {
    val ElectricBlue = Color(0xFF3B82F6)
    val ElectricCyan = Color(0xFF06B6D4)
    val ElectricPurple = Color(0xFF8B5CF6)
    val MintEmerald = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Crimson = Color(0xFFEF4444)
}

val DarkNehastylePalette = NehastylePalette(
    isDark = true,
    obsidian = Color(0xFF060B18),
    deepNavy = Color(0xFF0B142B),
    surface = Color(0xEB0F1933),
    card = Color(0xD9111D3B),
    cardElevated = Color(0xF018274D),
    cardBorder = Color(0xFF243866),
    glassHighlightBorder = Color(0x663B82F6),
    electricBlue = Color(0xFF3B82F6),
    electricCyan = Color(0xFF06B6D4),
    electricPurple = Color(0xFF8B5CF6),
    softPrimaryContainer = Color(0x333B82F6),
    mintAccent = Color(0xFF06B6D4),
    mintSoft = Color(0xFF22D3EE),
    emeraldGlow = Color(0xFF10B981),
    amberGlow = Color(0xFFF59E0B),
    crimsonAlert = Color(0xFFEF4444),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B)
)

val LightNehastylePalette = NehastylePalette(
    isDark = false,
    obsidian = Color(0xFFF1F5FD),
    deepNavy = Color(0xFFFFFFFF),
    surface = Color(0xF5FFFFFF),
    card = Color(0xEBFFFFFF),
    cardElevated = Color(0xFFF8FAFF),
    cardBorder = Color(0xFFCBD8F1),
    glassHighlightBorder = Color(0x552563EB),
    electricBlue = Color(0xFF2563EB),
    electricCyan = Color(0xFF0891B2),
    electricPurple = Color(0xFF7C3AED),
    softPrimaryContainer = Color(0x222563EB),
    mintAccent = Color(0xFF0891B2),
    mintSoft = Color(0xFF0E7490),
    emeraldGlow = Color(0xFF059669),
    amberGlow = Color(0xFFD97706),
    crimsonAlert = Color(0xFFDC2626),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B)
)

val LocalNehastylePalette = staticCompositionLocalOf { DarkNehastylePalette }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

// Reactive Dark Navy + Electric Blue + Purple + Cyan palette (supports Dark & Light mode)
val CosmicObsidian: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.obsidian

val CosmicDeepNavy: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.deepNavy

val CosmicSurface: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.surface

val CosmicCard: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.card

val CosmicCardElevated: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.cardElevated

val CosmicCardBorder: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.cardBorder

val GlassHighlightBorder: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.glassHighlightBorder

val ElectricBlue: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricBlue

val ElectricCyan: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricCyan

val ElectricPurple: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricPurple

val WallpaperScreenScrim: Brush
    @Composable @ReadOnlyComposable get() {
        val p = LocalNehastylePalette.current
        return if (p.isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    p.obsidian.copy(alpha = 0.84f),
                    p.deepNavy.copy(alpha = 0.72f),
                    p.obsidian.copy(alpha = 0.92f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    p.obsidian.copy(alpha = 0.94f),
                    p.obsidian.copy(alpha = 0.88f),
                    p.obsidian.copy(alpha = 0.96f)
                )
            )
        }
    }

val GlassCardGradient: Brush
    @Composable @ReadOnlyComposable get() {
        val p = LocalNehastylePalette.current
        return Brush.linearGradient(
            colors = listOf(
                p.cardElevated.copy(alpha = if (p.isDark) 0.92f else 0.98f),
                p.card.copy(alpha = if (p.isDark) 0.82f else 0.94f)
            )
        )
    }

// Semantic accents mapped to Electric Blue, Purple, Cyan & Emerald
val RosePrimary: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricBlue

val CoralAccent: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricPurple

val RoseSoftContainer: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.softPrimaryContainer

val MintAccent: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.mintAccent

val MintSoft: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.mintSoft

val NeonCyan: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricCyan

val NeonCyanSoft: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.mintSoft

val ElectricViolet: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricPurple

val NeonMagenta: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricPurple

val CrownGold: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.electricCyan

val CrownGoldSoft: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.softPrimaryContainer

val EmeraldGlow: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.emeraldGlow

val AmberGlow: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.amberGlow

val CrimsonAlert: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.crimsonAlert

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.textPrimary

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.textSecondary

val TextMuted: Color
    @Composable @ReadOnlyComposable get() = LocalNehastylePalette.current.textMuted
