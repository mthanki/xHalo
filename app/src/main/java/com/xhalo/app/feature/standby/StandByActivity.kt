package com.xhalo.app.feature.standby

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.xhalo.app.MainActivity
import com.xhalo.app.XHaloApplication
import com.xhalo.app.core.data.NightModeOption
import com.xhalo.app.core.data.XHaloSettings
import com.xhalo.app.core.display.DisplayCapabilities
import com.xhalo.app.core.display.DisplayCapabilityHelper
import com.xhalo.app.core.sensors.AmbientLightMonitor
import com.xhalo.app.core.sensors.TableTapDetector
import com.xhalo.app.core.ui.XHaloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class StandByActivity : ComponentActivity() {

    private lateinit var displayCaps: DisplayCapabilities
    private lateinit var tapDetector: TableTapDetector
    private lateinit var lightMonitor: AmbientLightMonitor

    private var currentSettings by mutableStateOf(XHaloSettings())
    private var isBlackedOut by mutableStateOf(false)
    private var lastActivityMs by mutableLongStateOf(0L)
    private var lastTapWakeToken by mutableIntStateOf(0)
    private var manualNightOverride by mutableStateOf<Boolean?>(null)
    private var sunrisePreview by mutableStateOf(false)
    private var wasPluggedOnStart = false
    private var hasSeenPlugged = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Allow launching cleanly over lock screen without unlocking
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        hideSystemBars()

        val app = application as XHaloApplication
        displayCaps = DisplayCapabilityHelper.inspect(this)
        lightMonitor = AmbientLightMonitor(this, lifecycleScope)
        tapDetector = TableTapDetector(this) {
            runOnUiThread {
                if (isBlackedOut) {
                    isBlackedOut = false
                    lastActivityMs = SystemClock.elapsedRealtime()
                    lastTapWakeToken++
                    applyWindowState()
                }
            }
        }

        lastActivityMs = SystemClock.elapsedRealtime()
        wasPluggedOnStart = app.batteryMonitor.readSnapshot().isPlugged
        hasSeenPlugged = wasPluggedOnStart

        // Support debug/automation extras for instant preview testing (e.g. adb am start --ez preview_night true)
        if (intent.getBooleanExtra(EXTRA_PREVIEW_NIGHT, false)) {
            manualNightOverride = true
        }
        if (intent.getBooleanExtra(EXTRA_PREVIEW_SUNRISE, false)) {
            sunrisePreview = true
        }
        if (intent.getBooleanExtra(EXTRA_PREVIEW_BLACKOUT, false)) {
            isBlackedOut = true
        }

        lifecycleScope.launch {
            currentSettings = app.settingsRepository.settingsFlow.first()
            applyWindowState()
        }

        setContent {
            XHaloTheme {
                val settings by app.settingsRepository.settingsFlow.collectAsState(initial = currentSettings)
                val alarm by app.alarmMonitor.nextAlarmFlow.collectAsState(initial = app.alarmMonitor.readCurrentAlarm())
                val batteryBroadcast by app.batteryMonitor.batteryFlow.collectAsState(initial = app.batteryMonitor.readSnapshot())
                var polledBattery by remember { mutableStateOf<com.xhalo.app.core.battery.BatterySnapshot?>(null) }
                val autoDark by lightMonitor.isDark.collectAsState()

                // Optional 3s live battery poll for power measurement (paused when idle/blacked out or disabled)
                LaunchedEffect(settings.standByLiveBatteryPoll, isBlackedOut) {
                    if (!settings.standByLiveBatteryPoll) {
                        polledBattery = null
                        return@LaunchedEffect
                    }
                    if (!isBlackedOut) {
                        while (true) {
                            polledBattery = app.batteryMonitor.readSnapshot()
                            delay(3_000L)
                        }
                    }
                }
                val battery = if (settings.standByLiveBatteryPoll) (polledBattery ?: batteryBroadcast) else batteryBroadcast

                LaunchedEffect(settings) {
                    currentSettings = settings
                    lightMonitor.setThreshold(settings.nightLuxThreshold)
                    tapDetector.updateFromSettings(settings.tapSensitivity, settings.tapThresholdOverride)
                    applyWindowState()
                }

                // Exit-on-unplug only after transitioning from plugged -> unplugged
                LaunchedEffect(battery.isPlugged, settings.exitOnUnplug) {
                    if (battery.isPlugged) {
                        hasSeenPlugged = true
                    } else if (settings.exitOnUnplug && hasSeenPlugged) {
                        finish()
                    }
                }

                // Idle blackout timer
                LaunchedEffect(settings.idleTimeout, lastActivityMs, isBlackedOut) {
                    val timeoutSec = settings.idleTimeout.seconds ?: return@LaunchedEffect
                    if (isBlackedOut) return@LaunchedEffect
                    val elapsed = SystemClock.elapsedRealtime() - lastActivityMs
                    val remaining = (timeoutSec * 1000L - elapsed).coerceAtLeast(0L)
                    if (remaining > 0L) delay(remaining)
                    if (!isBlackedOut) {
                        tapDetector.suppressFor(750L)
                        isBlackedOut = true
                        applyWindowState()
                    }
                }

                val isRedNight = remember(manualNightOverride, settings.nightMode, autoDark) {
                    manualNightOverride ?: when (settings.nightMode) {
                        NightModeOption.ALWAYS_RED -> true
                        NightModeOption.ALWAYS_NORMAL -> false
                        NightModeOption.AUTO_LUX -> autoDark
                    }
                }

                // Gently ramp brightness during sunrise glow
                val realSunrise = if (settings.sunriseGlowEnabled && alarm != null) {
                    alarm!!.sunriseProgress(System.currentTimeMillis(), settings.sunriseLeadMinutes)
                } else 0f
                LaunchedEffect(sunrisePreview, realSunrise, isBlackedOut, isRedNight, settings.activeBrightness) {
                    applyWindowState(sunriseFactor = if (sunrisePreview) 0.85f else realSunrise)
                }

                StandByScreen(
                    settings = settings,
                    alarm = alarm,
                    battery = battery,
                    isRedNight = isRedNight,
                    isBlackedOut = isBlackedOut,
                    lastWakeByTapToken = lastTapWakeToken,
                    sunrisePreview = sunrisePreview,
                    onSelectDefaultFace = { face ->
                        lifecycleScope.launch { app.settingsRepository.setDefaultFace(face) }
                    },
                    onUserInteraction = {
                        tapDetector.suppressFor(450L)
                        lastActivityMs = SystemClock.elapsedRealtime()
                    },
                    onWakeFromBlackout = {
                        tapDetector.suppressFor(450L)
                        isBlackedOut = false
                        lastActivityMs = SystemClock.elapsedRealtime()
                        applyWindowState()
                    },
                    onForceBlackout = {
                        tapDetector.suppressFor(750L)
                        isBlackedOut = true
                        applyWindowState()
                    },
                    onToggleNightOverride = {
                        val nextMode = if (isRedNight) NightModeOption.ALWAYS_NORMAL else NightModeOption.ALWAYS_RED
                        manualNightOverride = null
                        lifecycleScope.launch { app.settingsRepository.setNightMode(nextMode) }
                    },
                    onToggleSunrisePreview = {
                        sunrisePreview = !sunrisePreview
                    },
                    onOpenNativeAlarm = {
                        app.alarmMonitor.openNativeAlarm(alarm)
                    },
                    onOpenSettings = {
                        startActivity(
                            Intent(this@StandByActivity, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                        )
                    },
                    onExit = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        StandByPromptService.cancelPrompt(this)
        lastActivityMs = SystemClock.elapsedRealtime()
        lightMonitor.start()
        if (currentSettings.tapTableToWake) {
            tapDetector.start(initialGraceMs = 500L)
        }
        applyWindowState()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        tapDetector.stop()
        lightMonitor.stop()
        // Always restore brightness & display refresh mode when leaving StandBy
        DisplayCapabilityHelper.applyBrightness(window, -1f)
        DisplayCapabilityHelper.applyPreferredRefreshRate(window, useLowest = false, caps = displayCaps)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun applyWindowState(sunriseFactor: Float = 0f) {
        if (currentSettings.tapTableToWake) {
            tapDetector.start(initialGraceMs = 500L)
        } else {
            tapDetector.stop()
        }

        val shouldKeepAwake = currentSettings.keepScreenOn && (!isBlackedOut || currentSettings.tapTableToWake)
        if (shouldKeepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val targetBrightness = when {
            sunriseFactor > 0.01f && !isBlackedOut ->
                (currentSettings.activeBrightness + sunriseFactor * 0.45f).coerceIn(0.15f, 1.0f)
            isBlackedOut -> currentSettings.idleBrightness.coerceIn(0.01f, currentSettings.activeBrightness)
            else -> currentSettings.activeBrightness
        }
        DisplayCapabilityHelper.applyBrightness(window, targetBrightness)
        DisplayCapabilityHelper.applyPreferredRefreshRate(
            window = window,
            useLowest = currentSettings.autoLowRefreshRate,
            caps = displayCaps
        )
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        const val EXTRA_PREVIEW_NIGHT = "preview_night"
        const val EXTRA_PREVIEW_SUNRISE = "preview_sunrise"
        const val EXTRA_PREVIEW_BLACKOUT = "preview_blackout"
    }
}
