package com.xhalo.app

import android.content.Intent
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import android.view.OrientationEventListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.xhalo.app.core.data.XHaloSettings
import com.xhalo.app.core.display.DisplayCapabilityHelper
import com.xhalo.app.core.ui.XHaloTheme
import com.xhalo.app.feature.home.HomeScreen
import com.xhalo.app.feature.power.PowerScreen
import com.xhalo.app.feature.settings.AppSettingsScreen
import com.xhalo.app.feature.settings.SettingsScreen
import com.xhalo.app.feature.standby.StandByActivity

enum class AppRoute {
    HOME,
    STANDBY,
    POWER,
    APP_SETTINGS
}

class MainActivity : ComponentActivity() {

    private var currentRoute by mutableStateOf(AppRoute.HOME)
    private var autoLaunchEnabled by mutableStateOf(true)
    private var isPluggedState by mutableStateOf(false)

    // Physical orientation listener works EVEN when system Auto-Rotate is turned OFF!
    private var orientationListener: OrientationEventListener? = null
    private var landscapeSinceMs: Long = 0L
    private var suppressUntilUpright = false
    private var launchedByAutoTilt = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = false

        currentRoute = resolveRoute(intent)

        val app = application as XHaloApplication
        val displayCaps = DisplayCapabilityHelper.inspect(this)

        orientationListener = object : OrientationEventListener(this, SensorManager.SENSOR_DELAY_NORMAL) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val isUpright = orientation <= 35 || orientation >= 325 || orientation in 145..215
                val isHorizontal = orientation in 58..122 || orientation in 238..302

                if (isUpright) {
                    suppressUntilUpright = false
                    landscapeSinceMs = 0L
                    return
                }

                val canAutoLaunch = currentRoute == AppRoute.HOME &&
                    autoLaunchEnabled &&
                    isPluggedState &&
                    !suppressUntilUpright

                if (!canAutoLaunch || !isHorizontal) {
                    landscapeSinceMs = 0L
                    return
                }

                val now = SystemClock.elapsedRealtime()
                if (landscapeSinceMs == 0L) {
                    landscapeSinceMs = now
                } else if (now - landscapeSinceMs >= HOLD_LANDSCAPE_MS) {
                    landscapeSinceMs = 0L
                    suppressUntilUpright = true
                    launchedByAutoTilt = true
                    startActivity(Intent(this@MainActivity, StandByActivity::class.java))
                }
            }
        }

        setContent {
            XHaloTheme {
                val settings by app.settingsRepository.settingsFlow.collectAsState(initial = XHaloSettings())
                val battery by app.batteryMonitor.batteryFlow.collectAsState(initial = app.batteryMonitor.readSnapshot())

                LaunchedEffect(settings.autoLaunchWhileOpenLandscapeCharge, battery.isPlugged) {
                    autoLaunchEnabled = settings.autoLaunchWhileOpenLandscapeCharge
                    isPluggedState = battery.isPlugged
                }

                LaunchedEffect(settings.chargeLandscapeNotificationEnabled, settings.livePowerWidgetEnabled) {
                    val granted = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        if (settings.chargeLandscapeNotificationEnabled) {
                            com.xhalo.app.feature.standby.StandByPromptService.start(this@MainActivity)
                        }
                        if (settings.livePowerWidgetEnabled) {
                            com.xhalo.app.feature.power.PowerWidgetUpdateService.start(this@MainActivity)
                        }
                    }
                }

                BackHandler(enabled = currentRoute != AppRoute.HOME) {
                    currentRoute = AppRoute.HOME
                }

                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                    label = "rootNav"
                ) { route ->
                    when (route) {
                        AppRoute.HOME -> HomeScreen(
                            settings = settings,
                            battery = battery,
                            onLaunchStandBy = {
                                suppressUntilUpright = true
                                startActivity(Intent(this@MainActivity, StandByActivity::class.java))
                            },
                            onOpenStandByUtility = { currentRoute = AppRoute.STANDBY },
                            onOpenPowerUtility = { currentRoute = AppRoute.POWER },
                            onOpenAppSettings = { currentRoute = AppRoute.APP_SETTINGS }
                        )

                        AppRoute.STANDBY -> SettingsScreen(
                            settings = settings,
                            repository = app.settingsRepository,
                            displayCaps = displayCaps,
                            onBack = { currentRoute = AppRoute.HOME },
                            onLaunchStandBy = {
                                suppressUntilUpright = true
                                startActivity(Intent(this@MainActivity, StandByActivity::class.java))
                            },
                            onPreviewSunrise = {
                                suppressUntilUpright = true
                                startActivity(
                                    Intent(this@MainActivity, StandByActivity::class.java).apply {
                                        putExtra(StandByActivity.EXTRA_PREVIEW_SUNRISE, true)
                                    }
                                )
                            }
                        )

                        AppRoute.POWER -> PowerScreen(
                            batteryMonitor = app.batteryMonitor,
                            initialBattery = battery,
                            settings = settings,
                            repository = app.settingsRepository,
                            onBack = { currentRoute = AppRoute.HOME }
                        )

                        AppRoute.APP_SETTINGS -> AppSettingsScreen(
                            displayCaps = displayCaps,
                            repository = app.settingsRepository,
                            onBack = { currentRoute = AppRoute.HOME }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        landscapeSinceMs = 0L
        if (launchedByAutoTilt) {
            // If user just backed out of an auto-launched StandBy while phone is still horizontal, stay on Home until tilted upright.
            suppressUntilUpright = true
            launchedByAutoTilt = false
        }
        orientationListener?.takeIf { it.canDetectOrientation() }?.enable()
    }

    override fun onPause() {
        orientationListener?.disable()
        landscapeSinceMs = 0L
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentRoute = resolveRoute(intent)
    }

    private fun resolveRoute(intent: Intent?): AppRoute {
        if (intent == null) return AppRoute.HOME
        if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) return AppRoute.STANDBY
        return when (intent.getStringExtra(EXTRA_ROUTE)) {
            ROUTE_STANDBY -> AppRoute.STANDBY
            ROUTE_POWER -> AppRoute.POWER
            ROUTE_APP_SETTINGS -> AppRoute.APP_SETTINGS
            ROUTE_HOME -> AppRoute.HOME
            else -> AppRoute.HOME
        }
    }

    companion object {
        private const val HOLD_LANDSCAPE_MS = 650L
        const val EXTRA_OPEN_SETTINGS = "open_settings"
        const val EXTRA_ROUTE = "route"
        const val ROUTE_HOME = "home"
        const val ROUTE_STANDBY = "standby"
        const val ROUTE_POWER = "power"
        const val ROUTE_APP_SETTINGS = "app_settings"
    }
}
