package com.xhalo.app

import android.app.Application
import com.xhalo.app.core.alarm.NextAlarmMonitor
import com.xhalo.app.core.battery.BatteryMonitor
import com.xhalo.app.core.data.SettingsRepository

class XHaloApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var alarmMonitor: NextAlarmMonitor
        private set
    lateinit var batteryMonitor: BatteryMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        alarmMonitor = NextAlarmMonitor(this)
        batteryMonitor = BatteryMonitor(this)
    }
}
