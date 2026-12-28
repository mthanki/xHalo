package com.xhalo.app.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.SystemClock
import com.xhalo.app.core.data.TapSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 100 Hz 3-axis accelerometer high-pass impulse detector for gentle tap-table-to-wake.
 * Uses full 3-axis vector delta (catches lateral AND vertical table taps!), calibrated down
 * to 0.04 m/s² so Ultra sensitivity triggers on virtually any vibration.
 */
class TableTapDetector(
    context: Context,
    private val onTapDetected: (peakDelta: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile
    private var baseThreshold = TapSensitivity.HIGH.thresholdMs2

    @Volatile
    private var useNoiseFloor = false

    @Volatile
    private var registered = false

    @Volatile
    private var suppressUntilMs = 0L

    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var noiseFloor = 0.02f
    private var lastTriggerMs = 0L
    private var initialized = false

    private val _liveDelta = MutableStateFlow(0f)
    val liveDelta: StateFlow<Float> = _liveDelta.asStateFlow()

    private val _lastPeakDelta = MutableStateFlow(0f)
    val lastPeakDelta: StateFlow<Float> = _lastPeakDelta.asStateFlow()

    private val _currentThreshold = MutableStateFlow(baseThreshold)
    val currentThreshold: StateFlow<Float> = _currentThreshold.asStateFlow()

    val isAvailable: Boolean get() = accelerometer != null

    val maxSupportedHz: Float
        get() = accelerometer?.minDelay?.takeIf { it > 0 }?.let { 1_000_000f / it } ?: 0f

    fun updateThreshold(thresholdMs2: Float, adaptiveFloor: Boolean) {
        baseThreshold = thresholdMs2.coerceIn(0.04f, 0.90f)
        useNoiseFloor = adaptiveFloor
        _currentThreshold.value = computeActiveThreshold()
    }

    fun updateFromSettings(sensitivity: TapSensitivity, overrideThreshold: Float?) {
        val target = overrideThreshold ?: sensitivity.thresholdMs2
        val adaptive = if (overrideThreshold != null) overrideThreshold >= 0.30f else sensitivity.useNoiseFloor
        updateThreshold(target, adaptive)
    }

    fun resetPeak() {
        _lastPeakDelta.value = 0f
    }

    fun suppressFor(durationMs: Long) {
        val until = SystemClock.elapsedRealtime() + durationMs
        if (until > suppressUntilMs) suppressUntilMs = until
    }

    fun start(initialGraceMs: Long = 350L) {
        if (registered || accelerometer == null) return
        initialized = false
        noiseFloor = 0.02f
        suppressFor(initialGraceMs)
        // 100 Hz (10,000 µs): catches short 10-25 ms table-knock impulses while staying safely below Android's 200 Hz permission limit.
        registered = sensorManager.registerListener(this, accelerometer, SAMPLING_PERIOD_US)
    }

    fun stop() {
        if (!registered) return
        sensorManager.unregisterListener(this)
        registered = false
        _liveDelta.value = 0f
    }

    private fun computeActiveThreshold(): Float {
        return if (useNoiseFloor) {
            max(baseThreshold, noiseFloor * 4.5f)
        } else {
            baseThreshold
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        if (!initialized) {
            gx = x
            gy = y
            gz = z
            initialized = true
            return
        }

        // High-pass 3-axis vector delta: captures lateral AND vertical table taps equally well!
        val dx = x - gx
        val dy = y - gy
        val dz = z - gz
        val delta = sqrt(dx * dx + dy * dy + dz * dz)

        // Track slow gravity vector (smooth EMA at 100 Hz)
        val alpha = 0.04f
        gx += alpha * dx
        gy += alpha * dy
        gz += alpha * dz

        val now = SystemClock.elapsedRealtime()
        val threshold = computeActiveThreshold()
        _liveDelta.value = delta
        _currentThreshold.value = threshold

        val isRingingOrInCall = audioManager.mode == AudioManager.MODE_RINGTONE ||
            audioManager.mode == AudioManager.MODE_IN_CALL ||
            audioManager.mode == AudioManager.MODE_IN_COMMUNICATION

        if (now < suppressUntilMs || isRingingOrInCall) {
            noiseFloor = (noiseFloor * 0.96f + delta.coerceAtMost(0.5f) * 0.04f).coerceIn(0.01f, 0.4f)
            return
        }

        if (delta > _lastPeakDelta.value) {
            _lastPeakDelta.value = delta
        }

        if (delta > threshold && (now - lastTriggerMs) > DEBOUNCE_MS) {
            lastTriggerMs = now
            onTapDetected(delta)
        } else {
            val capped = delta.coerceAtMost(threshold * 0.45f)
            noiseFloor = (noiseFloor * 0.96f + capped * 0.04f).coerceIn(0.01f, 0.35f)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val SAMPLING_PERIOD_US = 10_000 // 100 Hz
        private const val DEBOUNCE_MS = 450L
    }
}
