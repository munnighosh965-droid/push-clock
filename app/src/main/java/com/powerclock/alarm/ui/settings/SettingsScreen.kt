package com.powerclock.alarm.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.powerclock.alarm.BuildConfig
import com.powerclock.alarm.alarmengine.AlarmScheduler
import com.powerclock.alarm.data.prefs.SettingsRepository
import com.powerclock.alarm.data.prefs.ThemeMode
import com.powerclock.alarm.data.prefs.UserSettings
import com.powerclock.alarm.ui.components.PowerCard
import com.powerclock.alarm.ui.components.rememberReducedMotion
import com.powerclock.alarm.ui.editor.ToggleRow
import com.powerclock.alarm.ui.glass.GlassButton
import com.powerclock.alarm.ui.glass.GlassFilterChip
import com.powerclock.alarm.ui.glass.GlassOutlinedButton
import com.powerclock.alarm.ui.glass.GlassSlider
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import com.powerclock.alarm.ui.onboarding.TimeSliderRow
import com.powerclock.alarm.ui.scrolltide.EditorialHeadline
import com.powerclock.alarm.ui.scrolltide.HudTelemetryPill
import com.powerclock.alarm.ui.scrolltide.SectionEyebrowHeader
import com.powerclock.alarm.ui.theme.HudTypography
import com.powerclock.alarm.widget.PowerClockIconWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduler: AlarmScheduler,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
            scheduler.rescheduleBedtimeReminder()
        }
    }
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenReliability: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenEarlyRise: () -> Unit,
    onOpenQrCard: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reduceMotion = rememberReducedMotion(settings.reduceMotion)
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("PREFERENCES", style = HudTypography.eyebrow, color = tokens.accent)
                EditorialHeadline(
                    prefix = "Control ",
                    italicWord = "center",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            HudTelemetryPill(text = "v${BuildConfig.VERSION_NAME}", active = true)
        }
        Spacer(Modifier.height(14.dp))

        SectionEyebrowHeader(eyebrow = "01 // IDENTITY", title = "Profile")
        PowerCard(Modifier.fillMaxWidth()) {
            Column {
                OutlinedTextField(
                    value = settings.name,
                    onValueChange = { v -> viewModel.update { it.copy(name = v.take(40)) } },
                    label = { Text("Name / nickname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                TimeSliderRow(
                    label = "Bedtime goal",
                    minutes = settings.bedtimeMinutes,
                    onChange = { m -> viewModel.update { it.copy(bedtimeMinutes = m) } },
                )
                ToggleRow("Bedtime reminder notification", settings.bedtimeReminderEnabled) { v ->
                    viewModel.update { it.copy(bedtimeReminderEnabled = v) }
                }
                ToggleRow("Exercise isn't safe for me right now", settings.cannotExercise) { v ->
                    viewModel.update { it.copy(cannotExercise = v) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionEyebrowHeader(eyebrow = "02 // LAUNCHER WIDGET", title = "Home screen")
        PowerCard(Modifier.fillMaxWidth()) {
            Column {
                Text("Live clock on your home screen", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Adds an icon-sized Power Clock dial whose hands really move. Android only lets " +
                        "the preinstalled clock app animate its launcher icon, so this is how Power " +
                        "Clock puts a working clock among your icons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                var pinMessage by remember { mutableStateOf<String?>(null) }
                GlassButton(
                    onClick = {
                        pinMessage = if (PowerClockIconWidgetProvider.requestPin(context)) {
                            null
                        } else {
                            "Your launcher can't add it directly. Long-press the home screen, " +
                                "choose Widgets, and pick \"Power Clock icon\"."
                        }
                    },
                    reduceMotion = reduceMotion,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add the live clock icon") }
                pinMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionEyebrowHeader(eyebrow = "03 // STAGE & OPTICS", title = "Appearance & motion")
        PowerCard(Modifier.fillMaxWidth()) {
            Column {
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        GlassFilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.update { it.copy(themeMode = mode) } },
                            reduceMotion = reduceMotion,
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.DARK -> "Dark"
                                        ThemeMode.LIGHT -> "Light"
                                    },
                                )
                            },
                        )
                    }
                }
                Text(
                    "System follows Android's night mode, so evenings default to dark.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ToggleRow("Reduce motion (fewer animations)", settings.reduceMotion) { v ->
                    viewModel.update { it.copy(reduceMotion = v) }
                }
                ToggleRow("Haptic feedback", settings.hapticsEnabled) { v ->
                    viewModel.update { it.copy(hapticsEnabled = v) }
                }
                ToggleRow("Spoken rep counting (workouts)", settings.spokenCues) { v ->
                    viewModel.update { it.copy(spokenCues = v) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionEyebrowHeader(eyebrow = "04 // FAILSAFE", title = "Alarm behaviour")
        PowerCard(Modifier.fillMaxWidth()) {
            Column {
                ToggleRow(
                    "Allow Heavy Sleeper mode to raise alarm volume (restored afterwards)",
                    settings.allowVolumeOverride,
                ) { v -> viewModel.update { it.copy(allowVolumeOverride = v) } }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Safety auto-silence after ${settings.autoSilenceMinutes} minutes",
                    style = MaterialTheme.typography.titleSmall,
                )
                GlassSlider(
                    value = settings.autoSilenceMinutes.toFloat(),
                    onValueChange = { v ->
                        viewModel.update { it.copy(autoSilenceMinutes = v.toInt().coerceIn(5, 30)) }
                    },
                    valueRange = 5f..30f,
                    steps = 24,
                    reduceMotion = reduceMotion,
                )
                Text(
                    "If a mission is never finished, the alarm stops itself and is recorded as missed — no endless ringing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionEyebrowHeader(eyebrow = "05 // DIAGNOSTICS", title = "More")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassOutlinedButton(onClick = onOpenReliability, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth()) {
                Text("Alarm Reliability Check")
            }
            GlassOutlinedButton(onClick = onOpenEarlyRise, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth()) {
                Text("Early Rise Plan")
            }
            GlassOutlinedButton(onClick = onOpenQrCard, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth()) {
                Text("Power Clock QR card")
            }
            GlassOutlinedButton(onClick = onOpenPrivacy, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth()) {
                Text("Privacy & local data")
            }
            GlassOutlinedButton(onClick = onOpenAbout, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth()) {
                Text("About & open-source licenses")
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(104.dp))
    }
}
