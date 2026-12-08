package com.powerclock.alarm.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.powerclock.alarm.alarmengine.AlarmScheduler
import com.powerclock.alarm.data.prefs.SettingsRepository
import com.powerclock.alarm.data.prefs.UserSettings
import com.powerclock.alarm.data.repo.AlarmRepository
import com.powerclock.alarm.data.repo.HistoryRepository
import com.powerclock.alarm.domain.model.Alarm
import com.powerclock.alarm.domain.scheduling.NextOccurrenceCalculator
import com.powerclock.alarm.domain.stats.WakeStats
import com.powerclock.alarm.ui.components.AnimatedClockText
import com.powerclock.alarm.ui.components.HeroClock
import com.powerclock.alarm.ui.components.PowerCard
import com.powerclock.alarm.ui.components.TimeFormat
import com.powerclock.alarm.ui.components.WeekDots
import com.powerclock.alarm.ui.components.Wordmark
import com.powerclock.alarm.ui.components.rememberReducedMotion
import com.powerclock.alarm.ui.glass.GlassButton
import com.powerclock.alarm.ui.glass.GlassSwitch
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import com.powerclock.alarm.ui.scrolltide.DrawnWakeTrajectoryCard
import com.powerclock.alarm.ui.scrolltide.EditorialHeadline
import com.powerclock.alarm.ui.scrolltide.HudTelemetryPill
import com.powerclock.alarm.ui.scrolltide.MissionShowcaseReel
import com.powerclock.alarm.ui.scrolltide.ParallaxHeroStage
import com.powerclock.alarm.ui.scrolltide.ScrolltideRevealBox
import com.powerclock.alarm.ui.scrolltide.SectionEyebrowHeader
import com.powerclock.alarm.ui.theme.HudTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

data class HomeUiState(
    val settings: UserSettings = UserSettings(),
    val alarms: List<Alarm> = emptyList(),
    val nextAlarm: Alarm? = null,
    val nextTrigger: ZonedDateTime? = null,
    val stats: WakeStats = WakeStats.EMPTY,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    alarmRepository: AlarmRepository,
    historyRepository: HistoryRepository,
    private val scheduler: AlarmScheduler,
    private val alarmRepo: AlarmRepository,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        settingsRepository.settings,
        alarmRepository.observeAll(),
        historyRepository.observeAll(),
    ) { settings, alarms, events ->
        val now = ZonedDateTime.now()
        val next = alarms
            .filter { it.enabled }
            .mapNotNull { alarm -> NextOccurrenceCalculator.nextTrigger(alarm, now)?.let { alarm to it } }
            .minByOrNull { it.second }
        HomeUiState(
            settings = settings,
            alarms = alarms,
            nextAlarm = next?.first,
            nextTrigger = next?.second,
            stats = WakeStats.compute(events, ZoneId.systemDefault(), LocalDate.now()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun toggleAlarm(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            val updated = alarmRepo.setEnabled(alarm.id, enabled)
            if (updated != null) {
                if (enabled) scheduler.schedule(updated) else scheduler.cancel(updated.id)
            }
        }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onCreateAlarm: () -> Unit,
    onOpenAlarms: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(1000)
        }
    }
    val reduceMotion = rememberReducedMotion(state.settings.reduceMotion)
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    val scrollJumpPx = with(density) { 420.dp.roundToPx() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val greetingName = state.settings.name.ifBlank { "there" }
    val greeting = when (now.hour) {
        in 5..11 -> "GOOD MORNING"
        in 12..17 -> "GOOD AFTERNOON"
        in 18..22 -> "GOOD EVENING"
        else -> "REST WELL"
    }
    val next = state.nextAlarm
    val trigger = state.nextTrigger

    Column(
        modifier = modifier.verticalScroll(scrollState),
    ) {
        // Above-the-fold Scrolltide Parallax Hero Stage (parts horizon rings on scroll)
        ParallaxHeroStage(
            scrollState = scrollState,
            reduceMotion = reduceMotion,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Wordmark(
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    HudTelemetryPill(
                        text = if (next != null && trigger != null) {
                            "ARMED · ${TimeFormat.hourMinute(next.hour, next.minute)}"
                        } else {
                            "STANDBY"
                        },
                        active = trigger != null,
                        dotColor = if (trigger != null) tokens.success else tokens.accent,
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "$greeting, ${greetingName.uppercase()}",
                    style = HudTypography.eyebrow,
                    color = tokens.textMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                EditorialHeadline(
                    prefix = "Wake. Move. ",
                    italicWord = "Win.",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(10.dp))
                HeroClock(
                    now = now,
                    reduceMotion = reduceMotion,
                    diameter = 184.dp,
                )
                Spacer(Modifier.height(8.dp))
                AnimatedClockText(time = now, reduceMotion = reduceMotion)
                Text(
                    text = TimeFormat.fullDate(now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                )

                Spacer(Modifier.height(16.dp))
                GlassButton(
                    onClick = onCreateAlarm,
                    reduceMotion = reduceMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 56.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Set alarm", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        scope.launch {
                            scrollState.animateScrollTo(scrollState.value + scrollJumpPx)
                        }
                    },
                ) {
                    Text(
                        text = "SCROLL FOR TRAJECTORY & MISSIONS",
                        style = HudTypography.eyebrow,
                        color = tokens.textMuted,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Scroll down",
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Card 1: Next Alarm telemetry + quick toggle
        ScrolltideRevealBox(
            reduceMotion = reduceMotion,
            delayMillis = 120,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            PowerCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = if (state.alarms.isNotEmpty()) onOpenAlarms else onCreateAlarm,
            ) {
                Column {
                    if (next != null && trigger != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "NEXT ALARM // ${TimeFormat.countdown(now, trigger).uppercase()}",
                                style = HudTypography.eyebrow,
                                color = tokens.accent,
                            )
                            HudTelemetryPill(
                                text = TimeFormat.hourMinute(next.hour, next.minute),
                                active = next.enabled,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = TimeFormat.nextAlarm(trigger),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                val missions = next.missions
                                Text(
                                    text = if (missions.isEmpty()) {
                                        "Mission: Squats (added automatically)"
                                    } else {
                                        "Mission: " + missions.joinToString(" → ") { missionShortName(it.type.name) }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textMuted,
                                )
                                if (next.label.isNotBlank()) {
                                    Text(
                                        text = next.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.accentDeep,
                                    )
                                }
                            }
                            GlassSwitch(
                                checked = next.enabled,
                                onCheckedChange = { viewModel.toggleAlarm(next, it) },
                                reduceMotion = reduceMotion,
                                modifier = Modifier.semantics {
                                    contentDescription = "Quick toggle for next alarm"
                                },
                            )
                        }
                    } else {
                        Text("NEXT DISPATCH // UNSET", style = HudTypography.eyebrow, color = tokens.accent)
                        Spacer(Modifier.height(4.dp))
                        Text("No alarms scheduled", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Set your first Power Clock alarm and win tomorrow morning.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textMuted,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Card 2: Scrolltide Self-Drawing Wake Trajectory Path + Telemetry Metrics
        ScrolltideRevealBox(
            reduceMotion = reduceMotion,
            delayMillis = 180,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            DrawnWakeTrajectoryCard(
                scrollState = scrollState,
                nextAlarm = next,
                nextTrigger = trigger,
                powerScore = state.stats.powerScore,
                streakDays = state.stats.currentStreak,
                onTimePct = (state.stats.onTimeRate30d * 100).toInt(),
                reduceMotion = reduceMotion,
            )
        }

        Spacer(Modifier.height(16.dp))

        // Card 3: Last 7 Days Habit Signal
        ScrolltideRevealBox(
            reduceMotion = reduceMotion,
            delayMillis = 220,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            PowerCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionEyebrowHeader(
                        eyebrow = "CONSISTENCY SIGNAL",
                        title = "Last 7 days",
                        trailingTag = "${state.stats.wakes7d} WAKES",
                    )
                    Spacer(Modifier.height(10.dp))
                    WeekDots(state.stats.last7Days)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Section 4: Sideways Snapping Wake Mission Showcase Reel
        ScrolltideRevealBox(
            reduceMotion = reduceMotion,
            delayMillis = 260,
        ) {
            MissionShowcaseReel(
                onPickMission = onCreateAlarm,
                reduceMotion = reduceMotion,
            )
        }

        if (state.settings.bedtimeReminderEnabled) {
            Spacer(Modifier.height(16.dp))
            ScrolltideRevealBox(
                reduceMotion = reduceMotion,
                delayMillis = 300,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                PowerCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = "BEDTIME WINDOW",
                            style = HudTypography.eyebrow,
                            color = tokens.accent,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Bedtime reminder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tonight at ${TimeFormat.minutesAsClock(state.settings.bedtimeMinutes)} — winding down early makes the mission easier.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textMuted,
                        )
                    }
                }
            }
        }

        if (state.alarms.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            BoxWithClickableFooter(
                count = state.alarms.size,
                onOpenAlarms = onOpenAlarms,
            )
        }

        Spacer(Modifier.navigationBarsPadding().height(112.dp))
    }
}

@Composable
private fun BoxWithClickableFooter(
    count: Int,
    onOpenAlarms: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable(onClick = onOpenAlarms),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onOpenAlarms) {
            Text(
                text = "See all $count alarms",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

internal fun missionShortName(name: String): String = when (name) {
    "PUSH_UPS" -> "Push-ups"
    "KNEE_PUSH_UPS" -> "Knee push-ups"
    "SQUATS" -> "Squats"
    "JUMPING_JACKS" -> "Jumping jacks"
    "MATH" -> "Math"
    "MEMORY" -> "Memory"
    "TYPING" -> "Typing"
    "QR_SCAN" -> "QR scan"
    "SHAKE" -> "Shake"
    else -> name
}
