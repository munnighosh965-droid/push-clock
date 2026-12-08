package com.powerclock.alarm.ui.scrolltide

import kotlin.math.pow

/**
 * Pure scroll math helpers adapted from Scrolltide's `patterns/engine.md` & `patterns/layers.md`.
 * Every scroll beat maps a scroll progress or pixel distance onto [0f, 1f] windows without allocating.
 */
object ScrolltideMath {

    fun clamp01(value: Float): Float = value.coerceIn(0f, 1f)

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /** Maps [value] inside [start, end] to normalized [0f, 1f]. */
    fun scrollRange(value: Float, start: Float, end: Float): Float {
        val span = end - start
        if (span <= 0.0001f) return if (value >= end) 1f else 0f
        return clamp01((value - start) / span)
    }

    /** Scrolltide house easing approximation for scroll-driven layers and drawn paths. */
    fun easeOutCubic(t: Float): Float {
        val c = clamp01(t)
        return 1f - (1f - c).pow(3)
    }

    /** Soft settle curve for headline reveal and parallax exit transitions. */
    fun smoothStep(t: Float): Float {
        val c = clamp01(t)
        return c * c * (3f - 2f * c)
    }

    /**
     * Normalized [0f, 1f] progress of the hero parallax stage given vertical [scrollPx]
     * over [stageSpanPx].
     */
    fun heroStageProgress(scrollPx: Float, stageSpanPx: Float): Float {
        if (stageSpanPx <= 1f) return 0f
        return clamp01(scrollPx / stageSpanPx)
    }

    /**
     * Scroll-linked reveal & draw progress for a section whose top rests at [contentTopY]
     * inside a vertically scrolled container at [scrollPx] for a [viewportHeightPx] screen.
     */
    fun drawnPathProgress(
        contentTopY: Float,
        scrollPx: Float,
        viewportHeightPx: Float,
        minProgress: Float = 0.24f,
    ): Float {
        if (viewportHeightPx <= 1f) return 1f
        val currentTopOnScreen = contentTopY - scrollPx
        val enterY = viewportHeightPx * 0.94f
        val settleSpan = (viewportHeightPx * 0.56f).coerceAtLeast(120f)
        val raw = scrollRange(enterY - currentTopOnScreen, 0f, settleSpan)
        return lerp(minProgress, 1f, easeOutCubic(raw))
    }

    /**
     * Focus weight in [0f, 1f] for an item in a horizontal Scrolltide reel based on
     * pixel distance from the viewport center.
     */
    fun reelFocusWeight(distanceFromCenterPx: Float, halfViewportPx: Float): Float {
        if (halfViewportPx <= 1f) return 1f
        val normalized = (kotlin.math.abs(distanceFromCenterPx) / halfViewportPx).coerceIn(0f, 1f)
        return 1f - normalized * normalized
    }
}
