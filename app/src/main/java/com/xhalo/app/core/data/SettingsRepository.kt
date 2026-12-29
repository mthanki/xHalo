package com.xhalo.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.xHaloDataStore: DataStore<Preferences> by preferencesDataStore(name = "xhalo_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_FACE = stringPreferencesKey("default_face")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val IDLE_TIMEOUT = stringPreferencesKey("idle_timeout")
        val IDLE_STYLE = stringPreferencesKey("idle_style")
        val IDLE_BRIGHTNESS = floatPreferencesKey("idle_brightness")
        val ACTIVE_BRIGHTNESS = floatPreferencesKey("active_brightness")
        val NIGHT_MODE = stringPreferencesKey("night_mode")
        val NIGHT_LUX_THRESHOLD = floatPreferencesKey("night_lux_threshold")
        val TAP_TABLE_TO_WAKE = booleanPreferencesKey("tap_table_to_wake")
        val TAP_SENSITIVITY = stringPreferencesKey("tap_sensitivity")
        val TAP_THRESHOLD_OVERRIDE = floatPreferencesKey("tap_threshold_override")
        val SCREEN_TAP_TO_WAKE = booleanPreferencesKey("screen_tap_to_wake")
        val PIXEL_SHIFT_ENABLED = booleanPreferencesKey("pixel_shift_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_LOW_REFRESH = booleanPreferencesKey("auto_low_refresh")
        val SHOW_NEXT_ALARM = booleanPreferencesKey("show_next_alarm")
        val SUNRISE_GLOW = booleanPreferencesKey("sunrise_glow")
        val SUNRISE_LEAD_MIN = intPreferencesKey("sunrise_lead_min")
        val EXIT_ON_UNPLUG = booleanPreferencesKey("exit_on_unplug")
        val AUTO_LAUNCH_OPEN_LANDSCAPE = booleanPreferencesKey("auto_launch_open_landscape")
        val CHARGE_LANDSCAPE_NOTIFY = booleanPreferencesKey("charge_landscape_notify")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val SHOW_RAW_BATTERY = booleanPreferencesKey("show_raw_battery")
        val LIVE_POWER_WIDGET = booleanPreferencesKey("live_power_widget")
        val STANDBY_LIVE_BATTERY_POLL = booleanPreferencesKey("standby_live_battery_poll")
        val ENABLED_CARDS = stringPreferencesKey("enabled_cards")
        val CARD_ORDER = stringPreferencesKey("card_order")
        val SETUP_DISMISSED = booleanPreferencesKey("setup_dismissed")
    }

    val settingsFlow: Flow<XHaloSettings> = context.xHaloDataStore.data.map { prefs ->
        val defaultOrder = WidgetCardType.entries.toList()
        val parsedOrder = prefs[Keys.CARD_ORDER]
            ?.split(",")
            ?.mapNotNull { token -> runCatching { WidgetCardType.valueOf(token) }.getOrNull() }
            ?.distinct()
            ?.let { saved -> saved + defaultOrder.filter { it !in saved } }
            ?: defaultOrder

        val parsedEnabled = prefs[Keys.ENABLED_CARDS]
            ?.split(",")
            ?.mapNotNull { token -> runCatching { WidgetCardType.valueOf(token) }.getOrNull() }
            ?.distinct()
            ?.ifEmpty { listOf(WidgetCardType.DATE) }
            ?: defaultOrder

        XHaloSettings(
            defaultFace = prefs[Keys.DEFAULT_FACE]
                ?.let { runCatching { ClockFace.valueOf(it) }.getOrNull() }
                ?: ClockFace.STACKED,
            use24Hour = prefs[Keys.USE_24_HOUR] ?: false,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: false,
            idleTimeout = prefs[Keys.IDLE_TIMEOUT]
                ?.let { runCatching { IdleTimeout.valueOf(it) }.getOrNull() }
                ?: IdleTimeout.SEC_20,
            idleStyle = prefs[Keys.IDLE_STYLE]
                ?.let { runCatching { IdleStyle.valueOf(it) }.getOrNull() }
                ?: IdleStyle.DIM_CLOCK,
            idleBrightness = (prefs[Keys.IDLE_BRIGHTNESS] ?: 0.04f).coerceIn(0.01f, 0.40f),
            activeBrightness = (prefs[Keys.ACTIVE_BRIGHTNESS] ?: 0.65f).coerceIn(0.08f, 1.0f),
            nightMode = prefs[Keys.NIGHT_MODE]
                ?.let { runCatching { NightModeOption.valueOf(it) }.getOrNull() }
                ?: NightModeOption.AUTO_LUX,
            nightLuxThreshold = (prefs[Keys.NIGHT_LUX_THRESHOLD] ?: 6f).coerceIn(2f, 40f),
            tapTableToWake = prefs[Keys.TAP_TABLE_TO_WAKE] ?: true,
            tapSensitivity = prefs[Keys.TAP_SENSITIVITY]
                ?.let { runCatching { TapSensitivity.valueOf(it) }.getOrNull() }
                ?: TapSensitivity.HIGH,
            tapThresholdOverride = prefs[Keys.TAP_THRESHOLD_OVERRIDE]?.coerceIn(0.04f, 0.90f),
            screenTapToWake = prefs[Keys.SCREEN_TAP_TO_WAKE] ?: true,
            pixelShiftEnabled = prefs[Keys.PIXEL_SHIFT_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoLowRefreshRate = prefs[Keys.AUTO_LOW_REFRESH] ?: true,
            showNextAlarmBadge = prefs[Keys.SHOW_NEXT_ALARM] ?: true,
            sunriseGlowEnabled = prefs[Keys.SUNRISE_GLOW] ?: true,
            sunriseLeadMinutes = (prefs[Keys.SUNRISE_LEAD_MIN] ?: 5).coerceIn(1, 20),
            exitOnUnplug = prefs[Keys.EXIT_ON_UNPLUG] ?: false,
            autoLaunchWhileOpenLandscapeCharge = prefs[Keys.AUTO_LAUNCH_OPEN_LANDSCAPE] ?: true,
            chargeLandscapeNotificationEnabled = prefs[Keys.CHARGE_LANDSCAPE_NOTIFY] ?: false,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
            showRawBatteryDebug = prefs[Keys.SHOW_RAW_BATTERY] ?: false,
            livePowerWidgetEnabled = prefs[Keys.LIVE_POWER_WIDGET] ?: false,
            standByLiveBatteryPoll = prefs[Keys.STANDBY_LIVE_BATTERY_POLL] ?: false,
            enabledCards = parsedEnabled,
            cardOrder = parsedOrder,
            setupBannerDismissed = prefs[Keys.SETUP_DISMISSED] ?: false
        )
    }

    suspend fun setDefaultFace(face: ClockFace) = edit { it[Keys.DEFAULT_FACE] = face.name }
    suspend fun setUse24Hour(value: Boolean) = edit { it[Keys.USE_24_HOUR] = value }
    suspend fun setShowSeconds(value: Boolean) = edit { it[Keys.SHOW_SECONDS] = value }
    suspend fun setIdleTimeout(timeout: IdleTimeout) = edit { it[Keys.IDLE_TIMEOUT] = timeout.name }
    suspend fun setIdleStyle(style: IdleStyle) = edit { it[Keys.IDLE_STYLE] = style.name }
    suspend fun setIdleBrightness(value: Float) = edit { it[Keys.IDLE_BRIGHTNESS] = value.coerceIn(0.01f, 0.40f) }
    suspend fun setActiveBrightness(value: Float) = edit { it[Keys.ACTIVE_BRIGHTNESS] = value.coerceIn(0.08f, 1.0f) }
    suspend fun setNightMode(mode: NightModeOption) = edit { it[Keys.NIGHT_MODE] = mode.name }
    suspend fun setNightLuxThreshold(lux: Float) = edit { it[Keys.NIGHT_LUX_THRESHOLD] = lux.coerceIn(2f, 40f) }
    suspend fun setTapTableToWake(value: Boolean) = edit { it[Keys.TAP_TABLE_TO_WAKE] = value }
    suspend fun setTapSensitivity(value: TapSensitivity) = edit {
        it[Keys.TAP_SENSITIVITY] = value.name
        it.remove(Keys.TAP_THRESHOLD_OVERRIDE)
    }
    suspend fun setTapThresholdOverride(value: Float?) = edit {
        if (value == null) it.remove(Keys.TAP_THRESHOLD_OVERRIDE)
        else it[Keys.TAP_THRESHOLD_OVERRIDE] = value.coerceIn(0.04f, 0.90f)
    }
    suspend fun setScreenTapToWake(value: Boolean) = edit { it[Keys.SCREEN_TAP_TO_WAKE] = value }
    suspend fun setPixelShiftEnabled(value: Boolean) = edit { it[Keys.PIXEL_SHIFT_ENABLED] = value }
    suspend fun setKeepScreenOn(value: Boolean) = edit { it[Keys.KEEP_SCREEN_ON] = value }
    suspend fun setAutoLowRefreshRate(value: Boolean) = edit { it[Keys.AUTO_LOW_REFRESH] = value }
    suspend fun setShowNextAlarmBadge(value: Boolean) = edit { it[Keys.SHOW_NEXT_ALARM] = value }
    suspend fun setSunriseGlowEnabled(value: Boolean) = edit { it[Keys.SUNRISE_GLOW] = value }
    suspend fun setSunriseLeadMinutes(minutes: Int) = edit { it[Keys.SUNRISE_LEAD_MIN] = minutes.coerceIn(1, 20) }
    suspend fun setExitOnUnplug(value: Boolean) = edit { it[Keys.EXIT_ON_UNPLUG] = value }
    suspend fun setAutoLaunchWhileOpenLandscapeCharge(value: Boolean) = edit { it[Keys.AUTO_LAUNCH_OPEN_LANDSCAPE] = value }
    suspend fun setChargeLandscapeNotificationEnabled(value: Boolean) = edit { it[Keys.CHARGE_LANDSCAPE_NOTIFY] = value }
    suspend fun setUseFahrenheit(value: Boolean) = edit { it[Keys.USE_FAHRENHEIT] = value }
    suspend fun setShowRawBatteryDebug(value: Boolean) = edit { it[Keys.SHOW_RAW_BATTERY] = value }
    suspend fun setLivePowerWidgetEnabled(value: Boolean) = edit { it[Keys.LIVE_POWER_WIDGET] = value }
    suspend fun setStandByLiveBatteryPoll(value: Boolean) = edit { it[Keys.STANDBY_LIVE_BATTERY_POLL] = value }
    suspend fun setSetupBannerDismissed(value: Boolean) = edit { it[Keys.SETUP_DISMISSED] = value }

    suspend fun toggleCard(card: WidgetCardType, enabled: Boolean) = edit { prefs ->
        val current = prefs[Keys.ENABLED_CARDS]
            ?.split(",")
            ?.mapNotNull { runCatching { WidgetCardType.valueOf(it) }.getOrNull() }
            ?.toMutableSet()
            ?: WidgetCardType.entries.toMutableSet()
        if (enabled) current.add(card) else if (current.size > 1) current.remove(card)
        prefs[Keys.ENABLED_CARDS] = current.joinToString(",") { it.name }
    }

    suspend fun moveCard(card: WidgetCardType, delta: Int) = edit { prefs ->
        val defaults = WidgetCardType.entries.toList()
        val order = prefs[Keys.CARD_ORDER]
            ?.split(",")
            ?.mapNotNull { runCatching { WidgetCardType.valueOf(it) }.getOrNull() }
            ?.distinct()
            ?.let { saved -> (saved + defaults.filter { it !in saved }).toMutableList() }
            ?: defaults.toMutableList()
        val idx = order.indexOf(card)
        val target = (idx + delta).coerceIn(0, order.lastIndex)
        if (idx in order.indices && target != idx) {
            order.removeAt(idx)
            order.add(target, card)
            prefs[Keys.CARD_ORDER] = order.joinToString(",") { it.name }
        }
    }

    suspend fun resetAll() = edit { it.clear() }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.xHaloDataStore.edit(block)
    }
}
