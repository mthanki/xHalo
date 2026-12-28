package com.xhalo.app.core.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

enum class PlugSource(val label: String) {
    NONE("Battery"),
    AC("AC"),
    USB("USB"),
    WIRELESS("Wireless"),
    DOCK("Dock")
}

data class BatterySnapshot(
    val percent: Int = 0,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val plugSource: PlugSource = PlugSource.NONE,
    val temperatureC: Float = 0f,
    val voltageMv: Int = 0,
    val currentMa: Int = 0,
    val estimatedWatts: Float = 0f,
    val chargeEtaMinutes: Int? = null,
    val healthLabel: String = "Unknown",
    val technology: String = "Li-ion",
    val chargeCounterMah: Int? = null,
    val maxChargingCurrentMa: Int? = null,
    val maxChargingVoltageMv: Int? = null,
    val rawVoltage: Int = 0,
    val rawCurrent: Int = 0
) {
    val isPlugged: Boolean get() = plugSource != PlugSource.NONE

    val statusLabel: String
        get() = when {
            isFull && isPlugged -> "Full · ${plugSource.label}"
            isCharging -> "Charging · ${plugSource.label}"
            isPlugged -> "Plugged · ${plugSource.label}"
            else -> "On Battery"
        }

    val chargeRateLabel: String
        get() = when {
            isFull -> "Full"
            !isCharging && !isPlugged -> "Discharging"
            estimatedWatts >= 25f -> "Super Fast"
            estimatedWatts >= 14f -> "Fast Charge"
            estimatedWatts >= 5f -> "Standard"
            estimatedWatts >= 0.4f -> "Slow / Trickle"
            else -> "Connected"
        }

    val formattedEta: String?
        get() {
            val mins = chargeEtaMinutes ?: return null
            if (mins <= 0) return null
            val h = mins / 60
            val m = mins % 60
            return if (h > 0) "${h}h ${m}m to full" else "${m}m to full"
        }

    fun formatTemperature(useFahrenheit: Boolean): String {
        if (temperatureC <= 0f) return "—"
        return if (useFahrenheit) {
            val f = temperatureC * 9f / 5f + 32f
            String.format(java.util.Locale.US, "%.1f°F", f)
        } else {
            String.format(java.util.Locale.US, "%.1f°C", temperatureC)
        }
    }
}

class BatteryMonitor(private val context: Context) {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    fun readSnapshot(intent: Intent? = null): BatterySnapshot {
        val sticky = intent ?: context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky == null) return BatterySnapshot()

        val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val status = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val plugSource = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> PlugSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> PlugSource.WIRELESS
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> PlugSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> PlugSource.DOCK
            else -> PlugSource.NONE
        }

        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = sticky.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempC = rawTemp / 10f

        // Normalize OEM ROMs (ColorOS/realme/MTK) reporting EXTRA_VOLTAGE in Volts (e.g. 4) instead of mV (4000).
        val rawVoltage = sticky.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val voltageMv = when {
            rawVoltage in 1..25 -> rawVoltage * 1000
            rawVoltage > 25 -> rawVoltage
            else -> 0
        }

        val rawCurrent = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrDefault(0)
        val absCurrent = abs(rawCurrent)
        val currentMa = when {
            absCurrent == Int.MIN_VALUE || absCurrent == 0 -> 0
            absCurrent > 25_000 -> absCurrent / 1000
            else -> absCurrent
        }

        val watts = if (voltageMv > 0 && currentMa >= 40) {
            (voltageMv / 1000f) * (currentMa / 1000f)
        } else {
            0f
        }

        val etaMinutes = if (isCharging && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { batteryManager.computeChargeTimeRemaining() }
                .getOrDefault(-1L)
                .takeIf { it > 0L && it < 24L * 3600L * 1000L }
                ?.let { (it / 60_000L).toInt().coerceAtLeast(1) }
        } else {
            null
        }

        val healthLabel = when (sticky.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-volt"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }

        val tech = sticky.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Li-ion"

        val rawChargeCounter = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        }.getOrDefault(0)
        val chargeCounterMah = rawChargeCounter.takeIf { it > 0 }?.let { if (it > 20_000) it / 1000 else it }

        val maxCurrRaw = sticky.getIntExtra("max_charging_current", 0)
        val maxChargingCurrentMa = maxCurrRaw.takeIf { it > 0 }?.let { if (it > 25_000) it / 1000 else it }

        val maxVoltRaw = sticky.getIntExtra("max_charging_voltage", 0)
        val maxChargingVoltageMv = maxVoltRaw.takeIf { it > 0 }?.let { if (it > 100_000) it / 1000 else it }

        return BatterySnapshot(
            percent = percent,
            isCharging = isCharging,
            isFull = isFull,
            plugSource = plugSource,
            temperatureC = tempC,
            voltageMv = voltageMv,
            currentMa = currentMa,
            estimatedWatts = watts,
            chargeEtaMinutes = etaMinutes,
            healthLabel = healthLabel,
            technology = tech,
            chargeCounterMah = chargeCounterMah,
            maxChargingCurrentMa = maxChargingCurrentMa,
            maxChargingVoltageMv = maxChargingVoltageMv,
            rawVoltage = rawVoltage,
            rawCurrent = rawCurrent
        )
    }

    val batteryFlow: Flow<BatterySnapshot> = callbackFlow {
        trySend(readSnapshot())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readSnapshot(intent))
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
}
