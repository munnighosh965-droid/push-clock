package com.powerclock.alarm.ui.theme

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
import com.powerclock.alarm.ui.glass.GlassThemeTokens
import com.powerclock.alarm.ui.glass.LocalGlassTokens

// Scrolltide Ink & Warm Stone paired with bilalgursen/liquid-glass optical cobalt.
val GlassDarkStage = Color(0xFF05070C)
val GlassDarkSurface = Color(0xFF0D111A)
val GlassLightStage = Color(0xFFEFE9DF)
val GlassLightSurface = Color(0xFFE4DDD1)
val GlassAccent = Color(0xFF3B93FF)
val GlassAccentLight = Color(0xFF0A66D6)
val GlassAccentSolidLight = Color(0xFF005ED1)
val GlassAccentSolidDark = Color(0xFF0A7AFF)
val GlassSky = Color(0xFF8CC2FF)
val GlassTextDark = Color(0xFFF5F2EB)
val GlassTextLight = Color(0xFF15171C)
val GlassSuccessDark = Color(0xFF4FD6A0)
val GlassSuccessLight = Color(0xFF006E42)
val GlassDestructiveDark = Color(0xFFFF4548)
val GlassDestructiveLight = Color(0xFFD92D32)

private val DarkColors = darkColorScheme(
    primary = GlassAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF12233B),
    onPrimaryContainer = GlassSky,
    secondary = GlassSky,
    onSecondary = GlassDarkStage,
    secondaryContainer = Color(0xFF161D2B),
    onSecondaryContainer = GlassSky,
    tertiary = GlassSuccessDark,
    onTertiary = GlassDarkStage,
    background = GlassDarkStage,
    onBackground = GlassTextDark,
    surface = GlassDarkSurface,
    onSurface = GlassTextDark,
    surfaceVariant = Color(0xFF232B3D),
    onSurfaceVariant = Color(0xFF9CA5B8),
    outline = Color(0xFF364159),
    outlineVariant = Color(0xFF1D2434),
    error = GlassDestructiveDark,
    onError = Color.White,
    errorContainer = Color(0xFF3B1214),
    onErrorContainer = Color(0xFFFFDAD9),
)

private val LightColors = lightColorScheme(
    primary = GlassAccentLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E8FF),
    onPrimaryContainer = Color(0xFF023B88),
    secondary = Color(0xFF023B88),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4DDD1),
    onSecondaryContainer = GlassTextLight,
    tertiary = GlassSuccessLight,
    onTertiary = Color.White,
    background = GlassLightStage,
    onBackground = GlassTextLight,
    surface = Color(0xFFFBF8F2),
    onSurface = GlassTextLight,
    surfaceVariant = Color(0xFFD8D0C2),
    onSurfaceVariant = Color(0xFF5A5650),
    outline = Color(0xFFB4AC9E),
    outlineVariant = Color(0xFFDCD4C7),
    error = GlassDestructiveLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410E0B),
)

val PowerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun PowerClockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) GlassThemeTokens.Dark else GlassThemeTokens.Light
    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = PowerTypography,
            shapes = PowerShapes,
            content = content,
        )
    }
}
