package com.example.platform.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R

data class WidgetProviderOption(
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val componentString: String,
    val minWidthDp: Int,
    val minHeightDp: Int
)

class MinimalWidgetHostManager(private val context: Context) {

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, HOST_ID)

    private var listening = false

    fun startListening() {
        if (listening) return
        runCatching {
            appWidgetHost.startListening()
            listening = true
        }
    }

    fun stopListening() {
        if (!listening) return
        runCatching {
            appWidgetHost.stopListening()
            listening = false
        }
    }

    fun discoverProviders(): List<WidgetProviderOption> {
        val pm = context.packageManager
        return runCatching {
            appWidgetManager.installedProviders.map { info ->
                val label = info.loadLabel(pm) ?: info.provider.shortClassName
                val appLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(info.provider.packageName)
                WidgetProviderOption(
                    providerInfo = info,
                    label = label,
                    appLabel = appLabel,
                    componentString = info.provider.flattenToString(),
                    minWidthDp = info.minWidth,
                    minHeightDp = info.minHeight
                )
            }.sortedWith(compareBy<WidgetProviderOption> { it.appLabel.lowercase() }.thenBy { it.label.lowercase() })
        }.getOrDefault(emptyList())
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun bindWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun buildBindPermissionIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun getWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createHostView(hostContext: Context, appWidgetId: Int, widthDp: Int, heightDp: Int): AppWidgetHostView? {
        val info = getWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            val view = appWidgetHost.createView(hostContext, appWidgetId, info)
            view.setAppWidget(appWidgetId, info)
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            view.updateAppWidgetOptions(options)
            view
        }.getOrNull()
    }

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    companion object {
        const val HOST_ID = 4096
    }
}

class MinimalClockBatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val batteryText = readBatterySummary(context)
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_minimal_clock_battery).apply {
                setTextViewText(R.id.widget_battery, batteryText)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_POWER_CONNECTED ||
            intent.action == Intent.ACTION_POWER_DISCONNECTED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MinimalClockBatteryWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    private fun readBatterySummary(context: Context): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
        val scale = (intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val pct = (level * 100) / scale
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING
        return if (charging) "⚡ $pct%" else "$pct%"
    }
}
