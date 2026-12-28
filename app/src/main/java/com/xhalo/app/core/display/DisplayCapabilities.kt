package com.xhalo.app.core.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Window
import android.view.WindowManager
import kotlin.math.roundToInt

data class DisplayCapabilities(
    val minRefreshHz: Float,
    val maxRefreshHz: Float,
    val supportedRatesHz: List<Int>,
    val lowestModeId: Int?,
    val supportsHdr: Boolean,
    val isLikelyNonLtpo: Boolean,
    val isLikelyHighFloorDisplay: Boolean
) {
    val summaryLabel: String
        get() {
            val min = minRefreshHz.roundToInt()
            val max = maxRefreshHz.roundToInt()
            return if (min == max) "${max} Hz" else "$min–$max Hz"
        }

    val recommendation: String
        get() = when {
            isLikelyHighFloorDisplay && !supportsHdr ->
                "This display floors at ${minRefreshHz.roundToInt()} Hz and has no HDR/OLED profile detected. StandBy requests the lowest supported rate to cut drain, but keeping the screen awake unplugged overnight can still use noticeable battery—plug in or enable LCD-safe sleep."
            isLikelyNonLtpo ->
                "Lowest supported refresh rate is ${minRefreshHz.roundToInt()} Hz (no 1–10 Hz LTPO). StandBy requests the lowest rate to save power; keep plugged in for overnight use."
            else ->
                "Low-refresh panel detected (${minRefreshHz.roundToInt()} Hz floor) — great for low-power bedside StandBy."
        }
}

object DisplayCapabilityHelper {

    fun inspect(context: Context): DisplayCapabilities {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
        if (display == null) {
            return DisplayCapabilities(
                minRefreshHz = 60f,
                maxRefreshHz = 60f,
                supportedRatesHz = listOf(60),
                lowestModeId = null,
                supportsHdr = false,
                isLikelyNonLtpo = true,
                isLikelyHighFloorDisplay = true
            )
        }

        val modes = display.supportedModes.orEmpty()
        val currentWidth = display.mode.physicalWidth
        val currentHeight = display.mode.physicalHeight
        val sameResModes = modes.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }.ifEmpty { modes.toList() }

        val lowestMode = sameResModes.minByOrNull { it.refreshRate }
        val maxRate = sameResModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
        val minRate = lowestMode?.refreshRate ?: display.refreshRate
        val distinctRates = sameResModes.map { it.refreshRate.roundToInt() }.distinct().sorted()

        val supportsHdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            display.isHdr && display.isHdrSdrRatioAvailable
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            @Suppress("DEPRECATION")
            display.hdrCapabilities?.supportedHdrTypes?.isNotEmpty() == true
        } else {
            false
        }

        return DisplayCapabilities(
            minRefreshHz = minRate,
            maxRefreshHz = maxRate,
            supportedRatesHz = distinctRates,
            lowestModeId = lowestMode?.modeId,
            supportsHdr = supportsHdr,
            isLikelyNonLtpo = minRate > 15f,
            isLikelyHighFloorDisplay = minRate >= 40f
        )
    }

    fun applyPreferredRefreshRate(window: Window?, useLowest: Boolean, caps: DisplayCapabilities) {
        val w = window ?: return
        val lp = w.attributes
        val targetModeId = if (useLowest && caps.lowestModeId != null) caps.lowestModeId else 0
        if (lp.preferredDisplayModeId != targetModeId) {
            lp.preferredDisplayModeId = targetModeId
            lp.preferredRefreshRate = if (useLowest) caps.minRefreshHz else 0f
            w.attributes = lp
        }
    }

    fun applyBrightness(window: Window?, brightness: Float) {
        val w = window ?: return
        val lp = w.attributes
        val clamped = if (brightness < 0f) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else {
            brightness.coerceIn(0.01f, 1.0f)
        }
        if (lp.screenBrightness != clamped) {
            lp.screenBrightness = clamped
            w.attributes = lp
        }
    }
}
