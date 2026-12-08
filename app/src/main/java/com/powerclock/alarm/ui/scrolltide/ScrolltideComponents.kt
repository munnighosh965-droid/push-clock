package com.powerclock.alarm.ui.scrolltide

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerclock.alarm.domain.model.Alarm
import com.powerclock.alarm.ui.components.TimeFormat
import com.powerclock.alarm.ui.glass.GlassCard
import com.powerclock.alarm.ui.glass.GlassIconButton
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import com.powerclock.alarm.ui.theme.HudTypography
import com.powerclock.alarm.ui.theme.InstrumentSerif
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Scrolltide's primary entrance curve (`cubic-bezier(0.16, 1, 0.3, 1)`). */
val ScrolltideRevealEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Scrolltide headline pairing a clean geometric sans display face with one
 * italic Instrument Serif accent word.
 */
@Composable
fun EditorialHeadline(
    prefix: String,
    italicWord: String,
    suffix: String = "",
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    italicColor: Color = LocalGlassTokens.current.accent,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    textAlign: TextAlign = TextAlign.Start,
) {
    val spoken = buildString {
        append(prefix)
        append(italicWord)
        append(suffix)
    }
    val annotated = buildAnnotatedString {
        append(prefix)
        withStyle(
            SpanStyle(
                fontFamily = InstrumentSerif,
                fontStyle = FontStyle.Italic,
                color = italicColor,
                fontSize = style.fontSize * 1.14f,
            ),
        ) {
            append(italicWord)
        }
        append(suffix)
    }
    Text(
        text = annotated,
        style = style,
        color = textColor,
        textAlign = textAlign,
        modifier = modifier.semantics { contentDescription = spoken },
    )
}

/**
 * Technical HUD readout badge (`patterns/type.md` & `house-style.md`):
 * crisp 6dp pill, monospace tabular figures, uppercase wide tracking, status dot.
 */
@Composable
fun HudTelemetryPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color = LocalGlassTokens.current.accent,
    active: Boolean = true,
) {
    val tokens = LocalGlassTokens.current
    val pillBg = if (tokens.isDark) {
        tokens.surface.copy(alpha = 0.85f)
    } else {
        tokens.frostCenter.copy(alpha = 0.90f)
    }
    val borderCol = if (active) {
        dotColor.copy(alpha = if (tokens.isDark) 0.48f else 0.36f)
    } else {
        tokens.cardBorderColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(pillBg)
            .border(0.85.dp, borderCol, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) dotColor else tokens.textMuted.copy(alpha = 0.55f))
                .clearAndSetSemantics {},
        )
        Text(
            text = text.uppercase(),
            style = HudTypography.eyebrow,
            color = if (active) tokens.text else tokens.textMuted,
            maxLines = 1,
        )
    }
}

/** Consistent mono eyebrow + title section heading used across redesigned tabs. */
@Composable
fun SectionEyebrowHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    trailingTag: String? = null,
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = HudTypography.eyebrow,
                color = tokens.accent,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (!trailingTag.isNullOrBlank()) {
            Text(
                text = trailingTag.uppercase(),
                style = HudTypography.readout,
                color = tokens.textMuted,
            )
        }
    }
}

/** Unified back header for secondary screens with Scrolltide eyebrow + editorial title. */
@Composable
fun SubpageHeader(
    eyebrow: String,
    headlinePrefix: String,
    headlineItalic: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = HudTypography.eyebrow,
                color = tokens.accent,
            )
            EditorialHeadline(
                prefix = headlinePrefix,
                italicWord = headlineItalic,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

/**
 * Scrolltide reveal container (`patterns/reveals.md`): slides up 20dp and fades in
 * using `cubic-bezier(0.16, 1, 0.3, 1)` once, and is an immediate pass-through under reduced motion.
 */
@Composable
fun ScrolltideRevealBox(
    reduceMotion: Boolean,
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (reduceMotion) {
        Box(modifier = modifier, content = content)
        return
    }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 620, easing = ScrolltideRevealEasing),
        label = "scrolltideReveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 20.dp.toPx()
        },
        content = content,
    )
}

/**
 * Layered parallax hero stage (`patterns/layers.md`): draws multi-plane sky glow,
 * orbital horizon rings, and foreground horizon apron behind the hero clock/headline.
 * Reads [scrollState.value] strictly inside graphics/draw scopes so scrolling triggers
 * zero tree recomposition.
 */
@Composable
fun ParallaxHeroStage(
    scrollState: ScrollState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val stageSpanPx = with(density) { 460.dp.toPx() }
    val ambientShift = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "heroHorizon")
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
            label = "horizonBreath",
        )
        v
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Multi-layer depth background that parts on vertical scroll (`layers.md`).
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .clearAndSetSemantics {},
        ) {
            val scrollPx = scrollState.value.toFloat()
            val p = if (reduceMotion) 0f else ScrolltideMath.heroStageProgress(scrollPx, stageSpanPx)
            val exit = ScrolltideMath.scrollRange(p, 0.45f, 1f)
            val w = size.width
            val h = size.height

            // Layer 1: Atmospheric sky/dawn glow (slowest parallax rate)
            val skyCenterY = h * (0.44f + ambientShift * 0.03f) - scrollPx * 0.08f
            val skyRadius = w * ScrolltideMath.lerp(0.72f, 0.92f, 1f - exit * 0.35f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.accent.copy(alpha = if (tokens.isDark) 0.20f else 0.14f),
                        tokens.accentDeep.copy(alpha = if (tokens.isDark) 0.07f else 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, skyCenterY),
                    radius = skyRadius,
                ),
                radius = skyRadius,
                center = Offset(w * 0.5f, skyCenterY),
            )

            // Layer 2: Precision orbital latitude arcs (medium parallax rate)
            val orbitCenter = Offset(w * 0.5f, h * 0.50f - scrollPx * 0.18f)
            val orbitScale = ScrolltideMath.lerp(1f, 1.18f, p)
            val baseOrbitR = w * 0.44f * orbitScale
            val strokeThin = 1.dp.toPx()
            drawCircle(
                color = tokens.accent.copy(alpha = (if (tokens.isDark) 0.22f else 0.18f) * (1f - exit * 0.7f)),
                radius = baseOrbitR,
                center = orbitCenter,
                style = Stroke(
                    width = strokeThin,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 8.dp.toPx()), 0f),
                ),
            )
            drawCircle(
                color = tokens.textMuted.copy(alpha = (if (tokens.isDark) 0.16f else 0.14f) * (1f - exit * 0.7f)),
                radius = baseOrbitR * 1.28f,
                center = orbitCenter,
                style = Stroke(width = 0.75.dp.toPx()),
            )

            // Cardinal reticle markers around the outer ring
            val outerR = baseOrbitR * 1.28f
            for (i in 0 until 4) {
                val angle = i * (PI / 2.0)
                val pt = Offset(
                    orbitCenter.x + (cos(angle) * outerR).toFloat(),
                    orbitCenter.y + (sin(angle) * outerR).toFloat(),
                )
                drawCircle(
                    color = tokens.accent.copy(alpha = 0.55f * (1f - exit)),
                    radius = 2.2.dp.toPx(),
                    center = pt,
                )
            }

            // Layer 3: Foreground horizon arc parting upward on scroll (fastest exit multiplier)
            val horizonY = h * 0.90f - scrollPx * 0.34f
            val arcRectWidth = w * 1.35f
            val arcRectHeight = h * 0.36f
            drawArc(
                color = tokens.accent.copy(alpha = (if (tokens.isDark) 0.26f else 0.18f) * (1f - exit * 0.8f)),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset((w - arcRectWidth) * 0.5f, horizonY),
                size = androidx.compose.ui.geometry.Size(arcRectWidth, arcRectHeight),
                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Foreground Hero Content
        content()
    }
}

/**
 * Scrolltide self-drawing wake trajectory (`patterns/drawn.md`):
 * four cubic Bezier stages (`DUSK -> SLEEP -> DAWN -> WIN`) ink themselves smoothly
 * as the card enters view, complete with a glowing rider beacon and live tabular telemetry.
 */
@Composable
fun DrawnWakeTrajectoryCard(
    scrollState: ScrollState,
    nextAlarm: Alarm?,
    nextTrigger: ZonedDateTime?,
    powerScore: Int,
    streakDays: Int,
    onTimePct: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val viewportHeightPx = with(density) { config.screenHeightDp.dp.toPx() }
    var contentTopY by remember { mutableFloatStateOf(viewportHeightPx * 0.72f) }

    val fullPath = remember { Path() }
    val drawnPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                // Root top + current scroll yields the invariant vertical position inside the scroll container.
                contentTopY = coords.boundsInRoot().top + scrollState.value.toFloat()
            },
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WAKE TRAJECTORY // NIGHT TO DAWN",
                        style = HudTypography.eyebrow,
                        color = tokens.accent,
                    )
                    Spacer(Modifier.height(2.dp))
                    EditorialHeadline(
                        prefix = "Four beats, ",
                        italicWord = "one",
                        suffix = " rise",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                HudTelemetryPill(
                    text = if (nextTrigger != null) "LOCKED" else "IDLE",
                    active = nextTrigger != null,
                    dotColor = if (nextTrigger != null) tokens.success else tokens.textMuted,
                )
            }

            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .semantics {
                        contentDescription =
                            "Wake trajectory chart showing streak $streakDays days and Power Score $powerScore"
                    },
            ) {
                val p = if (reduceMotion) {
                    1f
                } else {
                    ScrolltideMath.drawnPathProgress(
                        contentTopY = contentTopY,
                        scrollPx = scrollState.value.toFloat(),
                        viewportHeightPx = viewportHeightPx,
                        minProgress = 0.28f,
                    )
                }

                val padX = 16.dp.toPx()
                val padTop = 18.dp.toPx()
                val padBottom = 22.dp.toPx()
                val w = (size.width - padX * 2f).coerceAtLeast(1f)
                val h = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val p0 = Offset(padX, padTop + h * 0.72f)
                val p1 = Offset(padX + w * 0.34f, padTop + h * 0.96f)
                val p2 = Offset(padX + w * 0.68f, padTop + h * 0.36f)
                val p3 = Offset(padX + w, padTop + h * 0.12f)

                fullPath.reset()
                fullPath.moveTo(p0.x, p0.y)
                fullPath.cubicTo(
                    padX + w * 0.14f, padTop + h * 0.92f,
                    padX + w * 0.22f, padTop + h * 0.98f,
                    p1.x, p1.y,
                )
                fullPath.cubicTo(
                    padX + w * 0.48f, padTop + h * 0.92f,
                    padX + w * 0.54f, padTop + h * 0.56f,
                    p2.x, p2.y,
                )
                fullPath.cubicTo(
                    padX + w * 0.80f, padTop + h * 0.22f,
                    padX + w * 0.88f, padTop + h * 0.10f,
                    p3.x, p3.y,
                )

                // Dashed ghost of the full flight path underneath
                drawPath(
                    path = fullPath,
                    color = tokens.textMuted.copy(alpha = 0.26f),
                    style = Stroke(
                        width = 1.75.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()), 0f),
                    ),
                )

                // Milestone nodes
                val milestones = listOf(p0, p1, p2, p3)
                milestones.forEachIndexed { idx, pt ->
                    val threshold = idx / 3f
                    val reached = p >= threshold
                    drawCircle(
                        color = if (reached) tokens.accent else tokens.track,
                        radius = 3.5.dp.toPx(),
                        center = pt,
                    )
                }

                // Active drawn trajectory segment + rider beacon
                pathMeasure.setPath(fullPath, false)
                val totalLen = pathMeasure.length
                val drawLen = (totalLen * p).coerceIn(0f, totalLen)
                drawnPath.reset()
                if (drawLen > 0.5f && pathMeasure.getSegment(0f, drawLen, drawnPath, true)) {
                    drawPath(
                        path = drawnPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(tokens.accentDeep, tokens.accent),
                        ),
                        style = Stroke(width = 2.75.dp.toPx(), cap = StrokeCap.Round),
                    )
                    val tip = pathMeasure.getPosition(drawLen)
                    drawCircle(
                        color = tokens.accent.copy(alpha = 0.28f),
                        radius = 11.dp.toPx(),
                        center = tip,
                    )
                    drawCircle(
                        color = tokens.accent,
                        radius = 4.5.dp.toPx(),
                        center = tip,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = tip,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("DUSK", "REST", "MISSION", "LOCKED").forEach { stage ->
                    Text(
                        text = stage,
                        style = HudTypography.eyebrow,
                        color = tokens.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TrajectoryStatCell(
                    label = "POWER SCORE",
                    value = powerScore.toString().padStart(2, '0'),
                    modifier = Modifier.weight(1f),
                )
                TrajectoryStatCell(
                    label = "STREAK",
                    value = "${streakDays}D",
                    modifier = Modifier.weight(1f),
                )
                TrajectoryStatCell(
                    label = "ON-TIME",
                    value = "$onTimePct%",
                    modifier = Modifier.weight(1f),
                )
            }

            if (nextAlarm != null && nextTrigger != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "TARGET // ${TimeFormat.nextAlarm(nextTrigger)}",
                    style = HudTypography.readout,
                    color = tokens.textMuted,
                )
            }
        }
    }
}

@Composable
private fun TrajectoryStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.well)
            .border(0.75.dp, tokens.cardBorderColor.copy(alpha = tokens.cardBorderAlpha * 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = HudTypography.eyebrow.copy(fontSize = 10.sp),
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = HudTypography.metric,
            color = tokens.accent,
        )
    }
}

data class MissionSpotlight(
    val code: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

private val DEFAULT_MISSION_SPOTLIGHTS = listOf(
    MissionSpotlight("01 // POSE", "Squats", "On-device pose detection counts real depth reps.", Icons.Filled.DirectionsRun),
    MissionSpotlight("02 // POSE", "Push-ups", "Full-range push-ups tracked locally by CameraX.", Icons.Filled.FitnessCenter),
    MissionSpotlight("03 // BRAIN", "Math Sprint", "Multi-step arithmetic that wakes prefrontal focus.", Icons.Filled.Calculate),
    MissionSpotlight("04 // BRAIN", "Memory Grid", "Recall & tap the spatial pattern before timeout.", Icons.Filled.GridView),
    MissionSpotlight("05 // MOVE", "QR Beacon", "Walk to another room and scan your printed card.", Icons.Filled.QrCodeScanner),
    MissionSpotlight("06 // FOCUS", "Typing Drill", "Transcribe a sharp morning phrase accurately.", Icons.Filled.Keyboard),
    MissionSpotlight("07 // QUICK", "Shake Wake", "High-frequency motion check for travel mornings.", Icons.Filled.Vibration),
)

/**
 * Sideways snapping showcase reel (`patterns/reel.md`) where the frame closest to horizontal
 * viewport center remains at full focus while off-center items scale/dim softly.
 */
@Composable
fun MissionShowcaseReel(
    onPickMission: () -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    val listState = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowHeader(
            eyebrow = "WAKE PROTOCOLS",
            title = "Pick your morning mission",
            trailingTag = "SWIPE REEL",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(
            state = listState,
            flingBehavior = snapBehavior,
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(DEFAULT_MISSION_SPOTLIGHTS, key = { _, item -> item.title }) { index, item ->
                GlassCard(
                    onClick = onPickMission,
                    modifier = Modifier
                        .width(228.dp)
                        .graphicsLayer {
                            if (reduceMotion) return@graphicsLayer
                            val layoutInfo = listState.layoutInfo
                            val viewportCenter =
                                (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) * 0.5f
                            val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            if (info != null) {
                                val itemCenter = info.offset + info.size * 0.5f
                                val focus = ScrolltideMath.reelFocusWeight(
                                    distanceFromCenterPx = itemCenter - viewportCenter,
                                    halfViewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset)
                                        .coerceAtLeast(1) * 0.5f,
                                )
                                val s = ScrolltideMath.lerp(0.95f, 1.0f, focus)
                                scaleX = s
                                scaleY = s
                                alpha = ScrolltideMath.lerp(0.72f, 1f, focus)
                            }
                        },
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.code,
                                style = HudTypography.eyebrow,
                                color = tokens.accent,
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted,
                            minLines = 2,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Configure alarm",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accent,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
