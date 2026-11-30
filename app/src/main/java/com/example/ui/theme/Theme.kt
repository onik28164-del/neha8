package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.remote.firestore.AppThemeMode

private val NehastyleDarkColorScheme = darkColorScheme(
    primary = DarkNehastylePalette.electricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF15264F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DarkNehastylePalette.electricCyan,
    onSecondary = Color(0xFF04131E),
    secondaryContainer = Color(0xFF112A3E),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = DarkNehastylePalette.electricPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF23184A),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = DarkNehastylePalette.obsidian,
    onBackground = DarkNehastylePalette.textPrimary,
    surface = DarkNehastylePalette.deepNavy,
    onSurface = DarkNehastylePalette.textPrimary,
    surfaceVariant = DarkNehastylePalette.surface,
    onSurfaceVariant = DarkNehastylePalette.textSecondary,
    outline = DarkNehastylePalette.cardBorder,
    error = DarkNehastylePalette.crimsonAlert,
    onError = Color.White
)

private val NehastyleLightColorScheme = lightColorScheme(
    primary = LightNehastylePalette.electricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightNehastylePalette.electricCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = LightNehastylePalette.electricPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightNehastylePalette.obsidian,
    onBackground = LightNehastylePalette.textPrimary,
    surface = LightNehastylePalette.deepNavy,
    onSurface = LightNehastylePalette.textPrimary,
    surfaceVariant = LightNehastylePalette.surface,
    onSurfaceVariant = LightNehastylePalette.textSecondary,
    outline = LightNehastylePalette.cardBorder,
    error = LightNehastylePalette.crimsonAlert,
    onError = Color.White
)

val NehastyleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NehastyleTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkNehastylePalette else LightNehastylePalette
    val colorScheme = if (useDark) NehastyleDarkColorScheme else NehastyleLightColorScheme

    CompositionLocalProvider(
        LocalNehastylePalette provides palette,
        LocalIsDarkTheme provides useDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NehastyleTypography,
            shapes = NehastyleShapes,
            content = content
        )
    }
}
