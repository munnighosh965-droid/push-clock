package com.powerclock.alarm.ui.glass

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GlassPhysicsTest {

    @Test
    fun criticallyDampedSpring_convergesWithoutOvershoot() {
        val spring = GlassSpring(0f, 0f)
        var maxVal = 0f
        var steps = 0
        while (stepSpring(spring, 1f, GlassSprings.SLIDER_VALUE, 1f / 60f) && steps < 300) {
            if (spring.x > maxVal) maxVal = spring.x
            steps++
        }
        assertThat(spring.x).isEqualTo(1f)
        assertThat(spring.v).isEqualTo(0f)
        assertThat(maxVal).isAtMost(1.0001f)
    }

    @Test
    fun underdampedPressSpring_overshootsAndSettles() {
        val spring = GlassSpring(0f, 0f)
        var maxVal = 0f
        var steps = 0
        while (stepSpring(spring, 1f, GlassSprings.PRESS, 1f / 60f) && steps < 300) {
            if (spring.x > maxVal) maxVal = spring.x
            steps++
        }
        assertThat(maxVal).isGreaterThan(1.05f)
        assertThat(spring.x).isEqualTo(1f)
        assertThat(spring.v).isEqualTo(0f)
    }

    @Test
    fun hoverSprings_haveDistinctFrequenciesForLiquidWobble() {
        assertThat(GlassSprings.HOVER_X.omega).isNotEqualTo(GlassSprings.HOVER_Y.omega)
        assertThat(GlassSprings.HOVER_X.zeta).isLessThan(1f)
        assertThat(GlassSprings.HOVER_Y.zeta).isLessThan(1f)
    }

    @Test
    fun liquidGlassTokens_matchKitPalette() {
        assertThat(GlassThemeTokens.Light.stage).isEqualTo(Color(0xFFEFE9DF))
        assertThat(GlassThemeTokens.Light.surface).isEqualTo(Color(0xFFE4DDD1))
        assertThat(GlassThemeTokens.Dark.stage).isEqualTo(Color(0xFF05070C))
        assertThat(GlassThemeTokens.Dark.surface).isEqualTo(Color(0xFF0D111A))
        assertThat(GlassThemeTokens.Light.accent).isEqualTo(Color(0xFF0A66D6))
        assertThat(GlassThemeTokens.Dark.accent).isEqualTo(Color(0xFF3B93FF))
    }

    @Test
    fun cardPresets_applyExpectedTintAndSaturation() {
        val light = GlassPresets.card(GlassThemeTokens.Light)
        val dark = GlassPresets.card(GlassThemeTokens.Dark)
        assertThat(light.tintAlpha).isWithin(0.001f).of(0.86f)
        assertThat(dark.tintAlpha).isWithin(0.001f).of(0.68f)
        assertThat(light.saturation).isWithin(0.001f).of(1.5f)
        assertThat(dark.borderAlpha).isWithin(0.001f).of(0.34f)
    }
}
