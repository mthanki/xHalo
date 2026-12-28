package com.xhalo.app.feature.power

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
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.xhalo.app.MainActivity
import com.xhalo.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Opt-in lightweight foreground service that updates the XHalo Power home-screen widget
 * every 3 seconds ONLY while the screen is on (pauses cleanly when screen sleeps).
 */
class PowerWidgetUpdateService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var isScreenOn = true
    private var receiversRegistered = false

    private val screenAndBatteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenOn = true
                    PowerWidgetProvider.updateAll(this@PowerWidgetUpdateService)
                    startTickerIfNeeded()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                    stopTicker()
                }
                Intent.ACTION_BATTERY_CHANGED,
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> {
                    if (isScreenOn) {
                        PowerWidgetProvider.updateAll(this@PowerWidgetUpdateService)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenOn = pm.isInteractive

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Power Widget Live Updates",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Keeps the XHalo Power widget updating live while the screen is on"
                setShowBadge(false)
            }
        )

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, screenAndBatteryReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        receiversRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        PowerWidgetProvider.updateAll(this)
        startTickerIfNeeded()
        return START_STICKY
    }

    private fun startTickerIfNeeded() {
        if (!isScreenOn || tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (isActive && isScreenOn) {
                PowerWidgetProvider.updateAll(this@PowerWidgetUpdateService)
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    private fun stopTicker() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun buildNotification(): Notification {
        val openPower = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_POWER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_standby)
            .setContentTitle("XHalo Power widget live")
            .setContentText("Refreshing every 3s while screen is on")
            .setContentIntent(openPower)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    override fun onDestroy() {
        stopTicker()
        scope.cancel()
        if (receiversRegistered) {
            runCatching { unregisterReceiver(screenAndBatteryReceiver) }
            receiversRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "xhalo_power_widget_live"
        private const val NOTIF_ID = 4201
        private const val REFRESH_INTERVAL_MS = 3_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, PowerWidgetUpdateService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PowerWidgetUpdateService::class.java))
        }
    }
}
