package com.xhalo.app.feature.power

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.RemoteViews
import com.xhalo.app.MainActivity
import com.xhalo.app.R
import com.xhalo.app.core.battery.BatteryMonitor
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class PowerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingle(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            ACTION_REFRESH_WIDGET -> updateAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.xhalo.app.ACTION_REFRESH_POWER_WIDGET"
        private const val MEDIUM_MIN_HEIGHT_DP = 185
        private const val LARGE_MIN_HEIGHT_DP = 350

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PowerWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { widgetId -> updateSingle(context, manager, widgetId) }
        }

        private fun updateSingle(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val snap = BatteryMonitor(context).readSnapshot()
            val series = PowerWidgetHistory.recordAndRead(context, snap)
            val opts = manager.getAppWidgetOptions(widgetId)
            val minHeightDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val maxHeightDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minHeightDp)
            Log.i("XHaloWidget", "widgetId=$widgetId minH=$minHeightDp maxH=$maxHeightDp")

            // Use minHeightDp (conservative vertical fit) so graph boxes never collapse to 0px on 4x3 widgets!
            val isLarge = minHeightDp >= LARGE_MIN_HEIGHT_DP
            val isMedium = !isLarge && minHeightDp >= MEDIUM_MIN_HEIGHT_DP

            val openPowerIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_POWER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openPi = PendingIntent.getActivity(
                context,
                101,
                openPowerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val refreshPi = PendingIntent.getBroadcast(
                context,
                102,
                Intent(context, PowerWidgetProvider::class.java).apply { action = ACTION_REFRESH_WIDGET },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val statusText = if (snap.isPlugged) snap.statusLabel else snap.chargeRateLabel
            val statusColor = if (snap.isCharging || snap.isFull) Color.parseColor("#34D399") else Color.parseColor("#CBBDBB")
            val wattsText = when {
                snap.estimatedWatts >= 0.2f -> String.format(Locale.US, "%.1f W", snap.estimatedWatts)
                snap.isFull -> "0.0 W"
                else -> snap.chargeRateLabel
            }
            val voltText = if (snap.voltageMv > 0) String.format(Locale.US, "%.2fV", snap.voltageMv / 1000f) else "—"
            val currText = if (snap.currentMa > 0) "${snap.currentMa}mA" else "—"
            val tempText = snap.formatTemperature(false)

            val layoutRes = when {
                isLarge -> R.layout.widget_power_large
                isMedium -> R.layout.widget_power_medium
                else -> R.layout.widget_power
            }

            val views = RemoteViews(context.packageName, layoutRes).apply {
                setTextViewText(R.id.widget_status, statusText)
                setTextColor(R.id.widget_status, statusColor)
                setTextViewText(R.id.widget_watts, wattsText)
                setTextViewText(R.id.widget_percent, "${snap.percent}%")
                setTextViewText(R.id.widget_volt, voltText)
                setTextViewText(R.id.widget_curr, currText)
                setTextViewText(R.id.widget_temp, tempText)
                setOnClickPendingIntent(R.id.widget_root, openPi)
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

                if (isMedium || isLarge) {
                    val subRate = when {
                        snap.isFull -> snap.plugSource.label
                        !snap.isPlugged -> "On Battery"
                        else -> snap.chargeRateLabel
                    }
                    setTextViewText(R.id.widget_rate, subRate)
                    setProgressBar(R.id.widget_progress, 100, snap.percent, false)
                    setTextViewText(R.id.widget_health, snap.healthLabel)
                    setTextViewText(R.id.widget_mah, snap.chargeCounterMah?.let { "${it}mAh" } ?: "—")
                    if (snap.maxChargingVoltageMv != null || snap.maxChargingCurrentMa != null) {
                        val maxV = snap.maxChargingVoltageMv?.let { "${it / 1000}V" } ?: "—"
                        val maxA = snap.maxChargingCurrentMa?.let { String.format(Locale.US, "%.1fA", it / 1000f) } ?: "—"
                        setTextViewText(R.id.widget_slot3_label, "MAX")
                        setTextViewText(R.id.widget_max_rated, "$maxV · $maxA")
                    } else {
                        setTextViewText(R.id.widget_slot3_label, "TECH")
                        setTextViewText(R.id.widget_max_rated, snap.technology)
                    }
                    val footerLeft = snap.formattedEta ?: when {
                        snap.isFull -> "Charge complete"
                        snap.isCharging -> "Net cell input"
                        else -> "Net cell draw"
                    }
                    setTextViewText(R.id.widget_footer_left, footerLeft)
                    val timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
                    setTextViewText(R.id.widget_updated, "Updated $timeLabel")
                }

                if (isLarge) {
                    val pLabel = if (snap.isCharging) "CHARGING INPUT" else "POWER"
                    setTextViewText(R.id.widget_graph_watts_label, "$pLabel · ${String.format(Locale.US, "%.1f W", snap.estimatedWatts)}")
                    setTextViewText(R.id.widget_graph_curr_label, "CURRENT · ${snap.currentMa} mA")
                    setTextViewText(R.id.widget_graph_temp_label, "TEMP · ${snap.formatTemperature(false)}")

                    setImageViewBitmap(
                        R.id.widget_graph_watts,
                        PowerWidgetHistory.renderSparklineBitmap(
                            values = series.watts,
                            strokeHex = "#FF5C52",
                            fillHex = "#28FF5C52",
                            unitSuffix = "W"
                        )
                    )
                    setImageViewBitmap(
                        R.id.widget_graph_curr,
                        PowerWidgetHistory.renderSparklineBitmap(
                            values = series.currentMa,
                            strokeHex = "#34D399",
                            fillHex = "#2434D399",
                            unitSuffix = "mA"
                        )
                    )
                    setImageViewBitmap(
                        R.id.widget_graph_temp,
                        PowerWidgetHistory.renderSparklineBitmap(
                            values = series.tempC,
                            strokeHex = "#FFB05A",
                            fillHex = "#24FFB05A",
                            unitSuffix = "°C"
                        )
                    )
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
