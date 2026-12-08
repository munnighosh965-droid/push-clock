package com.powerclock.alarm.ui.scrolltide

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ScrolltideMathTest {

    @Test
    fun scrollRange_clampsAndNormalizes() {
        assertThat(ScrolltideMath.scrollRange(5f, 10f, 30f)).isEqualTo(0f)
        assertThat(ScrolltideMath.scrollRange(10f, 10f, 30f)).isEqualTo(0f)
        assertThat(ScrolltideMath.scrollRange(20f, 10f, 30f)).isWithin(0.001f).of(0.5f)
        assertThat(ScrolltideMath.scrollRange(45f, 10f, 30f)).isEqualTo(1f)
    }

    @Test
    fun easeOutCubic_isMonotonicWithinUnitInterval() {
        val e0 = ScrolltideMath.easeOutCubic(0f)
        val eHalf = ScrolltideMath.easeOutCubic(0.5f)
        val e1 = ScrolltideMath.easeOutCubic(1f)
        assertThat(e0).isEqualTo(0f)
        assertThat(eHalf).isGreaterThan(0.5f)
        assertThat(e1).isEqualTo(1f)
    }

    @Test
    fun drawnPathProgress_neverStartsBelowMinimumAndCompletesAtTop() {
        val start = ScrolltideMath.drawnPathProgress(
            contentTopY = 1200f,
            scrollPx = 0f,
            viewportHeightPx = 1000f,
            minProgress = 0.25f,
        )
        val mid = ScrolltideMath.drawnPathProgress(
            contentTopY = 1200f,
            scrollPx = 560f,
            viewportHeightPx = 1000f,
            minProgress = 0.25f,
        )
        val settled = ScrolltideMath.drawnPathProgress(
            contentTopY = 1200f,
            scrollPx = 1000f,
            viewportHeightPx = 1000f,
            minProgress = 0.25f,
        )
        assertThat(start).isWithin(0.001f).of(0.25f)
        assertThat(mid).isGreaterThan(start)
        assertThat(mid).isLessThan(1f)
        assertThat(settled).isEqualTo(1f)
    }

    @Test
    fun reelFocusWeight_peaksAtCenterAndDropsAtEdges() {
        assertThat(ScrolltideMath.reelFocusWeight(0f, 400f)).isEqualTo(1f)
        assertThat(ScrolltideMath.reelFocusWeight(200f, 400f)).isWithin(0.001f).of(0.75f)
        assertThat(ScrolltideMath.reelFocusWeight(500f, 400f)).isEqualTo(0f)
    }
}
