package com.powerclock.alarm.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize

/**
 * Holds a recorded [GraphicsLayer] and its root [LayoutCoordinates] so sibling/overlay
 * Liquid Glass surfaces can slice and refract the real rendered pixels behind them.
 */
@Stable
class GlassBackdropSource(
    val layer: GraphicsLayer,
) {
    var rootCoords by mutableStateOf<LayoutCoordinates?>(null)
    var recordedSize by mutableStateOf(IntSize.Zero)
    internal var isRecording by mutableStateOf(false)

    val isReady: Boolean
        get() = !isRecording && recordedSize.width > 0 && recordedSize.height > 0 && rootCoords?.isAttached == true

    fun offsetFor(childCoords: LayoutCoordinates?): Offset? {
        val root = rootCoords ?: return null
        if (!root.isAttached || childCoords == null || !childCoords.isAttached) return null
        return try {
            root.localPositionOf(childCoords, Offset.Zero)
        } catch (_: Throwable) {
            null
        }
    }
}

/** Backdrop behind inline scrollable cards/buttons (the ambient stage). */
val LocalStageBackdrop = compositionLocalOf<GlassBackdropSource?> { null }

/** Backdrop behind floating overlays (bottom bar, FAB, dialogs, HUDs). */
val LocalContentBackdrop = compositionLocalOf<GlassBackdropSource?> { null }

@Composable
fun rememberGlassBackdropSource(): GlassBackdropSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdropSource(layer) }
}

/**
 * Draws the pure bilalgursen/liquid-glass neutral stage with subtle ambient lighting
 * (using AGSL on API 33+ and multi-stop radial gradients on API 26–32) and records it
 * into [source] so cards and controls can refract it smoothly while scrolling.
 */
@Composable
fun LiquidGlassStageBackground(
    source: GlassBackdropSource,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    val meshShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { StageMeshShaderState() }
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { source.rootCoords = it }
            .drawWithContent {
                val drawSize = size
                source.recordedSize = IntSize(drawSize.width.toInt(), drawSize.height.toInt())
                source.isRecording = true
                try {
                    source.layer.record {
                        drawRect(color = tokens.stage)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && meshShader != null) {
                            val shader = meshShader.asShaderBrush(drawSize, tokens)
                            drawRect(brush = ShaderBrush(shader), size = drawSize)
                        } else {
                            drawStageFallback(drawSize, tokens)
                        }
                    }
                } finally {
                    source.isRecording = false
                }
                drawLayer(source.layer)
            },
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStageFallback(
    size: Size,
    tokens: GlassThemeTokens,
) {
    val accentAlpha = if (tokens.isDark) 0.14f else 0.09f
    val hiAlpha = if (tokens.isDark) 0.06f else 0.25f
    val highlight = if (tokens.isDark) Color(0xFF282B36) else Color.White

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(tokens.accent.copy(alpha = accentAlpha), Color.Transparent),
            center = Offset(size.width * 0.18f, size.height * 0.15f),
            radius = size.maxDimension * 0.55f,
        ),
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(highlight.copy(alpha = hiAlpha), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.36f),
            radius = size.maxDimension * 0.50f,
        ),
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(tokens.accent.copy(alpha = accentAlpha * 0.72f), Color.Transparent),
            center = Offset(size.width * 0.32f, size.height * 0.84f),
            radius = size.maxDimension * 0.55f,
        ),
    )
}

/**
 * Wraps screen content so floating glass overlays (bottom bar, FAB, modal dialogs)
 * can sample the live rendered UI pixels beneath them.
 */
@Composable
fun LiquidGlassContentRecorder(
    source: GlassBackdropSource,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .onGloballyPositioned { source.rootCoords = it }
            .drawWithContent {
                source.recordedSize = IntSize(size.width.toInt(), size.height.toInt())
                source.isRecording = true
                try {
                    source.layer.record {
                        this@drawWithContent.drawContent()
                    }
                } finally {
                    source.isRecording = false
                }
                drawLayer(source.layer)
            },
        content = content,
    )
}

/**
 * Draws the slice of [backdrop] lying behind [childCoords] (or falls back to [fallbackColor]).
 * Designed to be wrapped inside a `graphicsLayer { renderEffect = ... }`.
 */
fun Modifier.drawBackdropSlice(
    backdrop: GlassBackdropSource?,
    childCoords: LayoutCoordinates?,
    fallbackColor: Color,
): Modifier = drawBehind {
    drawRect(color = fallbackColor)
    if (backdrop != null && backdrop.isReady) {
        val offset = backdrop.offsetFor(childCoords)
        if (offset != null) {
            translate(-offset.x, -offset.y) {
                drawLayer(backdrop.layer)
            }
        }
    }
}

/**
 * Convenience container for a modal screen host (such as RingingActivity or Onboarding)
 * that doesn't share MainActivity's Scaffold, providing both stage + content layers.
 */
@Composable
fun LiquidGlassScreenHost(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val stageSource = rememberGlassBackdropSource()
    val contentSource = rememberGlassBackdropSource()
    val tokens = LocalGlassTokens.current

    androidx.compose.runtime.CompositionLocalProvider(
        LocalStageBackdrop provides stageSource,
        LocalContentBackdrop provides contentSource,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.stage),
        ) {
            LiquidGlassStageBackground(source = stageSource)
            LiquidGlassContentRecorder(
                source = contentSource,
                modifier = Modifier.fillMaxSize(),
                content = content,
            )
        }
    }
}
