package com.powerclock.alarm.ui.glass

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Core Liquid Glass container ported from bilalgursen/liquid-glass (`GlassLayer` + `engine.ts`).
 *
 * - API 33+: Runs the AGSL RuntimeShader over the live recorded [backdrop] (and hardware blur).
 * - API 31–32: Applies hardware RenderEffect blur + Canvas specular rim, inner shading, and press glow.
 * - API 26–30: Renders a clean translucent frosted Canvas/Brush fallback with specular border.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    optics: GlassOptics = GlassPresets.card(LocalGlassTokens.current),
    cornerRadius: Dp = 24.dp,
    isPill: Boolean = false,
    backdrop: GlassBackdropSource? = LocalStageBackdrop.current,
    reduceMotion: Boolean = false,
    enableSwell: Boolean = false,
    enableGlow: Boolean = false,
    enablePull: Boolean = false,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pressSpring = remember { GlassSpring(0f, 0f) }
    val swellXSpring = remember { GlassSpring(1f, 0f) }
    val swellYSpring = remember { GlassSpring(1f, 0f) }
    val pullXSpring = remember { GlassSpring(0f, 0f) }
    val pullYSpring = remember { GlassSpring(0f, 0f) }
    val glowSpring = remember { GlassSpring(0f, 0f) }
    val glowRadiusSpring = remember { GlassSpring(1f, 0f) }

    var pressed by remember { mutableStateOf(false) }
    var pressLocalPos by remember { mutableStateOf(Offset.Zero) }
    var pullTarget by remember { mutableStateOf(Offset.Zero) }

    var renderTick by remember { mutableFloatStateOf(0f) }
    var animActive by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressed = true
                    pressLocalPos = interaction.pressPosition
                    if (enableGlow && !reduceMotion) {
                        glowSpring.x = max(glowSpring.x, 1.35f)
                        glowRadiusSpring.x = max(sizePx.height.toFloat(), 64f) * 1.1f
                    }
                    animActive = true
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressed = false
                    pullTarget = Offset.Zero
                    animActive = true
                }
            }
        }
    }

    LaunchedEffect(animActive, pressed, pullTarget, reduceMotion, enableSwell, enableGlow, enablePull) {
        if (!animActive) return@LaunchedEffect
        if (reduceMotion) {
            pressSpring.x = if (pressed) 1f else 0f
            pressSpring.v = 0f
            swellXSpring.x = 1f
            swellYSpring.x = 1f
            pullXSpring.x = 0f
            pullYSpring.x = 0f
            glowSpring.x = 0f
            renderTick += 1f
            animActive = false
            return@LaunchedEffect
        }

        var lastNanos = 0L
        while (true) {
            val keepGoing = withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f)
                lastNanos = nanos

                val targetPress = if (pressed) 1f else 0f
                val pMoving = stepSpring(pressSpring, targetPress, GlassSprings.PRESS, dt)

                val targetSX = if (enableSwell && pressed) 1.032f else 1f
                val targetSY = if (enableSwell && pressed) 1.044f else 1f
                val sxMoving = stepSpring(swellXSpring, targetSX, GlassSprings.HOVER_X, dt)
                val syMoving = stepSpring(swellYSpring, targetSY, GlassSprings.HOVER_Y, dt)

                val pxMoving = if (enablePull) {
                    stepSpring(pullXSpring, pullTarget.x, GlassSprings.PULL, dt)
                } else {
                    false
                }
                val pyMoving = if (enablePull) {
                    stepSpring(pullYSpring, pullTarget.y, GlassSprings.PULL, dt)
                } else {
                    false
                }

                val glowTarget = if (enableGlow && pressed) 1.15f else 0f
                val gMoving = stepSpring(glowSpring, glowTarget, omega = 9f, zeta = 1f, dtSeconds = dt)
                val maxR = max(hypot(sizePx.width.toFloat(), sizePx.height.toFloat()), 80f)
                val radTarget = if (pressed) maxR * 0.65f else maxR * 1.35f
                val grMoving = stepSpring(glowRadiusSpring, radTarget, omega = 6f, zeta = 1f, dtSeconds = dt)

                renderTick += 1f
                pMoving || sxMoving || syMoving || pxMoving || pyMoving || gMoving || grMoving
            }
            if (!keepGoing) {
                animActive = false
                break
            }
        }
    }

    val shape: Shape = if (isPill) CircleShape else RoundedCornerShape(cornerRadius)
    val effectiveRadiusPx = with(density) {
        val w = sizePx.width.toFloat()
        val h = sizePx.height.toFloat()
        val maxR = min(w, h) * 0.5f
        if (isPill) maxR else cornerRadius.toPx().coerceIn(0f, maxR)
    }

    val shaderState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { GlassShaderState() }
    } else {
        null
    }

    val blurPx = with(density) { optics.blurDp.dp.toPx() }
    val bevelPx = with(density) {
        val base = min(sizePx.width, sizePx.height) * 0.38f
        max(base.coerceAtMost(42.dp.toPx()), 8f)
    }

    val pressAmount = pressSpring.x.coerceIn(0f, 1.2f)
    val scaleXVal = swellXSpring.x + (if (enablePull) (kotlin.math.abs(pullXSpring.x) * 0.002f).coerceAtMost(0.04f) else 0f)
    val scaleYVal = swellYSpring.x + (if (enablePull) (kotlin.math.abs(pullYSpring.x) * 0.002f).coerceAtMost(0.04f) else 0f)
    val shadowDp = if (optics.shadowAlpha > 0f) (if (enableSwell) 10.dp else 14.dp) else 0.dp

    val surfaceModifier = modifier
        .onSizeChanged { sizePx = it }
        .onGloballyPositioned { coords = it }
        .graphicsLayer {
            scaleX = scaleXVal
            scaleY = scaleYVal
            translationX = pullXSpring.x
            translationY = pullYSpring.x
        }
        .then(
            if (shadowDp > 0.dp) {
                Modifier.shadow(
                    elevation = shadowDp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = optics.shadowAlpha),
                    spotColor = Color.Black.copy(alpha = optics.shadowAlpha * 1.15f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .then(
            if (onClick != null) {
                Modifier
                    .pointerInput(enabled, enablePull) {
                        if (!enabled) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val first = event.changes.firstOrNull() ?: continue
                                if (first.pressed) {
                                    pressLocalPos = first.position
                                    if (enablePull) {
                                        val dx = (first.position.x - size.width * 0.5f) * 0.08f
                                        val dy = (first.position.y - size.height * 0.5f) * 0.08f
                                        val maxPull = 6f * density.density
                                        pullTarget = Offset(
                                            dx.coerceIn(-maxPull, maxPull),
                                            dy.coerceIn(-maxPull, maxPull),
                                        )
                                        animActive = true
                                    }
                                }
                                if (first.changedToUpIgnoreConsumed()) {
                                    pullTarget = Offset.Zero
                                    animActive = true
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        role = role,
                        onClick = onClick,
                    )
            } else {
                Modifier
            },
        )
        .alpha(if (enabled) 1f else 0.45f)

    Box(modifier = surfaceModifier) {
        // Trigger recomposition/redraw of shader uniforms when spring animates.
        @Suppress("UNUSED_VARIABLE")
        val frameTick = renderTick

        val sizeFloat = sizePx.toSize()
        val center = Offset(sizeFloat.width * 0.5f, sizeFloat.height * 0.5f)
        val rawGlowOffset = if (pressLocalPos == Offset.Zero) Offset.Zero else pressLocalPos - center
        val lightVec = if (rawGlowOffset.getDistance() > 2f && pressed) {
            val d = rawGlowOffset.getDistance()
            Offset(rawGlowOffset.x / d, rawGlowOffset.y / d)
        } else {
            Offset(0.707f, -0.707f)
        }

        val animatedOptics = if (enableSwell && pressAmount > 0.01f) {
            optics.copy(
                refractionPx = optics.refractionPx * (1f + 0.35f * pressAmount),
                rimIntensity = (optics.rimIntensity + 0.20f * pressAmount).coerceAtMost(1f),
            )
        } else {
            optics
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderState != null && sizePx.width >= 2 && sizePx.height >= 2) {
            val radii = computeCornerRadiiPx(sizeFloat, effectiveRadiusPx)
            val effect = shaderState.buildRenderEffect(
                size = sizeFloat,
                cornerRadiiPx = radii,
                bevelPx = bevelPx,
                blurPx = blurPx,
                optics = animatedOptics,
                glowCenterPx = rawGlowOffset,
                glowRadiusPx = glowRadiusSpring.x,
                glowIntensity = glowSpring.x,
                lightDir = lightVec,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = effect }
                    .drawBackdropSlice(
                        backdrop = backdrop,
                        childCoords = coords,
                        fallbackColor = if (backdrop == null || !backdrop.isReady) {
                            animatedOptics.tintColor
                        } else {
                            tokens.stage
                        },
                    ),
            )
        } else {
            // API 26–32 faithful glass fallback (blur RenderEffect on 31–32 + Canvas specular rim & sheen)
            val blurEffect = remember(blurPx) { buildFallbackBlurEffect(blurPx) }
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = blurEffect }
                    .drawBackdropSlice(
                        backdrop = backdrop,
                        childCoords = coords,
                        fallbackColor = tokens.stage,
                    ),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawFallbackGlassOverlay(
                            optics = animatedOptics,
                            radiusPx = effectiveRadiusPx,
                            glowCenter = pressLocalPos,
                            glowRadius = glowRadiusSpring.x,
                            glowIntensity = glowSpring.x,
                        )
                    },
            )
        }

        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFallbackGlassOverlay(
    optics: GlassOptics,
    radiusPx: Float,
    glowCenter: Offset,
    glowRadius: Float,
    glowIntensity: Float,
) {
    val corner = CornerRadius(radiusPx, radiusPx)
    // Base tint fill
    drawRoundRect(
        color = optics.tintColor.copy(alpha = optics.tintAlpha),
        cornerRadius = corner,
    )
    // Top specular glass gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f * optics.lightStrength),
                Color.Transparent,
                Color.Black.copy(alpha = 0.06f * optics.lightStrength),
            ),
        ),
        cornerRadius = corner,
    )
    // Press glow ripple
    if (glowIntensity > 0.01f && glowRadius > 1f) {
        val c = if (glowCenter == Offset.Zero) Offset(size.width * 0.5f, size.height * 0.5f) else glowCenter
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.28f * glowIntensity).coerceIn(0f, 0.45f)),
                    Color.Transparent,
                ),
                center = c,
                radius = glowRadius,
            ),
            cornerRadius = corner,
        )
    }
    // Inner specular border
    if (optics.borderAlpha > 0.01f) {
        val strokePx = max(optics.borderWidthDp.dp.toPx(), 1f)
        drawRoundRect(
            color = optics.borderColor.copy(alpha = optics.borderAlpha),
            cornerRadius = corner,
            style = Stroke(width = strokePx),
        )
    }
}

/**
 * Frosted Liquid Glass card matching bilalgursen/liquid-glass `GlassCard`.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tintAlpha: Float? = null,
    blurDp: Float = 6f,
    cornerRadius: Dp = 24.dp,
    backdrop: GlassBackdropSource? = LocalStageBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val baseOptics = GlassPresets.card(tokens)
    val optics = baseOptics.copy(
        tintAlpha = tintAlpha ?: baseOptics.tintAlpha,
        blurDp = blurDp,
    )

    LiquidGlassSurface(
        modifier = modifier,
        optics = optics,
        cornerRadius = cornerRadius,
        backdrop = backdrop,
        enableSwell = false,
        enableGlow = onClick != null,
        enablePull = false,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.text) {
            Box(Modifier.padding(20.dp), content = content)
        }
    }
}

/**
 * Primary or clear Liquid Glass button matching bilalgursen/liquid-glass `GlassButton`.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    material: GlassMaterial = GlassMaterial.TINTED,
    tintColor: Color? = null,
    contentColor: Color? = null,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val effectiveTint = tintColor ?: tokens.accentSolid
    val optics = when (material) {
        GlassMaterial.CLEAR -> GlassPresets.clearButton(tokens)
        GlassMaterial.TINTED -> GlassPresets.tintedButton(effectiveTint, tokens)
    }
    val fg = contentColor ?: when (material) {
        GlassMaterial.CLEAR -> tokens.text
        GlassMaterial.TINTED -> Color.White
    }

    LiquidGlassSurface(
        modifier = modifier.defaultMinSize(minHeight = 52.dp),
        optics = optics,
        isPill = true,
        backdrop = LocalStageBackdrop.current,
        reduceMotion = reduceMotion,
        enableSwell = true,
        enableGlow = true,
        enablePull = true,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/**
 * Clear Liquid Glass secondary button matching bilalgursen/liquid-glass clear `GlassButton`.
 */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    contentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    GlassButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 46.dp),
        material = GlassMaterial.CLEAR,
        contentColor = contentColor,
        enabled = enabled,
        reduceMotion = reduceMotion,
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * Circular Liquid Glass icon button.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    LiquidGlassSurface(
        modifier = modifier.size(44.dp),
        optics = GlassPresets.clearButton(tokens).copy(shadowAlpha = 0.08f),
        isPill = true,
        backdrop = LocalStageBackdrop.current,
        reduceMotion = reduceMotion,
        enableSwell = true,
        enableGlow = true,
        enablePull = false,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.text) {
            Box(Modifier.align(Alignment.Center)) { content() }
        }
    }
}

/**
 * Liquid Glass pill chip (clear glass unselected, Apple-blue tinted glass selected).
 */
@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    label: @Composable () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val optics = if (selected) {
        GlassPresets.tintedButton(tokens.accentSolid, tokens).copy(shadowAlpha = 0.14f)
    } else {
        GlassPresets.clearButton(tokens).copy(
            tintAlpha = if (tokens.isDark) 0.35f else 0.55f,
            shadowAlpha = 0.05f,
        )
    }
    val fg = if (selected) Color.White else tokens.text

    LiquidGlassSurface(
        modifier = modifier.defaultMinSize(minHeight = 38.dp),
        optics = optics,
        isPill = true,
        backdrop = LocalStageBackdrop.current,
        reduceMotion = reduceMotion,
        enableSwell = true,
        enableGlow = true,
        enablePull = false,
        role = Role.Checkbox,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    label()
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass Action Button that refracts the live scrolling content behind it.
 */
@Composable
fun GlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    backdrop: GlassBackdropSource? = LocalStageBackdrop.current,
    content: @Composable () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    LiquidGlassSurface(
        modifier = modifier.size(60.dp),
        optics = GlassPresets.tintedButton(tokens.accentSolid, tokens).copy(
            tintAlpha = 0.88f,
            shadowAlpha = if (tokens.isDark) 0.34f else 0.18f,
        ),
        isPill = true,
        backdrop = backdrop,
        reduceMotion = reduceMotion,
        enableSwell = true,
        enableGlow = true,
        enablePull = true,
        role = Role.Button,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(Modifier.align(Alignment.Center)) { content() }
        }
    }
}

/**
 * Small Liquid Glass badge pill (e.g., queued alarm count, status pill).
 */
@Composable
fun GlassBadge(
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val bg = tintColor ?: tokens.accent
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.18f))
            .border(BorderStroke(0.75.dp, bg.copy(alpha = 0.45f)), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides bg) {
            ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = content,
                )
            }
        }
    }
}
