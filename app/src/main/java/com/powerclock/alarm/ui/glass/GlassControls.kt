package com.powerclock.alarm.ui.glass

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Liquid Glass Switch ported from bilalgursen/liquid-glass (`controls/Switch.tsx`).
 *
 * Resting knob is a frosted white pill; while pressed or sliding across the track,
 * it swells into a clear refracting glass lens that bends the track beneath it.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    accentColor: Color? = null,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val activeAccent = accentColor ?: tokens.accent
    val currentOnChanged by rememberUpdatedState(onCheckedChange)

    val trackW = 54.dp
    val trackH = 30.dp
    val restKnobW = 31.dp
    val restKnobH = 24.dp
    val padDp = (trackH - restKnobH) / 2f
    val lensScale = 1.45f

    val posSpring = remember { GlassSpring(if (checked) 1f else 0f, 0f) }
    val pressSpring = remember { GlassSpring(0f, 0f) }
    var isPressed by remember { mutableStateOf(false) }
    var dragPos by remember { mutableStateOf<Float?>(null) }
    var animTick by remember { mutableFloatStateOf(0f) }

    val trackSource = rememberGlassBackdropSource()
    var knobCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var knobSizePx by remember { mutableStateOf(IntSize.Zero) }

    val shaderState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { GlassShaderState() }
    } else {
        null
    }

    LaunchedEffect(checked, isPressed, dragPos, reduceMotion) {
        val targetPos = dragPos ?: if (checked) 1f else 0f
        if (reduceMotion) {
            posSpring.x = targetPos
            posSpring.v = 0f
            pressSpring.x = if (isPressed) 1f else 0f
            pressSpring.v = 0f
            animTick += 1f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val running = withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f)
                lastNanos = nanos
                val tPos = dragPos ?: if (checked) 1f else 0f
                val travelling = dragPos == null && abs(posSpring.x - tPos) > 0.08f
                val a = if (dragPos != null) {
                    stepSpring(posSpring, tPos, 40f, 1f, dt)
                } else {
                    stepSpring(posSpring, tPos, GlassSprings.KNOB_TRAVEL, dt)
                }
                val b = stepSpring(pressSpring, if (isPressed || travelling) 1f else 0f, GlassSprings.PRESS, dt)
                animTick += 1f
                a || b
            }
            if (!running) break
        }
    }

    @Suppress("UNUSED_VARIABLE")
    val tick = animTick

    val pc = saturate(pressSpring.x)
    val knobW = lerpFloat(restKnobW.value, restKnobW.value * lensScale, pressSpring.x.coerceIn(-0.12f, 1.15f)).dp
    val knobH = lerpFloat(restKnobH.value, restKnobH.value * lensScale, pressSpring.x.coerceIn(-0.12f, 1.15f)).dp
    val travelDp = trackW - restKnobW - padDp * 2f
    val centerXDp = padDp + restKnobW / 2f + travelDp * saturate(posSpring.x)

    val knobXPx = with(density) { (centerXDp - knobW / 2f).toPx() }
    val knobYPx = with(density) { (trackH / 2f - knobH / 2f).toPx() }

    Box(
        modifier = modifier
            .size(width = trackW, height = trackH)
            .alpha(if (enabled) 1f else 0.45f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { currentOnChanged(it) },
            )
            .pointerInput(enabled, checked) {
                if (!enabled) return@pointerInput
                val travelPx = with(density) { travelDp.toPx() }.coerceAtLeast(1f)
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull() ?: continue
                        if (!down.pressed) continue
                        isPressed = true
                        val startX = down.position.x
                        val startVal = if (checked) 1f else 0f
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                isPressed = false
                                if (moved) {
                                    ch.consume()
                                    val finalPos = dragPos ?: startVal
                                    dragPos = null
                                    currentOnChanged(finalPos > 0.5f)
                                } else {
                                    dragPos = null
                                }
                                break
                            }
                            val dx = ch.position.x - startX
                            if (!moved && abs(dx) > 6f) moved = true
                            if (moved) {
                                dragPos = saturate(startVal + dx / travelPx)
                                ch.consume()
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Child 1: Track recorded into trackSource so the lens refracts it
        LiquidGlassContentRecorder(
            source = trackSource,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val r = size.height * 0.5f
                        drawRoundRect(
                            color = tokens.track,
                            cornerRadius = CornerRadius(r, r),
                        )
                        val fillAlpha = saturate(posSpring.x)
                        if (fillAlpha > 0.01f) {
                            drawRoundRect(
                                color = activeAccent.copy(alpha = fillAlpha),
                                cornerRadius = CornerRadius(r, r),
                            )
                        }
                    },
            )
        }

        // Child 2: Swelling Liquid Glass Knob Lens
        val frost = 1f - pc
        val optics = GlassPresets.clearLens(
            tokens = tokens,
            frost = frost,
            refractionPx = with(density) { 10.dp.toPx() },
            magnify = 0.08f * pc,
        ).copy(
            tintColor = if (frost > 0.35f) Color.White else Color.White,
            tintAlpha = lerpFloat(0.16f, 0.96f, frost),
            shadowAlpha = 0.20f,
        )

        val knobShape = CircleShape
        val radiusPx = with(density) { (knobH / 2f).toPx() }
        val knobMod = Modifier
            .offset { IntOffset(knobXPx.roundToInt(), knobYPx.roundToInt()) }
            .size(width = knobW, height = knobH)
            .onSizeChanged { knobSizePx = it }
            .onGloballyPositioned { knobCoords = it }
            .shadow(
                elevation = lerpFloat(3f, 8f, pc).dp,
                shape = knobShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            )
            .clip(knobShape)

        Box(modifier = knobMod) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderState != null && knobSizePx.width >= 2 && knobSizePx.height >= 2) {
                val sizeF = knobSizePx.toSize()
                val effect = shaderState.buildRenderEffect(
                    size = sizeF,
                    cornerRadiiPx = computeCornerRadiiPx(sizeF, radiusPx),
                    bevelPx = min(sizeF.width, sizeF.height) * 0.42f,
                    blurPx = lerpFloat(0f, 1.5f, frost),
                    optics = optics,
                    glowCenterPx = Offset.Zero,
                    glowRadiusPx = 1f,
                    glowIntensity = 0f,
                    lightDir = Offset(0.707f, -0.707f),
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { renderEffect = effect }
                        .drawBackdropSlice(
                            backdrop = trackSource,
                            childCoords = knobCoords,
                            fallbackColor = Color.White,
                        ),
                )
            } else {
                // API 26–32 fallback knob
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = lerpFloat(0.32f, 0.98f, frost)),
                                    Color(0xFFE9EBEF).copy(alpha = lerpFloat(0.18f, 0.95f, frost)),
                                ),
                            ),
                        )
                        .drawBehind {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.8f),
                                cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        },
                )
            }
        }
    }
}

/**
 * Liquid Glass Slider ported from bilalgursen/liquid-glass (`controls/RangeSlider.tsx`).
 *
 * Resting thumb is a crisp frosted pill that expands into a wide refracting clear glass
 * lens when held or dragged, with velocity-driven squash & stretch over the live track.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    accentColor: Color? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val activeAccent = accentColor ?: tokens.accent
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val fraction = saturate((value - valueRange.start) / span)

    val valueSpring = remember { GlassSpring(fraction, 0f) }
    val pressSpring = remember { GlassSpring(0f, 0f) }
    var stretch by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }
    var animTick by remember { mutableFloatStateOf(0f) }

    val trackSource = rememberGlassBackdropSource()
    var thumbCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var thumbSizePx by remember { mutableStateOf(IntSize.Zero) }
    val shaderState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { GlassShaderState() }
    } else {
        null
    }

    LaunchedEffect(fraction, isPressed, reduceMotion) {
        if (reduceMotion) {
            valueSpring.x = fraction
            valueSpring.v = 0f
            pressSpring.x = if (isPressed) 1f else 0f
            pressSpring.v = 0f
            stretch = 0f
            animTick += 1f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val running = withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f)
                lastNanos = nanos
                val moving = stepSpring(valueSpring, fraction, GlassSprings.SLIDER_VALUE, dt)
                val targetStretch = (valueSpring.v * 0.045f).coerceIn(-0.08f, 0.08f)
                stretch += (targetStretch - stretch) * min(1f, dt * 18f)
                val pressing = stepSpring(pressSpring, if (isPressed) 1f else 0f, GlassSprings.PRESS, dt)
                animTick += 1f
                moving || pressing || abs(stretch) > 1e-4f
            }
            if (!running) break
        }
    }

    fun emitFraction(f: Float) {
        val clamped = saturate(f)
        val snapped = if (steps > 0) {
            val intervals = steps + 1
            (clamped * intervals).roundToInt().toFloat() / intervals
        } else {
            clamped
        }
        currentOnChange((valueRange.start + snapped * span).coerceIn(valueRange.start, valueRange.endInclusive))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps,
                )
                setProgress { target ->
                    val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                    currentOnChange(clamped)
                    currentOnFinished?.invoke()
                    true
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                val wPx = size.width.toFloat().coerceAtLeast(1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var dragged = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            if (!dragged) {
                                emitFraction(ch.position.x / wPx)
                            }
                            isPressed = false
                            currentOnFinished?.invoke()
                            break
                        }
                        val dx = abs(ch.position.x - down.position.x)
                        val dy = abs(ch.position.y - down.position.y)
                        if (!dragged && dy > dx && dy > viewConfiguration.touchSlop) {
                            // Vertical scroll takes over; let parent scroll smoothly.
                            isPressed = false
                            break
                        }
                        if (dx > 2f) {
                            dragged = true
                            ch.consume()
                            emitFraction(ch.position.x / wPx)
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = animTick

        val areaWDp = maxWidth
        val trackHeightDp = 9.dp
        val pc = saturate(pressSpring.x)
        val thumbWDp = lerpFloat(34f, 56f, pressSpring.x.coerceIn(-0.12f, 1.15f)).dp
        val thumbHDp = lerpFloat(20f, 30f, pressSpring.x.coerceIn(-0.12f, 1.15f)).dp

        val insetDp = thumbWDp / 2f * (1f - 0.35f * pc)
        val usableTravelDp = (areaWDp - insetDp * 2f).coerceAtLeast(1.dp)
        val thumbCenterDp = insetDp + usableTravelDp * saturate(valueSpring.x)
        val thumbXDp = thumbCenterDp - thumbWDp / 2f
        val thumbXPx = with(density) { thumbXDp.toPx() }

        // Child 1: Track recorded into trackSource
        LiquidGlassContentRecorder(
            source = trackSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(trackHeightDp)
                    .drawBehind {
                        val r = size.height * 0.5f
                        drawRoundRect(
                            color = tokens.track,
                            cornerRadius = CornerRadius(r, r),
                        )
                        val fillW = (size.width * saturate(valueSpring.x)).coerceAtLeast(size.height)
                        if (saturate(valueSpring.x) > 0.005f) {
                            drawRoundRect(
                                color = activeAccent,
                                size = Size(fillW, size.height),
                                cornerRadius = CornerRadius(r, r),
                            )
                        }
                    },
            )
        }

        // Child 2: Expanding Clear Glass Thumb Lens
        val frost = 1f - pc
        val optics = GlassPresets.clearLens(
            tokens = tokens,
            frost = frost,
            refractionPx = with(density) { 12.dp.toPx() },
            magnify = 0.08f * pc,
        ).copy(
            tintAlpha = lerpFloat(0.14f, 0.96f, frost),
            shadowAlpha = 0.18f,
        )
        val thumbShape = CircleShape
        val radiusPx = with(density) { (thumbHDp / 2f).toPx() }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbXPx.roundToInt(), 0) }
                .size(width = thumbWDp, height = thumbHDp)
                .graphicsLayer {
                    scaleX = 1f + abs(stretch)
                    scaleY = 1f - abs(stretch) * 0.45f
                }
                .onSizeChanged { thumbSizePx = it }
                .onGloballyPositioned { thumbCoords = it }
                .shadow(
                    elevation = lerpFloat(3f, 8f, pc).dp,
                    shape = thumbShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.25f),
                )
                .clip(thumbShape),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderState != null && thumbSizePx.width >= 2 && thumbSizePx.height >= 2) {
                val sizeF = thumbSizePx.toSize()
                val effect = shaderState.buildRenderEffect(
                    size = sizeF,
                    cornerRadiiPx = computeCornerRadiiPx(sizeF, radiusPx),
                    bevelPx = min(sizeF.width, sizeF.height) * 0.42f,
                    blurPx = lerpFloat(0f, 1.5f, frost),
                    optics = optics,
                    glowCenterPx = Offset.Zero,
                    glowRadiusPx = 1f,
                    glowIntensity = 0f,
                    lightDir = Offset(0.707f, -0.707f),
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { renderEffect = effect }
                        .drawBackdropSlice(
                            backdrop = trackSource,
                            childCoords = thumbCoords,
                            fallbackColor = Color.White,
                        ),
                )
            } else {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = lerpFloat(0.32f, 0.98f, frost)),
                                    Color(0xFFE9EBEF).copy(alpha = lerpFloat(0.18f, 0.95f, frost)),
                                ),
                            ),
                        )
                        .drawBehind {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.85f),
                                cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        },
                )
            }
        }
    }
}

/**
 * Navigation tab item descriptor for [GlassBottomBar].
 */
data class GlassTabItem(
    val label: String,
    val icon: ImageVector,
)

/**
 * Floating Liquid Glass Bottom Navigation Dock with a traveling refracting [GlassLens]
 * pill ported from bilalgursen/liquid-glass (`glass-tabs.tsx` + `glass-lens.tsx`).
 */
@Composable
fun GlassBottomBar(
    tabs: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val contentBackdrop = LocalContentBackdrop.current ?: LocalStageBackdrop.current

    val lensIndexSpring = remember { GlassSpring(selectedIndex.toFloat(), 0f) }
    val travelSwellSpring = remember { GlassSpring(0f, 0f) }
    var animTick by remember { mutableFloatStateOf(0f) }
    var pressedTab by remember { mutableStateOf<Int?>(null) }

    val tabsSource = rememberGlassBackdropSource()
    var lensCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lensSizePx by remember { mutableStateOf(IntSize.Zero) }
    val lensShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { GlassShaderState() }
    } else {
        null
    }

    LaunchedEffect(selectedIndex, pressedTab, reduceMotion) {
        if (reduceMotion) {
            lensIndexSpring.x = selectedIndex.toFloat()
            lensIndexSpring.v = 0f
            travelSwellSpring.x = 0f
            travelSwellSpring.v = 0f
            animTick += 1f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val running = withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f)
                lastNanos = nanos
                val moving = stepSpring(lensIndexSpring, selectedIndex.toFloat(), GlassSprings.LENS_MOVE, dt)
                val distFromTarget = abs(lensIndexSpring.x - selectedIndex.toFloat())
                val wantClear = pressedTab != null || distFromTarget > 0.06f
                val swelling = stepSpring(
                    travelSwellSpring,
                    if (wantClear) 1f else 0f,
                    GlassSprings.PRESS,
                    dt,
                )
                animTick += 1f
                moving || swelling
            }
            if (!running) break
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(66.dp),
        optics = GlassPresets.floatingBar(tokens),
        isPill = true,
        backdrop = contentBackdrop,
        reduceMotion = reduceMotion,
        enableSwell = false,
        enableGlow = false,
        enablePull = false,
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = animTick

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val tabWidthDp = maxWidth / count
            val pc = saturate(travelSwellSpring.x)
            val lensW = tabWidthDp * (1f + 0.10f * pc)
            val lensH = maxHeight * (1f + 0.14f * pc)
            val lensXDp = tabWidthDp * lensIndexSpring.x - (lensW - tabWidthDp) / 2f
            val lensYDp = -(lensH - maxHeight) / 2f
            val lensXPx = with(density) { lensXDp.toPx() }
            val lensYPx = with(density) { lensYDp.toPx() }

            // Layer 1: Underlying unselected labels & icons recorded so the traveling lens refracts them
            LiquidGlassContentRecorder(
                source = tabsSource,
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {},
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = index == selectedIndex
                        val tint = if (isSelected && pc < 0.25f) tokens.accent else tokens.textMuted
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = tint,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Layer 2: Traveling GlassLens pill
            val lensFrost = 1f - pc
            val lensOptics = GlassPresets.clearLens(
                tokens = tokens,
                frost = lensFrost * 0.45f,
                refractionPx = with(density) { 10.dp.toPx() },
                magnify = 0.12f * pc,
            ).copy(
                tintColor = if (tokens.isDark) Color(0xFF2D2F36) else Color.White,
                tintAlpha = lerpFloat(if (tokens.isDark) 0.20f else 0.22f, if (tokens.isDark) 0.52f else 0.72f, lensFrost),
                borderColor = Color.White,
                borderAlpha = if (tokens.isDark) 0.35f else 0.65f,
                shadowAlpha = if (tokens.isDark) 0.22f else 0.08f,
            )
            val lensRadiusPx = with(density) { (lensH / 2f).toPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(lensXPx.roundToInt(), lensYPx.roundToInt()) }
                    .size(width = lensW, height = lensH)
                    .onSizeChanged { lensSizePx = it }
                    .onGloballyPositioned { lensCoords = it }
                    .clip(CircleShape),
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null && lensSizePx.width >= 2 && lensSizePx.height >= 2) {
                    val sizeF = lensSizePx.toSize()
                    val effect = lensShader.buildRenderEffect(
                        size = sizeF,
                        cornerRadiiPx = computeCornerRadiiPx(sizeF, lensRadiusPx),
                        bevelPx = min(sizeF.width, sizeF.height) * 0.40f,
                        blurPx = lerpFloat(0f, 1.5f, lensFrost),
                        optics = lensOptics,
                        glowCenterPx = Offset.Zero,
                        glowRadiusPx = 1f,
                        glowIntensity = 0f,
                        lightDir = Offset(0.707f, -0.707f),
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .graphicsLayer { renderEffect = effect }
                            .drawBackdropSlice(
                                backdrop = tabsSource,
                                childCoords = lensCoords,
                                fallbackColor = Color.Transparent,
                            ),
                    )
                } else {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(lensOptics.tintColor.copy(alpha = lensOptics.tintAlpha))
                            .drawBehind {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = lensOptics.borderAlpha),
                                    cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            },
                    )
                }
            }

            // Layer 3: Crisp interactive hit targets + selected accent overlay
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    val fg = if (isSelected) tokens.accent else tokens.textMuted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .pointerInput(index) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull() ?: continue
                                        pressedTab = if (ch.pressed) index else null
                                    }
                                }
                            }
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(index) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = fg,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * In-window overlay registry so [GlassAlertDialog] renders inside the same Window
 * above [LiquidGlassContentRecorder] and genuinely blurs & refracts the live UI behind it.
 */
@Stable
class GlassOverlayHostState {
    internal class Entry(val content: @Composable () -> Unit)

    internal val entries = mutableStateListOf<Entry>()
}

val LocalGlassOverlayHost = compositionLocalOf<GlassOverlayHostState?> { null }

@Composable
fun GlassOverlayHost(
    state: GlassOverlayHostState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        state.entries.forEach { entry ->
            entry.content()
        }
    }
}

enum class GlassDialogActionVariant { QUIET, SOLID, DESTRUCTIVE }

/**
 * Apple iOS 26 / bilalgursen/liquid-glass capsule button for dialogs.
 */
@Composable
fun GlassDialogActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassDialogActionVariant = GlassDialogActionVariant.QUIET,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val bg = when (variant) {
        GlassDialogActionVariant.QUIET -> if (tokens.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF1D1D1F).copy(alpha = 0.08f)
        GlassDialogActionVariant.SOLID -> tokens.accentSolid
        GlassDialogActionVariant.DESTRUCTIVE -> if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1D1D1F).copy(alpha = 0.08f)
    }
    val fg = when (variant) {
        GlassDialogActionVariant.QUIET -> tokens.text
        GlassDialogActionVariant.SOLID -> Color.White
        GlassDialogActionVariant.DESTRUCTIVE -> tokens.destructive
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/**
 * Frosted Liquid Glass Alert Dialog ported from bilalgursen/liquid-glass (`glass-dialog.tsx`).
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    reduceMotion: Boolean = false,
) {
    val overlayHost = LocalGlassOverlayHost.current
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val latestTitle by rememberUpdatedState(title)
    val latestText by rememberUpdatedState(text)
    val latestConfirm by rememberUpdatedState(confirmButton)
    val latestDismissBtn by rememberUpdatedState(dismissButton)

    if (overlayHost != null) {
        DisposableEffect(overlayHost) {
            val entry = GlassOverlayHostState.Entry {
                BackHandler { latestDismiss() }
                GlassDialogPane(
                    onDismissRequest = latestDismiss,
                    title = latestTitle,
                    text = latestText,
                    confirmButton = latestConfirm,
                    dismissButton = latestDismissBtn,
                    reduceMotion = reduceMotion,
                )
            }
            overlayHost.entries.add(entry)
            onDispose {
                overlayHost.entries.remove(entry)
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogPane(
                onDismissRequest = onDismissRequest,
                title = title,
                text = text,
                confirmButton = confirmButton,
                dismissButton = dismissButton,
                reduceMotion = reduceMotion,
            )
        }
    }
}

@Composable
private fun GlassDialogPane(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable (() -> Unit)?,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
    reduceMotion: Boolean,
) {
    val tokens = LocalGlassTokens.current
    val backdrop = LocalContentBackdrop.current ?: LocalStageBackdrop.current
    val scaleSpring = remember { GlassSpring(if (reduceMotion) 1f else 0.92f, 0f) }
    val alphaSpring = remember { GlassSpring(if (reduceMotion) 1f else 0f, 0f) }
    var tick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            scaleSpring.x = 1f
            alphaSpring.x = 1f
            tick += 1f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val running = withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f)
                lastNanos = nanos
                val a = stepSpring(scaleSpring, 1f, GlassSprings.DIALOG_SCALE, dt)
                val b = stepSpring(alphaSpring, 1f, 22f, 1f, dt)
                tick += 1f
                a || b
            }
            if (!running) break
        }
    }

    @Suppress("UNUSED_VARIABLE")
    val frameTick = tick
    val alphaVal = saturate(alphaSpring.x)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f * alphaVal))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissRequest,
            ),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 280.dp, max = 360.dp)
                .graphicsLayer {
                    scaleX = scaleSpring.x
                    scaleY = scaleSpring.x
                    alpha = alphaVal
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            optics = GlassPresets.dialogPane(tokens),
            cornerRadius = 34.dp,
            backdrop = backdrop,
            reduceMotion = reduceMotion,
            enableSwell = false,
            enableGlow = false,
            enablePull = false,
        ) {
            CompositionLocalProvider(LocalContentColor provides tokens.text) {
                Column(
                    modifier = Modifier.padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 16.dp),
                ) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                        title()
                    }
                    if (text != null) {
                        Spacer(Modifier.height(10.dp))
                        CompositionLocalProvider(LocalContentColor provides tokens.textMuted) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                text()
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}
