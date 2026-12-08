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

// Pure bilalgursen/liquid-glass neutral Apple palette.
val GlassDarkStage = Color(0xFF121315)
val GlassDarkSurface = Color(0xFF17181C)
val GlassLightStage = Color(0xFFECECEE)
val GlassLightSurface = Color(0xFFDEDFE2)
val GlassAccent = Color(0xFF3291FF)
val GlassAccentSolidLight = Color(0xFF0088FF)
val GlassAccentSolidDark = Color(0xFF0091FF)
val GlassSky = Color(0xFF7CB0FF)
val GlassTextDark = Color(0xFFF5F5F7)
val GlassTextLight = Color(0xFF1D1D1F)
val GlassSuccessDark = Color(0xFF4FD6A0)
val GlassSuccessLight = Color(0xFF007044)
val GlassDestructiveDark = Color(0xFFFF4245)
val GlassDestructiveLight = Color(0xFFFF383C)

private val DarkColors = darkColorScheme(
    primary = GlassAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF162C46),
    onPrimaryContainer = GlassSky,
    secondary = GlassSky,
    onSecondary = GlassDarkStage,
    secondaryContainer = Color(0xFF1D2430),
    onSecondaryContainer = GlassSky,
    tertiary = GlassSuccessDark,
    onTertiary = GlassDarkStage,
    background = GlassDarkStage,
    onBackground = GlassTextDark,
    surface = GlassDarkSurface,
    onSurface = GlassTextDark,
    surfaceVariant = Color(0xFF34353B),
    onSurfaceVariant = Color(0xFF8D8D95),
    outline = Color(0xFF3E4047),
    outlineVariant = Color(0xFF282A30),
    error = GlassDestructiveDark,
    onError = Color.White,
    errorContainer = Color(0xFF3A1516),
    onErrorContainer = Color(0xFFFFD9D9),
)

private val LightColors = lightColorScheme(
    primary = GlassAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF02458F),
    secondary = Color(0xFF02458F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E4E9),
    onSecondaryContainer = Color(0xFF1D1D1F),
    tertiary = GlassSuccessLight,
    onTertiary = Color.White,
    background = GlassLightStage,
    onBackground = GlassTextLight,
    surface = Color(0xFFFFFFFF),
    onSurface = GlassTextLight,
    surfaceVariant = Color(0xFFC6C5C9),
    onSurfaceVariant = Color(0xFF6E6E75),
    outline = Color(0xFFB4B6BC),
    outlineVariant = Color(0xFFDCDDE2),
    error = GlassDestructiveLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410E0B),
)

val PowerShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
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
