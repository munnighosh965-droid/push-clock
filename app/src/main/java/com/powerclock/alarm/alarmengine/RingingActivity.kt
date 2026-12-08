package com.powerclock.alarm.alarmengine

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.powerclock.alarm.ui.glass.GlassOverlayHost
import com.powerclock.alarm.ui.glass.GlassOverlayHostState
import com.powerclock.alarm.ui.glass.LiquidGlassScreenHost
import com.powerclock.alarm.ui.glass.LocalGlassOverlayHost
import com.powerclock.alarm.ui.ringing.RingingRoot
import com.powerclock.alarm.ui.theme.PowerClockTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Full-screen ringing UI. Shown over the lock screen with the screen turned
 * on; back navigation is disabled so the only exit is mission completion.
 */
@AndroidEntryPoint
class RingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
            .requestDismissKeyguard(this, null)

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId > 0L) {
            try {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, AlarmRingingService::class.java).apply {
                        action = AlarmRingingService.ACTION_RING
                        putExtra(AlarmRingingService.EXTRA_ALARM_ID, alarmId)
                    },
                )
            } catch (_: Throwable) {
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Deliberately ignored while ringing.
                }
            },
        )

        setContent {
            PowerClockTheme(darkTheme = true) {
                val overlayHostState = remember { GlassOverlayHostState() }
                CompositionLocalProvider(LocalGlassOverlayHost provides overlayHostState) {
                    Box(Modifier.fillMaxSize()) {
                        LiquidGlassScreenHost(Modifier.fillMaxSize()) {
                            Box(Modifier.safeDrawingPadding()) {
                                RingingRoot(onFinished = { finish() })
                            }
                        }
                        GlassOverlayHost(overlayHostState)
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}
