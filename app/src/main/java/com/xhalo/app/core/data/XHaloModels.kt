package com.xhalo.app.core.data

enum class ClockFace(val label: String, val subtitle: String) {
    STACKED("Stacked", "Bold HH / MM"),
    MINIMAL("Minimal", "Wide digital"),
    ANALOG("Analog", "Precision dial")
}

enum class NightModeOption(val label: String, val shortLabel: String) {
    AUTO_LUX("Auto (Ambient Lux)", "Auto"),
    ALWAYS_RED("Always Red", "Red"),
    ALWAYS_NORMAL("Always Normal", "Off")
}

/**
 * Real-world table-tap thresholds calibrated on RMX5261 (stk8329_acc at 100 Hz 3-axis).
 * Resting noise is ~0.04-0.06 m/s²; gentle desk knocks sit around 0.12-0.55 m/s².
 */
enum class TapSensitivity(val label: String, val thresholdMs2: Float, val useNoiseFloor: Boolean) {
    ULTRA("Ultra", 0.08f, false),
    HIGH("High", 0.18f, false),
    MEDIUM("Med", 0.34f, true),
    LOW("Low", 0.60f, true)
}

enum class IdleTimeout(val label: String, val seconds: Int?) {
    SEC_10("10 s", 10),
    SEC_20("20 s", 20),
    SEC_30("30 s", 30),
    SEC_60("60 s", 60),
    NEVER("Never", null)
}

enum class IdleStyle(val label: String, val subtitle: String, val overlayAlpha: Float) {
    BLACKOUT("Blackout", "Pure black screen", 1.0f),
    DIM_CLOCK("Dimmed", "Faintly visible clock", 0.78f)
}

enum class WidgetCardType(val label: String, val subtitle: String) {
    DATE("Date & Day", "Calendar day & mini month grid"),
    ALARM("Next Alarm", "Live native Clock alarm"),
    BATTERY("Battery & Power", "Charge %, watts, temp & ETA"),
    TIMER("Focus Timer", "Quick countdown & Pomodoro")
}

data class XHaloSettings(
    val defaultFace: ClockFace = ClockFace.STACKED,
    val use24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val idleTimeout: IdleTimeout = IdleTimeout.SEC_20,
    val idleStyle: IdleStyle = IdleStyle.DIM_CLOCK,
    val idleBrightness: Float = 0.04f,
    val activeBrightness: Float = 0.65f,
    val nightMode: NightModeOption = NightModeOption.AUTO_LUX,
    val nightLuxThreshold: Float = 6f,
    val tapTableToWake: Boolean = true,
    val tapSensitivity: TapSensitivity = TapSensitivity.HIGH,
    val tapThresholdOverride: Float? = null,
    val screenTapToWake: Boolean = true,
    val pixelShiftEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoLowRefreshRate: Boolean = true,
    val showNextAlarmBadge: Boolean = true,
    val sunriseGlowEnabled: Boolean = true,
    val sunriseLeadMinutes: Int = 5,
    val exitOnUnplug: Boolean = false,
    val autoLaunchWhileOpenLandscapeCharge: Boolean = true,
    val chargeLandscapeNotificationEnabled: Boolean = false,
    val useFahrenheit: Boolean = false,
    val showRawBatteryDebug: Boolean = false,
    val livePowerWidgetEnabled: Boolean = false,
    val standByLiveBatteryPoll: Boolean = false,
    val enabledCards: List<WidgetCardType> = listOf(
        WidgetCardType.DATE,
        WidgetCardType.ALARM,
        WidgetCardType.BATTERY,
        WidgetCardType.TIMER
    ),
    val cardOrder: List<WidgetCardType> = listOf(
        WidgetCardType.DATE,
        WidgetCardType.ALARM,
        WidgetCardType.BATTERY,
        WidgetCardType.TIMER
    ),
    val setupBannerDismissed: Boolean = false
) {
    val activeOrderedCards: List<WidgetCardType>
        get() = cardOrder.filter { it in enabledCards }.ifEmpty { listOf(WidgetCardType.DATE) }

    val effectiveTapThreshold: Float
        get() = (tapThresholdOverride ?: tapSensitivity.thresholdMs2).coerceIn(0.04f, 0.90f)
}
