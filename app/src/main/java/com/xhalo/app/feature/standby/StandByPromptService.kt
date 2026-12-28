package com.xhalo.app.feature.standby

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.view.OrientationEventListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.xhalo.app.MainActivity
import com.xhalo.app.R

/**
 * Opt-in lightweight foreground watcher that only enables the orientation sensor
 * while charging, and posts a 1-tap notification to launch StandBy Clock when the
 * phone is placed horizontally (works even with system Auto-Rotate off and app closed).
 */
class StandByPromptService : Service() {

    private lateinit var notificationManager: NotificationManager
    private var orientationListener: OrientationEventListener? = null
    private var isPlugged = false
    private var landscapeSinceMs = 0L
    private var promptShown = false
    private var batteryRegistered = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val plugged = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            updatePluggedState(plugged)
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannels()

        val initialSticky = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        isPlugged = (initialSticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

        orientationListener = object : OrientationEventListener(this, SensorManager.SENSOR_DELAY_NORMAL) {
            override fun onOrientationChanged(orientation: Int) {
                if (!isPlugged || orientation == ORIENTATION_UNKNOWN) return
                val isUpright = orientation <= 35 || orientation >= 325 || orientation in 145..215
                val isHorizontal = orientation in 58..122 || orientation in 238..302

                if (isUpright) {
                    landscapeSinceMs = 0L
                    dismissPrompt()
                    return
                }
                if (!isHorizontal) {
                    landscapeSinceMs = 0L
                    return
                }

                val now = SystemClock.elapsedRealtime()
                if (landscapeSinceMs == 0L) {
                    landscapeSinceMs = now
                } else if (!promptShown && now - landscapeSinceMs >= HOLD_LANDSCAPE_MS) {
                    showPromptNotification()
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(this, batteryReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        batteryRegistered = true

        updateOrientationTracking()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISMISS_PROMPT) {
            dismissPrompt()
            return START_STICKY
        }
        if (intent?.action == ACTION_TEST_PROMPT) {
            showPromptNotification()
            return START_STICKY
        }
        val fgNotification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(SERVICE_NOTIF_ID, fgNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(SERVICE_NOTIF_ID, fgNotification)
        }
        return START_STICKY
    }

    private fun updatePluggedState(plugged: Boolean) {
        if (isPlugged == plugged) return
        isPlugged = plugged
        landscapeSinceMs = 0L
        if (!plugged) {
            dismissPrompt()
        }
        updateOrientationTracking()
        notificationManager.notify(SERVICE_NOTIF_ID, buildServiceNotification())
    }

    private fun updateOrientationTracking() {
        val listener = orientationListener ?: return
        if (isPlugged && listener.canDetectOrientation()) {
            listener.enable()
        } else {
            listener.disable()
        }
    }

    private fun ensureChannels() {
        val serviceChannel = NotificationChannel(
            CHANNEL_MONITOR,
            "StandBy Prompt Monitor",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Quiet status while watching for charging + horizontal placement"
            setShowBadge(false)
        }
        val promptChannel = NotificationChannel(
            CHANNEL_PROMPT,
            "1-Tap StandBy Launch",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "1-tap notification to launch StandBy Clock when charging sideways"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(serviceChannel)
        notificationManager.createNotificationChannel(promptChannel)
    }

    private fun buildServiceNotification(): Notification {
        val openSettings = PendingIntent.getActivity(
            this,
            201,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_STANDBY)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_tile_standby)
            .setContentTitle("XHalo StandBy prompt ready")
            .setContentText(
                if (isPlugged) "Charging — lay phone sideways for 1-tap clock"
                else "Waiting for charger (orientation sensor off)"
            )
            .setContentIntent(openSettings)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun showPromptNotification() {
        promptShown = true
        val launchPi = PendingIntent.getActivity(
            this,
            202,
            Intent(this, StandByActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissPi = PendingIntent.getService(
            this,
            203,
            Intent(this, StandByPromptService::class.java).apply { action = ACTION_DISMISS_PROMPT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_PROMPT)
            .setSmallIcon(R.drawable.ic_tile_standby)
            .setContentTitle("Charging sideways")
            .setContentText("Tap to launch StandBy Clock")
            .setContentIntent(launchPi)
            .addAction(0, "Launch StandBy", launchPi)
            .addAction(0, "Dismiss", dismissPi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()
        notificationManager.notify(PROMPT_NOTIF_ID, notification)
    }

    private fun dismissPrompt() {
        if (!promptShown) return
        promptShown = false
        notificationManager.cancel(PROMPT_NOTIF_ID)
    }

    override fun onDestroy() {
        orientationListener?.disable()
        if (batteryRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            batteryRegistered = false
        }
        notificationManager.cancel(PROMPT_NOTIF_ID)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_MONITOR = "xhalo_standby_monitor"
        private const val CHANNEL_PROMPT = "xhalo_standby_prompt"
        private const val SERVICE_NOTIF_ID = 4101
        const val PROMPT_NOTIF_ID = 4102
        private const val HOLD_LANDSCAPE_MS = 800L
        const val ACTION_DISMISS_PROMPT = "com.xhalo.app.ACTION_DISMISS_PROMPT"
        const val ACTION_TEST_PROMPT = "com.xhalo.app.ACTION_TEST_PROMPT"

        fun start(context: Context) {
            val intent = Intent(context, StandByPromptService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, StandByPromptService::class.java))
        }

        fun cancelPrompt(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(PROMPT_NOTIF_ID)
        }
    }
}
