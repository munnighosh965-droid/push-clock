package com.powerclock.alarm.ui.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.powerclock.alarm.alarmengine.AlarmScheduler
import com.powerclock.alarm.data.prefs.FitnessLevel
import com.powerclock.alarm.data.prefs.SettingsRepository
import com.powerclock.alarm.data.prefs.SleeperType
import com.powerclock.alarm.data.prefs.UserSettings
import com.powerclock.alarm.domain.model.MissionType
import com.powerclock.alarm.ui.components.PowerCard
import com.powerclock.alarm.ui.components.TimeFormat
import com.powerclock.alarm.ui.components.Wordmark
import com.powerclock.alarm.ui.editor.WeekdaySelector
import com.powerclock.alarm.ui.glass.GlassButton
import com.powerclock.alarm.ui.glass.GlassFilterChip
import com.powerclock.alarm.ui.glass.GlassOutlinedButton
import com.powerclock.alarm.ui.glass.GlassSlider
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import com.powerclock.alarm.ui.home.missionShortName
import com.powerclock.alarm.ui.scrolltide.EditorialHeadline
import com.powerclock.alarm.ui.scrolltide.HudTelemetryPill
import com.powerclock.alarm.ui.theme.HudTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduler: AlarmScheduler,
) : ViewModel() {

    private val _draft = MutableStateFlow(UserSettings())
    val draft: StateFlow<UserSettings> = _draft.asStateFlow()

    fun update(transform: (UserSettings) -> UserSettings) {
        _draft.value = transform(_draft.value)
    }

    fun complete(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.update { _draft.value.copy(onboardingComplete = true) }
            scheduler.rescheduleBedtimeReminder()
            onDone()
        }
    }

    fun exactAlarmAllowed(): Boolean = scheduler.canScheduleExactAlarms()
}

private const val PAGE_COUNT = 7

@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val tokens = LocalGlassTokens.current
    var pageIndex by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableIntStateOf(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "STEP ${String.format("%02d", pageIndex + 1)} // ${String.format("%02d", PAGE_COUNT)}",
                style = HudTypography.eyebrow,
                color = tokens.accent,
            )
            HudTelemetryPill(text = "SETUP", active = true)
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (pageIndex + 1f) / PAGE_COUNT },
            color = tokens.accent,
            trackColor = tokens.track,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
        Spacer(Modifier.height(20.dp))

        when (pageIndex) {
            0 -> WelcomeHeroPage()
            1 -> NamePage(draft, viewModel::update)
            2 -> SchedulePage(draft, viewModel::update)
            3 -> SleepProfilePage(draft, viewModel::update)
            4 -> SafetyPage(draft, viewModel::update)
            5 -> MissionPrefsPage(draft, viewModel::update)
            6 -> PermissionsPage(viewModel)
        }

        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            if (pageIndex > 0) {
                GlassOutlinedButton(
                    onClick = { pageIndex-- },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 56.dp),
                ) { Text("Back") }
            }
            GlassButton(
                onClick = {
                    if (pageIndex < PAGE_COUNT - 1) pageIndex++ else viewModel.complete(onDone)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 56.dp),
            ) { Text(if (pageIndex < PAGE_COUNT - 1) "Continue" else "Let's go") }
        }
    }
}

@Composable
private fun WelcomeHeroPage() {
    val tokens = LocalGlassTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.52f)
                val maxR = size.minDimension * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = maxR * 1.4f,
                    ),
                    radius = maxR * 1.4f,
                    center = c,
                )
                drawCircle(
                    color = tokens.accent.copy(alpha = 0.34f),
                    radius = maxR,
                    center = c,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f),
                    ),
                )
                drawArc(
                    color = tokens.accent,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(c.x - maxR * 0.68f, c.y - maxR * 0.68f),
                    size = androidx.compose.ui.geometry.Size(maxR * 1.36f, maxR * 1.36f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Wordmark(big = true)
        }

        HudTelemetryPill(
            text = "OFFLINE · ZERO ADS · PRIVATE",
            active = true,
            dotColor = tokens.success,
        )
        Spacer(Modifier.height(14.dp))
        EditorialHeadline(
            prefix = "Wake up & ",
            italicWord = "win",
            suffix = " tomorrow.",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Power Clock rings until you complete a wake-up mission — squats, math sprints, memory grids, or scanning a QR card across the room.",
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))

        PowerCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HeroFeatureRow(
                    icon = Icons.Filled.DirectionsRun,
                    title = "Movement verified on-device",
                    detail = "CameraX & MediaPipe count real reps privately.",
                )
                HeroFeatureRow(
                    icon = Icons.Filled.Bolt,
                    title = "Non-skippable morning protocols",
                    detail = "Stack workouts, math drills, or room QR cards.",
                )
                HeroFeatureRow(
                    icon = Icons.Filled.Lock,
                    title = "Zero cloud, zero accounts",
                    detail = "No internet permission in the manifest at all.",
                )
            }
        }
    }
}

@Composable
private fun HeroFeatureRow(
    icon: ImageVector,
    title: String,
    detail: String,
) {
    val tokens = LocalGlassTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.accent.copy(alpha = 0.14f))
                .border(0.75.dp, tokens.accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
        }
    }
}

@Composable
private fun NamePage(draft: UserSettings, update: ((UserSettings) -> UserSettings) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column {
        EditorialHeadline(
            prefix = "What should we ",
            italicWord = "call",
            suffix = " you?",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Just for friendly greetings — it never leaves this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(16.dp))
        PowerCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { v -> update { it.copy(name = v.take(40)) } },
                placeholder = { Text("Name or nickname") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SchedulePage(draft: UserSettings, update: ((UserSettings) -> UserSettings) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column {
        EditorialHeadline(
            prefix = "Your ",
            italicWord = "morning",
            suffix = " target",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))

        PowerCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                TimeSliderRow(
                    label = "I usually wake at",
                    minutes = draft.usualWakeMinutes,
                    onChange = { m -> update { it.copy(usualWakeMinutes = m) } },
                )
                Spacer(Modifier.height(8.dp))
                TimeSliderRow(
                    label = "I want to wake at",
                    minutes = draft.targetWakeMinutes,
                    onChange = { m -> update { it.copy(targetWakeMinutes = m) } },
                )
                Spacer(Modifier.height(8.dp))
                TimeSliderRow(
                    label = "Bedtime goal",
                    minutes = draft.bedtimeMinutes,
                    onChange = { m -> update { it.copy(bedtimeMinutes = m) } },
                )
                Spacer(Modifier.height(10.dp))
                Text("WORK OR SCHOOL DAYS", style = HudTypography.eyebrow, color = tokens.accent)
                Spacer(Modifier.height(6.dp))
                WeekdaySelector(
                    mask = draft.workDaysMask,
                    onMaskChange = { mask -> update { it.copy(workDaysMask = mask) } },
                )
            }
        }
    }
}

@Composable
internal fun TimeSliderRow(label: String, minutes: Int, onChange: (Int) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = TimeFormat.minutesAsClock(minutes),
                style = HudTypography.readout,
                color = tokens.accent,
            )
        }
        GlassSlider(
            value = minutes.toFloat(),
            onValueChange = { onChange((it.toInt() / 5) * 5) },
            valueRange = 0f..(24f * 60f - 5f),
        )
    }
}

@Composable
private fun SleepProfilePage(draft: UserSettings, update: ((UserSettings) -> UserSettings) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column {
        EditorialHeadline(
            prefix = "How do you ",
            italicWord = "sleep?",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))

        PowerCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Typical snoozes per morning", style = MaterialTheme.typography.titleSmall)
                    Text("${draft.typicalSnoozes}", style = HudTypography.readout, color = tokens.accent)
                }
                GlassSlider(
                    value = draft.typicalSnoozes.toFloat(),
                    onValueChange = { v -> update { it.copy(typicalSnoozes = v.toInt().coerceIn(0, 10)) } },
                    valueRange = 0f..10f,
                    steps = 9,
                )
                Spacer(Modifier.height(10.dp))

                Text("SLEEPER TYPE", style = HudTypography.eyebrow, color = tokens.accent)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleeperType.entries.forEach { type ->
                        GlassFilterChip(
                            selected = draft.sleeperType == type,
                            onClick = { update { it.copy(sleeperType = type) } },
                            label = { Text(type.name.lowercase().replaceFirstChar(Char::uppercase)) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Preferred sound intensity", style = MaterialTheme.typography.titleSmall)
                    Text("${draft.soundIntensity}%", style = HudTypography.readout, color = tokens.accent)
                }
                GlassSlider(
                    value = draft.soundIntensity.toFloat(),
                    onValueChange = { v -> update { it.copy(soundIntensity = v.toInt().coerceIn(20, 100)) } },
                    valueRange = 20f..100f,
                )
                Spacer(Modifier.height(10.dp))

                Text("GRADUAL EARLY-WAKE PROGRAM", style = HudTypography.eyebrow, color = tokens.accent)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassFilterChip(
                        selected = draft.earlyRiseEnabled,
                        onClick = { update { it.copy(earlyRiseEnabled = true) } },
                        label = { Text("Yes, ease me earlier") },
                    )
                    GlassFilterChip(
                        selected = !draft.earlyRiseEnabled,
                        onClick = { update { it.copy(earlyRiseEnabled = false) } },
                        label = { Text("Not now") },
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyPage(draft: UserSettings, update: ((UserSettings) -> UserSettings) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column {
        EditorialHeadline(
            prefix = "Your ",
            italicWord = "safety",
            suffix = " first",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Is there any reason to avoid exercise right now — an injury, limited mobility, pregnancy-related guidance, dizziness, or anything else? We don't need details.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(16.dp))
        PowerCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassFilterChip(
                        selected = draft.cannotExercise,
                        onClick = { update { it.copy(cannotExercise = true) } },
                        label = { Text("Yes — skip workouts") },
                    )
                    GlassFilterChip(
                        selected = !draft.cannotExercise,
                        onClick = { update { it.copy(cannotExercise = false) } },
                        label = { Text("No — workouts are fine") },
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("FITNESS COMFORT LEVEL", style = HudTypography.eyebrow, color = tokens.accent)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FitnessLevel.entries.forEach { level ->
                        GlassFilterChip(
                            selected = draft.fitnessLevel == level,
                            onClick = { update { it.copy(fitnessLevel = level) } },
                            label = { Text(level.name.lowercase().replaceFirstChar(Char::uppercase)) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Power Clock is a wellness tool, not medical advice. Alarms always include a workout mission — unless you tell us exercise isn't safe, in which case non-physical missions are used instead. If a mission ever can't run, it is swapped for a safe fallback so you are never trapped.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
    }
}

@Composable
private fun MissionPrefsPage(draft: UserSettings, update: ((UserSettings) -> UserSettings) -> Unit) {
    val tokens = LocalGlassTokens.current
    Column {
        EditorialHeadline(
            prefix = "Favourite ",
            italicWord = "missions",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Pick any that sound good — you can mix and stack them per alarm later.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(16.dp))
        val selected = draft.preferredMissions.split(",").filter { it.isNotBlank() }.toSet()
        val types = if (draft.cannotExercise) {
            MissionType.entries.filter { !it.isWorkout }
        } else {
            MissionType.entries.toList()
        }
        types.chunked(2).forEach { rowTypes ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowTypes.forEach { type ->
                    GlassFilterChip(
                        selected = type.name in selected,
                        onClick = {
                            val next = if (type.name in selected) selected - type.name else selected + type.name
                            update { it.copy(preferredMissions = next.joinToString(",")) }
                        },
                        label = { Text(missionShortName(type.name)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowTypes.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PermissionsPage(viewModel: OnboardingViewModel) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notifGranted = granted }
    var cameraGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> cameraGranted = granted }

    val exactOk = viewModel.exactAlarmAllowed()
    val fullScreenOk = Build.VERSION.SDK_INT < 34 ||
        (context.getSystemService(android.app.NotificationManager::class.java)
            ?.canUseFullScreenIntent() ?: true)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorialHeadline(
            prefix = "Make alarms ",
            italicWord = "unstoppable",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "These permissions matter most for reliable wake-ups and camera-counted workouts.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted,
        )

        PermissionCard(
            title = if (notifGranted) "Notifications enabled" else "Notifications",
            detail = "Shows the ringing alarm screen and countdown.",
            ok = notifGranted,
            actionLabel = if (!notifGranted && Build.VERSION.SDK_INT >= 33) "Allow notifications" else null,
            onAction = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        )

        PermissionCard(
            title = if (exactOk) "Exact alarms allowed" else "Exact alarms",
            detail = "Rings at the precise minute, even in Doze.",
            ok = exactOk,
            actionLabel = if (!exactOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Allow exact alarms" else null,
            onAction = {
                try {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                } catch (_: Exception) {
                }
            },
        )

        PermissionCard(
            title = if (fullScreenOk) "Full-screen alarms allowed" else "Full-screen alarms",
            detail = "Opens the mission screen over your lock screen instead of a notification.",
            ok = fullScreenOk,
            actionLabel = if (!fullScreenOk && Build.VERSION.SDK_INT >= 34) "Allow full-screen alarms" else null,
            onAction = {
                try {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            android.net.Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                } catch (_: Exception) {
                }
            },
        )

        PermissionCard(
            title = if (cameraGranted) "Camera enabled" else "Camera",
            detail = "Counts your wake-up workout on-device; nothing is stored or uploaded.",
            ok = cameraGranted,
            actionLabel = if (!cameraGranted) "Allow camera" else null,
            onAction = { cameraLauncher.launch(Manifest.permission.CAMERA) },
        )

        Text(
            text = "Heads-up: if Android \"force stops\" an app, the system blocks its alarms until it's opened again — that applies to every third-party alarm clock. The Reliability Check screen in Settings verifies everything anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
    }
}

@Composable
private fun PermissionCard(
    title: String,
    detail: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    PowerCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (ok) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Allowed",
                            tint = tokens.success,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleSmall)
                }
                HudTelemetryPill(
                    text = if (ok) "READY" else "NEEDED",
                    active = ok,
                    dotColor = if (ok) tokens.success else tokens.accent,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            if (actionLabel != null) {
                Spacer(Modifier.height(10.dp))
                GlassOutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                    Text(actionLabel)
                }
            }
        }
    }
}
