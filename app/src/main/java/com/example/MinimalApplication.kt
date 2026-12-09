package com.example

import android.app.Application
import com.example.core.database.MinimalDatabase
import com.example.core.preferences.MinimalPreferencesRepository
import com.example.platform.battery.BatteryMonitor
import com.example.platform.packages.InstalledAppsRepository
import com.example.platform.widgets.MinimalWidgetHostManager

class MinimalApplication : Application() {

    val database: MinimalDatabase by lazy { MinimalDatabase.getInstance(this) }
    val preferencesRepository: MinimalPreferencesRepository by lazy { MinimalPreferencesRepository(this) }
    val installedAppsRepository: InstalledAppsRepository by lazy { InstalledAppsRepository(this) }
    val batteryMonitor: BatteryMonitor by lazy { BatteryMonitor(this) }
    val widgetHostManager: MinimalWidgetHostManager by lazy { MinimalWidgetHostManager(this) }
}
