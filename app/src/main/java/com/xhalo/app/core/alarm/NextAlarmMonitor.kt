package com.xhalo.app.core.alarm

import android.app.ActivityOptions
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.AlarmClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NextAlarmInfo(
    val triggerTimeMillis: Long,
    val showIntent: PendingIntent?,
    val creatorPackage: String?
) {
    fun formattedTime(use24Hour: Boolean): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(triggerTimeMillis), ZoneId.systemDefault())
        val pattern = if (use24Hour) "HH:mm" else "h:mm"
        return dt.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    fun formattedMeridiem(use24Hour: Boolean): String {
        if (use24Hour) return ""
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(triggerTimeMillis), ZoneId.systemDefault())
        return dt.format(DateTimeFormatter.ofPattern("a", Locale.getDefault())).uppercase(Locale.getDefault())
    }

    fun formattedDayLabel(nowMillis: Long = System.currentTimeMillis()): String {
        val zone = ZoneId.systemDefault()
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val alarmDate = Instant.ofEpochMilli(triggerTimeMillis).atZone(zone).toLocalDate()
        return when {
            alarmDate == nowDate -> "Today"
            alarmDate == nowDate.plusDays(1) -> "Tomorrow"
            else -> alarmDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        }
    }

    fun formattedCountdown(nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((triggerTimeMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
        if (diffMin < 1L) return "Ringing soon"
        val days = diffMin / (60 * 24)
        val hours = (diffMin % (60 * 24)) / 60
        val mins = diffMin % 60
        return when {
            days > 0 -> "in ${days}d ${hours}h"
            hours > 0 -> "in ${hours}h ${mins}m"
            else -> "in ${mins}m"
        }
    }

    fun sunriseProgress(nowMillis: Long, leadMinutes: Int): Float {
        val leadMs = leadMinutes.coerceAtLeast(1) * 60_000L
        val remaining = triggerTimeMillis - nowMillis
        if (remaining <= 0L || remaining > leadMs) return 0f
        return (1f - remaining.toFloat() / leadMs.toFloat()).coerceIn(0f, 1f)
    }
}

class NextAlarmMonitor(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun readCurrentAlarm(): NextAlarmInfo? {
        val info = runCatching { alarmManager.nextAlarmClock }.getOrNull() ?: return null
        return NextAlarmInfo(
            triggerTimeMillis = info.triggerTime,
            showIntent = info.showIntent,
            creatorPackage = runCatching { info.showIntent?.creatorPackage }.getOrNull()
        )
    }

    val nextAlarmFlow: Flow<NextAlarmInfo?> = callbackFlow {
        trySend(readCurrentAlarm())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readCurrentAlarm())
            }
        }
        val filter = IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged { old, new ->
        old?.triggerTimeMillis == new?.triggerTimeMillis && old?.creatorPackage == new?.creatorPackage
    }

    fun openNativeAlarm(alarm: NextAlarmInfo? = readCurrentAlarm()) {
        // Some OEM clocks (e.g. ColorOS/realme) attach a broadcast PendingIntent as showIntent,
        // which completes silently without opening the UI. Only invoke showIntent when it launches an Activity.
        val isActivityIntent = alarm?.showIntent?.let { pi ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) pi.isActivity else true
        } ?: false

        val sent = if (isActivityIntent && alarm?.showIntent != null) {
            val pi = alarm.showIntent
            runCatching {
                val optionsBundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                } else {
                    null
                }
                if (optionsBundle != null) {
                    pi.send(context, 0, null, null, null, null, optionsBundle)
                } else {
                    pi.send()
                }
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!sent) {
            val fallback = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(fallback)
                true
            }.getOrDefault(false)

            if (!started && !alarm?.creatorPackage.isNullOrBlank()) {
                val launch = context.packageManager.getLaunchIntentForPackage(alarm!!.creatorPackage!!)
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                if (launch != null) {
                    runCatching { context.startActivity(launch) }
                }
            }
        }
    }
}
