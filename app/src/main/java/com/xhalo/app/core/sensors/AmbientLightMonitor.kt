package com.xhalo.app.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Ambient light monitor with asymmetric hysteresis so OLED/LCD brightness shifts
 * or a brief glance from a lamp never cause red night mode flicker.
 */
class AmbientLightMonitor(
    context: Context,
    private val scope: CoroutineScope
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _ambientLux = MutableStateFlow<Float?>(null)
    val ambientLux: StateFlow<Float?> = _ambientLux.asStateFlow()

    private val _isDark = MutableStateFlow(false)
    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    @Volatile
    private var enterLux = 6f

    @Volatile
    private var exitLux = 16f

    private var registered = false
    private var pendingDarkState: Boolean? = null
    private var pendingSinceMs: Long = 0L
    private var hysteresisJob: Job? = null

    val isAvailable: Boolean get() = lightSensor != null

    fun setThreshold(enterThresholdLux: Float) {
        enterLux = enterThresholdLux.coerceIn(1f, 60f)
        exitLux = max(enterLux * 2.8f, enterLux + 8f)
        _ambientLux.value?.let { evaluateLux(it) }
    }

    fun start() {
        if (registered || lightSensor == null) return
        registered = sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        hysteresisJob?.cancel()
        hysteresisJob = null
        pendingDarkState = null
        if (!registered) return
        sensorManager.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_LIGHT) return
        val lux = event.values[0].coerceAtLeast(0f)
        _ambientLux.value = lux
        evaluateLux(lux)
    }

    private fun evaluateLux(lux: Float) {
        val currentDark = _isDark.value
        val desiredDark = when {
            !currentDark && lux <= enterLux -> true
            currentDark && lux >= exitLux -> false
            else -> currentDark
        }

        if (desiredDark == currentDark) {
            pendingDarkState = null
            hysteresisJob?.cancel()
            hysteresisJob = null
            return
        }

        if (pendingDarkState != desiredDark) {
            pendingDarkState = desiredDark
            pendingSinceMs = SystemClock.elapsedRealtime()
            hysteresisJob?.cancel()
            hysteresisJob = scope.launch {
                delay(HYSTERESIS_DURATION_MS)
                if (pendingDarkState == desiredDark) {
                    _isDark.value = desiredDark
                    pendingDarkState = null
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val HYSTERESIS_DURATION_MS = 3_000L
    }
}
