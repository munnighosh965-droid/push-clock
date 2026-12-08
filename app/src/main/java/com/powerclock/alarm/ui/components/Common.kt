package com.powerclock.alarm.ui.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerclock.alarm.domain.stats.WakeStats
import com.powerclock.alarm.ui.glass.GlassCard
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PowerCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        content()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(vertical = 8.dp),
    )
}

/** The in-app POWER CLOCK wordmark, led by the live logo clock. */
@Composable
fun Wordmark(
    modifier: Modifier = Modifier,
    big: Boolean = false,
    reduceMotion: Boolean = false,
) {
    val tokens = LocalGlassTokens.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        LogoMark(
            diameter = if (big) 40.dp else 28.dp,
            showSeconds = big,
            reduceMotion = reduceMotion,
            modifier = Modifier.padding(end = if (big) 12.dp else 8.dp),
        )
        Text(
            "POWER",
            style = if (big) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = 2.6.sp,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            " CLOCK",
            style = if (big) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.accent,
            letterSpacing = 2.6.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Animated ring used for countdowns and workout progress with liquid-glass specular sheen. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    ringSize: Dp = 180.dp,
    stroke: Dp = 12.dp,
    color: Color = LocalGlassTokens.current.accent,
    track: Color = LocalGlassTokens.current.track.copy(alpha = 0.55f),
    content: @Composable () -> Unit = {},
) {
    val tokens = LocalGlassTokens.current
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ringSize)) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(strokePx, cap = StrokeCap.Round),
            )
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(color, tokens.accentDeep.copy(alpha = 0.85f), color),
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Seven-day consistency dots; shape + letter make status color-independent. */
@Composable
fun WeekDots(results: List<WakeStats.DayResult>, modifier: Modifier = Modifier) {
    val tokens = LocalGlassTokens.current
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        results.forEach { r ->
            val color = when (r) {
                WakeStats.DayResult.SUCCESS -> tokens.success
                WakeStats.DayResult.EMERGENCY -> tokens.accent
                WakeStats.DayResult.MISSED -> tokens.destructive
                WakeStats.DayResult.NO_ALARM -> tokens.well
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (r == WakeStats.DayResult.NO_ALARM) {
                            tokens.well
                        } else {
                            color.copy(alpha = 0.18f)
                        },
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (r == WakeStats.DayResult.NO_ALARM) {
                            tokens.cardBorderColor.copy(alpha = 0.16f)
                        } else {
                            color.copy(alpha = 0.48f)
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when (r) {
                    WakeStats.DayResult.SUCCESS -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Completed",
                        tint = color,
                        modifier = Modifier.size(16.dp),
                    )
                    WakeStats.DayResult.MISSED -> Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Missed",
                        tint = color,
                        modifier = Modifier.size(15.dp),
                    )
                    else -> Text(
                        text = if (r == WakeStats.DayResult.EMERGENCY) "E" else "·",
                        color = if (r == WakeStats.DayResult.NO_ALARM) tokens.textMuted else color,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

/** Honors both the in-app reduced-motion setting and the system toggle. */
@Composable
fun rememberReducedMotion(userPreference: Boolean): Boolean {
    val context = LocalContext.current
    val systemReduced = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    return userPreference || systemReduced
}

/** Every clock reading in Power Clock is 12-hour with an AM/PM suffix. */
object TimeFormat {
    private val clockDigits = DateTimeFormatter.ofPattern("h:mm", Locale.US)
    private val meridiem = DateTimeFormatter.ofPattern("a", Locale.US)
    private val dateFull = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)
    private val dateShort = DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", Locale.US)

    fun clock(time: ZonedDateTime): String = "${clockDigits(time)} ${meridiem(time)}"
    fun fullDate(time: ZonedDateTime): String = dateFull.format(time)
    fun nextAlarm(time: ZonedDateTime): String = dateShort.format(time)

    /** Hours and minutes only, for displays that style AM/PM separately. */
    fun clockDigits(time: ZonedDateTime): String = clockDigits.format(time)

    fun meridiem(time: ZonedDateTime): String = meridiem.format(time)

    fun minutesAsClock(minutesOfDay: Int): String =
        hourMinute(minutesOfDay / 60, minutesOfDay % 60)

    /** Formats a wall-clock hour (0..23) and minute as e.g. "7:05 AM". */
    fun hourMinute(hour: Int, minute: Int): String {
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val suffix = if (hour < 12) "AM" else "PM"
        return "%d:%02d %s".format(hour12, minute, suffix)
    }

    fun countdown(from: ZonedDateTime, to: ZonedDateTime): String {
        val d = Duration.between(from, to)
        if (d.isNegative) return "now"
        val days = d.toDays()
        val hours = d.toHours() % 24
        val minutes = d.toMinutes() % 60 + 1
        return when {
            days > 0 -> "in ${days}d ${hours}h"
            hours > 0 -> "in ${hours}h ${minutes.coerceAtMost(59)}m"
            else -> "in ${minutes.coerceAtMost(59)}m"
        }
    }
}
