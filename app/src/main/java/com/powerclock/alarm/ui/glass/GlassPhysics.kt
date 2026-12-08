package com.powerclock.alarm.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Damped harmonic spring state, ported directly from bilalgursen/liquid-glass
 * (`src/components/liquid-glass/engine.ts` and `controls/glass/physics.ts`).
 */
class GlassSpring(var x: Float = 0f, var v: Float = 0f)

@Immutable
data class SpringParams(val omega: Float, val zeta: Float)

object GlassSprings {
    /** Hero slider & button press spring (`pressSpeed 16, pressBounce 0.4`). */
    val PRESS = SpringParams(omega = 16f, zeta = 0.6f)

    /** Out-of-phase hover/press swell springs so the glass wobbles like a liquid drop. */
    val HOVER_X = SpringParams(omega = 17f, zeta = 0.42f)
    val HOVER_Y = SpringParams(omega = 12f, zeta = 0.34f)

    /** Switch knob travel spring (`omega = 15, zeta = 1 - 0.3`). */
    val KNOB_TRAVEL = SpringParams(omega = 15f, zeta = 0.7f)

    /** Slider value smoothing spring (`motionSmoothing = 30, critical`). */
    val SLIDER_VALUE = SpringParams(omega = 30f, zeta = 1f)

    /** Segmented/navigation lens travel spring (`omega = 15, zeta = 0.72`). */
    val LENS_MOVE = SpringParams(omega = 15f, zeta = 0.72f)

    /** Dialog entrance scale spring (`omega = 16, zeta = 0.6`). */
    val DIALOG_SCALE = SpringParams(omega = 16f, zeta = 0.6f)

    /** Pull-drag snap-back spring. */
    val PULL = SpringParams(omega = 18f, zeta = 0.56f)
}

/**
 * Advances a damped spring toward [target] over [dtSeconds].
 * Returns `true` while still moving, `false` once settled.
 */
fun stepSpring(
    s: GlassSpring,
    target: Float,
    params: SpringParams,
    dtSeconds: Float,
): Boolean = stepSpring(s, target, params.omega, params.zeta, dtSeconds)

fun stepSpring(
    s: GlassSpring,
    target: Float,
    omega: Float,
    zeta: Float,
    dtSeconds: Float,
): Boolean {
    val dt = dtSeconds.coerceIn(0.0001f, 0.05f)
    val d = s.x - target
    if (zeta > 0.9995f) {
        val b = s.v + omega * d
        val e = exp(-omega * dt)
        s.x = target + (d + b * dt) * e
        s.v = (s.v - omega * b * dt) * e
    } else {
        val wd = omega * sqrt(1f - zeta * zeta)
        val b = (s.v + zeta * omega * d) / wd
        val e = exp(-zeta * omega * dt)
        val angle = wd * dt
        val cosA = cos(angle)
        val sinA = sin(angle)
        val x = (d * cosA + b * sinA) * e
        s.x = target + x
        s.v = e * wd * (b * cosA - d * sinA) - zeta * omega * x
    }
    val scale = max(1f, abs(target))
    val settled = abs(s.x - target) < 5e-4f * scale && abs(s.v) < 0.005f * scale
    if (settled) {
        s.x = target
        s.v = 0f
    }
    return !settled
}

fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun saturate(v: Float): Float = v.coerceIn(0f, 1f)

/**
 * Pure color tokens from bilalgursen/liquid-glass
 * (`controls/glass/tokens.ts`, `src/styles.css`, `glass-card.tsx`, `glass-dialog.tsx`).
 */
@Immutable
data class GlassThemeTokens(
    val isDark: Boolean,
    val stage: Color,
    val surface: Color,
    val track: Color,
    val accent: Color,
    val accentSolid: Color,
    val accentDeep: Color,
    val frostCenter: Color,
    val frostEdge: Color,
    val text: Color,
    val textMuted: Color,
    val well: Color,
    val destructive: Color,
    val success: Color,
    val cardTint: Color,
    val cardTintAlpha: Float,
    val cardBorderColor: Color,
    val cardBorderAlpha: Float,
    val cardOutlineColor: Color,
    val cardOutlineAlpha: Float,
    val dialogTint: Color,
    val dialogTintAlpha: Float,
    val dialogBorderColor: Color,
    val dialogBorderAlpha: Float,
) {
    companion object {
        val Light = GlassThemeTokens(
            isDark = false,
            stage = Color(0xFFECECEE),
            surface = Color(0xFFDEDFE2),
            track = Color(0xFFC6C5C9),
            accent = Color(0xFF3291FF),
            accentSolid = Color(0xFF0088FF),
            accentDeep = Color(0xFF02458F),
            frostCenter = Color(0xFFF9FAFC),
            frostEdge = Color(0xFFE2E4E9),
            text = Color(0xFF1D1D1F),
            textMuted = Color(0xFF6E6E75),
            well = Color(0x0E000000),
            destructive = Color(0xFFFF383C),
            success = Color(0xFF007044),
            cardTint = Color(0xFFFFFFFF),
            cardTintAlpha = 0.85f,
            cardBorderColor = Color(0xFF000000),
            cardBorderAlpha = 0.06f,
            cardOutlineColor = Color(0xFF000000),
            cardOutlineAlpha = 0.04f,
            dialogTint = Color(0xFFFFFFFF),
            dialogTintAlpha = 0.60f,
            dialogBorderColor = Color(0xFF000000),
            dialogBorderAlpha = 0.08f,
        )

        val Dark = GlassThemeTokens(
            isDark = true,
            stage = Color(0xFF121315),
            surface = Color(0xFF17181C),
            track = Color(0xFF34353B),
            accent = Color(0xFF3291FF),
            accentSolid = Color(0xFF0091FF),
            accentDeep = Color(0xFF02458F),
            frostCenter = Color(0xFF2A2C31),
            frostEdge = Color(0xFF1C1D21),
            text = Color(0xFFF5F5F7),
            textMuted = Color(0xFF8D8D95),
            well = Color(0x0FFFFFFF),
            destructive = Color(0xFFFF4245),
            success = Color(0xFF4FD6A0),
            cardTint = Color(0xFF282828),
            cardTintAlpha = 0.62f,
            cardBorderColor = Color(0xFFFFFFFF),
            cardBorderAlpha = 0.45f,
            cardOutlineColor = Color(0xFF000000),
            cardOutlineAlpha = 0.17f,
            dialogTint = Color(0xFF000000),
            dialogTintAlpha = 0.60f,
            dialogBorderColor = Color(0xFFFFFFFF),
            dialogBorderAlpha = 0.79f,
        )
    }
}

val LocalGlassTokens = staticCompositionLocalOf { GlassThemeTokens.Dark }

enum class GlassBendMode(val uniformValue: Float) {
    EDGE(0f),
    RADIAL(1f),
    BEZEL(2f),
}

enum class GlassMaterial {
    CLEAR,
    TINTED,
}

@Immutable
data class GlassOptics(
    val bendMode: GlassBendMode = GlassBendMode.RADIAL,
    val tintColor: Color = Color.White,
    val tintAlpha: Float = 0.62f,
    val blurDp: Float = 3f,
    val saturation: Float = 1.5f,
    val refractionPx: Float = 26f,
    val bendDepth: Float = 0.7f,
    val bendCurve: Float = 12f,
    val dispersion: Float = 0f,
    val magnify: Float = 0f,
    val rimIntensity: Float = 0.55f,
    val innerShading: Float = 0.10f,
    val topReflection: Float = 0.30f,
    val borderColor: Color = Color.White,
    val borderAlpha: Float = 0.45f,
    val borderWidthDp: Float = 0.95f,
    val outlineColor: Color = Color.Black,
    val outlineAlpha: Float = 0.17f,
    val outlineWidthDp: Float = 0.35f,
    val shadowAlpha: Float = 0.12f,
    val lightStrength: Float = 1f,
)

object GlassPresets {
    fun card(tokens: GlassThemeTokens): GlassOptics = GlassOptics(
        bendMode = GlassBendMode.RADIAL,
        tintColor = tokens.cardTint,
        tintAlpha = tokens.cardTintAlpha,
        blurDp = 6f,
        saturation = 1.5f,
        refractionPx = 28f,
        bendDepth = 0.7f,
        bendCurve = 12f,
        dispersion = 0.04f,
        magnify = 0f,
        rimIntensity = if (tokens.isDark) 0.42f else 0.30f,
        innerShading = 0.08f,
        topReflection = 0.22f,
        borderColor = tokens.cardBorderColor,
        borderAlpha = tokens.cardBorderAlpha,
        borderWidthDp = 0.95f,
        outlineColor = tokens.cardOutlineColor,
        outlineAlpha = tokens.cardOutlineAlpha,
        outlineWidthDp = 0.3f,
        shadowAlpha = if (tokens.isDark) 0.24f else 0.10f,
        lightStrength = 0.85f,
    )

    fun dialogPane(tokens: GlassThemeTokens): GlassOptics = GlassOptics(
        bendMode = GlassBendMode.RADIAL,
        tintColor = tokens.dialogTint,
        tintAlpha = tokens.dialogTintAlpha,
        blurDp = 12f,
        saturation = 1.5f,
        refractionPx = 32f,
        bendDepth = 0.7f,
        bendCurve = 12f,
        dispersion = 0.06f,
        magnify = 0f,
        rimIntensity = 0.55f,
        innerShading = 0.10f,
        topReflection = 0.26f,
        borderColor = tokens.dialogBorderColor,
        borderAlpha = tokens.dialogBorderAlpha,
        borderWidthDp = 0.65f,
        outlineColor = Color.Black,
        outlineAlpha = if (tokens.isDark) 0.20f else 0.04f,
        outlineWidthDp = 0.3f,
        shadowAlpha = 0.28f,
        lightStrength = 1f,
    )

    fun floatingBar(tokens: GlassThemeTokens): GlassOptics = GlassOptics(
        bendMode = GlassBendMode.RADIAL,
        tintColor = if (tokens.isDark) Color(0xFF1F2026) else Color(0xFFFFFFFF),
        tintAlpha = if (tokens.isDark) 0.66f else 0.74f,
        blurDp = 12f,
        saturation = 1.5f,
        refractionPx = 30f,
        bendDepth = 0.7f,
        bendCurve = 10f,
        dispersion = 0.08f,
        magnify = 0.04f,
        rimIntensity = 0.55f,
        innerShading = 0.10f,
        topReflection = 0.28f,
        borderColor = if (tokens.isDark) Color.White else Color.Black,
        borderAlpha = if (tokens.isDark) 0.38f else 0.09f,
        borderWidthDp = 0.9f,
        outlineColor = Color.Black,
        outlineAlpha = if (tokens.isDark) 0.18f else 0.04f,
        outlineWidthDp = 0.3f,
        shadowAlpha = if (tokens.isDark) 0.30f else 0.12f,
        lightStrength = 1f,
    )

    fun clearButton(tokens: GlassThemeTokens): GlassOptics = GlassOptics(
        bendMode = GlassBendMode.EDGE,
        tintColor = if (tokens.isDark) Color(0xFF2B2D33) else Color(0xFFFFFFFF),
        tintAlpha = if (tokens.isDark) 0.42f else 0.58f,
        blurDp = 6f,
        saturation = 1.35f,
        refractionPx = 22f,
        bendDepth = 0.42f,
        bendCurve = 2.0f,
        dispersion = 0.12f,
        magnify = 0.08f,
        rimIntensity = 0.60f,
        innerShading = 0.12f,
        topReflection = 0.30f,
        borderColor = if (tokens.isDark) Color.White else Color.Black,
        borderAlpha = if (tokens.isDark) 0.24f else 0.10f,
        borderWidthDp = 0.9f,
        outlineColor = Color.Black,
        outlineAlpha = 0.08f,
        outlineWidthDp = 0.25f,
        shadowAlpha = if (tokens.isDark) 0.20f else 0.09f,
        lightStrength = 1f,
    )

    fun tintedButton(
        tintColor: Color,
        tokens: GlassThemeTokens,
    ): GlassOptics = GlassOptics(
        bendMode = GlassBendMode.EDGE,
        tintColor = tintColor,
        tintAlpha = 0.86f,
        blurDp = 3f,
        saturation = 1.2f,
        refractionPx = 20f,
        bendDepth = 0.40f,
        bendCurve = 2.2f,
        dispersion = 0.08f,
        magnify = 0.06f,
        rimIntensity = 0.62f,
        innerShading = 0.12f,
        topReflection = 0.32f,
        borderColor = Color.White,
        borderAlpha = if (tokens.isDark) 0.28f else 0.38f,
        borderWidthDp = 0.9f,
        outlineColor = Color.Black,
        outlineAlpha = 0.12f,
        outlineWidthDp = 0.25f,
        shadowAlpha = if (tokens.isDark) 0.26f else 0.14f,
        lightStrength = 1f,
    )

    fun clearLens(
        tokens: GlassThemeTokens,
        frost: Float,
        refractionPx: Float,
        magnify: Float,
    ): GlassOptics {
        val clear = 1f - frost.coerceIn(0f, 1f)
        return GlassOptics(
            bendMode = GlassBendMode.EDGE,
            tintColor = if (tokens.isDark && frost < 0.5f) Color(0xFF282A30) else Color.White,
            tintAlpha = lerpFloat(if (tokens.isDark) 0.14f else 0.18f, 0.96f, frost),
            blurDp = lerpFloat(0f, 3f, frost),
            saturation = lerpFloat(1.35f, 1.0f, frost),
            refractionPx = refractionPx * lerpFloat(0.08f, 1f, clear),
            bendDepth = 0.45f,
            bendCurve = 1.8f,
            dispersion = 0.12f * clear,
            magnify = magnify,
            rimIntensity = 0.65f * lerpFloat(0.12f, 1f, clear),
            innerShading = 0.11f * clear,
            topReflection = 0.28f * clear,
            borderColor = Color.White,
            borderAlpha = lerpFloat(0.65f, if (tokens.isDark) 0.35f else 0.55f, frost),
            borderWidthDp = 1.0f,
            outlineColor = Color.Black,
            outlineAlpha = 0.10f * clear,
            outlineWidthDp = 0.3f,
            shadowAlpha = 0.14f * clear,
            lightStrength = lerpFloat(0.25f, 1f, clear),
        )
    }
}
