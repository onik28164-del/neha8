package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NehastyleDarkColorScheme = darkColorScheme(
    primary = RosePrimary,
    onPrimary = TextPrimary,
    primaryContainer = CosmicCard,
    onPrimaryContainer = CoralAccent,
    secondary = MintAccent,
    onSecondary = CosmicObsidian,
    secondaryContainer = ColorTokens.RoseContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = CoralAccent,
    onTertiary = CosmicObsidian,
    background = CosmicObsidian,
    onBackground = TextPrimary,
    surface = CosmicDeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = CosmicSurface,
    onSurfaceVariant = TextSecondary,
    outline = CosmicCardBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

private object ColorTokens {
    val RoseContainer = Color(0xFF26131A)
}

val NehastyleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NehastyleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NehastyleDarkColorScheme,
        typography = NehastyleTypography,
        shapes = NehastyleShapes,
        content = content
    )
}
