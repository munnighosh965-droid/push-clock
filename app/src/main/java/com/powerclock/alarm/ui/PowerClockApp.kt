package com.powerclock.alarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.powerclock.alarm.data.prefs.UserSettings
import com.powerclock.alarm.ui.about.AboutScreen
import com.powerclock.alarm.ui.alarms.AlarmListScreen
import com.powerclock.alarm.ui.components.rememberReducedMotion
import com.powerclock.alarm.ui.earlyrise.EarlyRiseScreen
import com.powerclock.alarm.ui.editor.AlarmEditorScreen
import com.powerclock.alarm.ui.glass.GlassBottomBar
import com.powerclock.alarm.ui.glass.GlassOverlayHost
import com.powerclock.alarm.ui.glass.GlassOverlayHostState
import com.powerclock.alarm.ui.glass.GlassTabItem
import com.powerclock.alarm.ui.glass.LiquidGlassContentRecorder
import com.powerclock.alarm.ui.glass.LiquidGlassStageBackground
import com.powerclock.alarm.ui.glass.LocalContentBackdrop
import com.powerclock.alarm.ui.glass.LocalGlassOverlayHost
import com.powerclock.alarm.ui.glass.LocalGlassTokens
import com.powerclock.alarm.ui.glass.LocalStageBackdrop
import com.powerclock.alarm.ui.glass.rememberGlassBackdropSource
import com.powerclock.alarm.ui.home.HomeScreen
import com.powerclock.alarm.ui.onboarding.OnboardingScreen
import com.powerclock.alarm.ui.privacy.PrivacyScreen
import com.powerclock.alarm.ui.progress.ProgressScreen
import com.powerclock.alarm.ui.qrcard.QrCardScreen
import com.powerclock.alarm.ui.reliability.ReliabilityScreen
import com.powerclock.alarm.ui.settings.SettingsScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
    const val EDITOR = "editor?alarmId={alarmId}"
    const val RELIABILITY = "reliability"
    const val EARLY_RISE = "early_rise"
    const val PRIVACY = "privacy"
    const val ABOUT = "about"
    const val QR_CARD = "qr_card"

    fun editor(alarmId: Long = 0L) = "editor?alarmId=$alarmId"
}

@Composable
fun PowerClockApp(settings: UserSettings) {
    val navController = rememberNavController()
    val tokens = LocalGlassTokens.current
    val stageSource = rememberGlassBackdropSource()
    val contentSource = rememberGlassBackdropSource()
    val overlayHostState = remember { GlassOverlayHostState() }

    CompositionLocalProvider(
        LocalStageBackdrop provides stageSource,
        LocalContentBackdrop provides contentSource,
        LocalGlassOverlayHost provides overlayHostState,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.stage),
        ) {
            LiquidGlassStageBackground(source = stageSource)

            NavHost(
                navController = navController,
                startDestination = if (settings.onboardingComplete) Routes.MAIN else Routes.ONBOARDING,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.ONBOARDING) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        OnboardingScreen(
                            onDone = {
                                navController.navigate(Routes.MAIN) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            },
                        )
                    }
                }
                composable(Routes.MAIN) {
                    MainTabs(
                        navController = navController,
                        settings = settings,
                        contentSource = contentSource,
                    )
                }
                composable(
                    Routes.EDITOR,
                    arguments = listOf(navArgument("alarmId") { type = NavType.LongType; defaultValue = 0L }),
                ) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        AlarmEditorScreen(onClose = { navController.popBackStack() })
                    }
                }
                composable(Routes.RELIABILITY) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        ReliabilityScreen(onBack = { navController.popBackStack() })
                    }
                }
                composable(Routes.EARLY_RISE) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        EarlyRiseScreen(onBack = { navController.popBackStack() })
                    }
                }
                composable(Routes.PRIVACY) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        PrivacyScreen(onBack = { navController.popBackStack() })
                    }
                }
                composable(Routes.ABOUT) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
                composable(Routes.QR_CARD) {
                    LiquidGlassContentRecorder(
                        source = contentSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        QrCardScreen(onBack = { navController.popBackStack() })
                    }
                }
            }

            // Modals/dialogs live outside contentSource so they blur & refract the real UI underneath.
            GlassOverlayHost(state = overlayHostState)
        }
    }
}

@Composable
private fun MainTabs(
    navController: NavHostController,
    settings: UserSettings,
    contentSource: com.powerclock.alarm.ui.glass.GlassBackdropSource,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val reduceMotion = rememberReducedMotion(settings.reduceMotion)
    val tabs = remember {
        listOf(
            GlassTabItem("Today", Icons.Filled.WbSunny),
            GlassTabItem("Alarms", Icons.Filled.Alarm),
            GlassTabItem("Progress", Icons.Filled.Insights),
            GlassTabItem("Settings", Icons.Filled.Settings),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Screen content fills full window and records into contentSource; screens include bottom clearance for the floating dock.
        LiquidGlassContentRecorder(
            source = contentSource,
            modifier = Modifier.fillMaxSize(),
        ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
            when (selected) {
                0 -> HomeScreen(
                    modifier = contentModifier,
                    onCreateAlarm = { navController.navigate(Routes.editor()) },
                    onOpenAlarms = { selected = 1 },
                )
                1 -> AlarmListScreen(
                    modifier = contentModifier,
                    onCreateAlarm = { navController.navigate(Routes.editor()) },
                    onEditAlarm = { id -> navController.navigate(Routes.editor(id)) },
                )
                2 -> ProgressScreen(
                    modifier = contentModifier,
                    onOpenEarlyRise = { navController.navigate(Routes.EARLY_RISE) },
                )
                else -> SettingsScreen(
                    modifier = contentModifier,
                    onOpenReliability = { navController.navigate(Routes.RELIABILITY) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenEarlyRise = { navController.navigate(Routes.EARLY_RISE) },
                    onOpenQrCard = { navController.navigate(Routes.QR_CARD) },
                )
            }
        }

        GlassBottomBar(
            tabs = tabs,
            selectedIndex = selected,
            onSelect = { selected = it },
            reduceMotion = reduceMotion,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}
