package com.example.platform.battery

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class PowerSource(val label: String) {
    NONE("Battery"),
    AC("AC Adapter"),
    USB("USB"),
    WIRELESS("Wireless"),
    DOCK("Dock")
}

enum class BatteryChargeState(val label: String) {
    CHARGING("Charging"),
    FULL("Fully Charged"),
    DISCHARGING("On Battery"),
    NOT_CHARGING("Connected"),
    UNKNOWN("Status Unknown")
}

data class BatteryTelemetry(
    val percentage: Int = 100,
    val chargeState: BatteryChargeState = BatteryChargeState.DISCHARGING,
    val powerSource: PowerSource = PowerSource.NONE,
    val temperatureCelsius: Float? = null,
    val voltageVolts: Float? = null,
    val currentMilliamps: Int? = null,
    val estimatedWatts: Float? = null,
    val healthLabel: String = "Good",
    val technology: String? = null,
    val estimatedMinutesToFull: Int? = null
) {
    val isPluggedIn: Boolean
        get() = powerSource != PowerSource.NONE ||
            chargeState == BatteryChargeState.CHARGING ||
            chargeState == BatteryChargeState.FULL
}

object BatteryTelemetryParser {
    fun parseIntent(
        intent: Intent?,
        currentMicroAmps: Int? = null,
        chargeTimeRemainingMs: Long? = null
    ): BatteryTelemetry {
        if (intent == null) return BatteryTelemetry()

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 0

        val statusInt = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val chargeState = when (statusInt) {
            BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeState.CHARGING
            BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeState.FULL
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeState.DISCHARGING
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeState.NOT_CHARGING
            else -> BatteryChargeState.UNKNOWN
        }

        val pluggedInt = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val powerSource = when {
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> PowerSource.AC
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> PowerSource.USB
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> PowerSource.WIRELESS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (pluggedInt and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> PowerSource.DOCK
            else -> PowerSource.NONE
        }

        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            else -> "Normal"
        }
        val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }

        return computeTelemetry(
            level = level,
            scale = scale,
            chargeState = chargeState,
            powerSource = powerSource,
            tempTenths = tempTenths,
            voltageMv = voltageMv,
            healthLabel = healthLabel,
            technology = tech,
            currentMicroAmps = currentMicroAmps,
            chargeTimeRemainingMs = chargeTimeRemainingMs
        )
    }

    fun computeTelemetry(
        level: Int,
        scale: Int,
        chargeState: BatteryChargeState,
        powerSource: PowerSource,
        tempTenths: Int = Int.MIN_VALUE,
        voltageMv: Int = -1,
        healthLabel: String = "Good",
        technology: String? = null,
        currentMicroAmps: Int? = null,
        chargeTimeRemainingMs: Long? = null
    ): BatteryTelemetry {
        val safeScale = scale.coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / safeScale).roundToInt().coerceIn(0, 100) else 0
        val tempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1200) {
            tempTenths / 10f
        } else null
        val voltageV = if (voltageMv > 1000) voltageMv / 1000f else null

        val currentMa = currentMicroAmps
            ?.takeIf { it != Int.MIN_VALUE && it != 0 }
            ?.let { raw ->
                if (abs(raw) > 10_000) raw / 1000 else raw
            }

        val watts = if (voltageV != null && currentMa != null && abs(currentMa) in 50..15_000) {
            ((voltageV * abs(currentMa)) / 1000f * 10f).roundToInt() / 10f
        } else null

        val minsToFull = chargeTimeRemainingMs
            ?.takeIf { it > 0L && chargeState == BatteryChargeState.CHARGING }
            ?.let { (it / 60_000L).toInt().coerceAtLeast(1) }

        return BatteryTelemetry(
            percentage = pct,
            chargeState = chargeState,
            powerSource = powerSource,
            temperatureCelsius = tempC,
            voltageVolts = voltageV,
            currentMilliamps = currentMa,
            estimatedWatts = watts,
            healthLabel = healthLabel,
            technology = technology,
            estimatedMinutesToFull = minsToFull
        )
    }
}

class BatteryMonitor(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    sealed class PowerConnectionEvent {
        data class Connected(val telemetry: BatteryTelemetry) : PowerConnectionEvent()
        data class Disconnected(val telemetry: BatteryTelemetry) : PowerConnectionEvent()
    }

    private val _connectionEvents = kotlinx.coroutines.flow.MutableSharedFlow<PowerConnectionEvent>(extraBufferCapacity = 4)
    val connectionEvents: kotlinx.coroutines.flow.SharedFlow<PowerConnectionEvent> = _connectionEvents

    fun observeBattery(): Flow<BatteryTelemetry> = callbackFlow {
        fun readSnapshot(
            intent: Intent?,
            forceConnected: Boolean = false,
            forceDisconnected: Boolean = false
        ): BatteryTelemetry {
            val currentUa = runCatching {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            }.getOrNull()
            val remainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { batteryManager?.computeChargeTimeRemaining() }.getOrNull()
            } else null

            val parsed = BatteryTelemetryParser.parseIntent(intent, currentUa, remainingMs)
            return when {
                forceConnected -> parsed.copy(
                    chargeState = if (parsed.chargeState == BatteryChargeState.FULL) {
                        BatteryChargeState.FULL
                    } else {
                        BatteryChargeState.CHARGING
                    },
                    powerSource = if (parsed.powerSource == PowerSource.NONE) PowerSource.AC else parsed.powerSource
                )
                forceDisconnected -> parsed.copy(
                    chargeState = BatteryChargeState.DISCHARGING,
                    powerSource = PowerSource.NONE,
                    estimatedMinutesToFull = null
                )
                else -> parsed
            }
        }

        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        trySend(readSnapshot(sticky))

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        val latestSticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val snap = readSnapshot(latestSticky, forceConnected = true)
                        trySend(snap)
                        _connectionEvents.tryEmit(PowerConnectionEvent.Connected(snap))
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        val latestSticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val snap = readSnapshot(latestSticky, forceDisconnected = true)
                        trySend(snap)
                        _connectionEvents.tryEmit(PowerConnectionEvent.Disconnected(snap))
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        trySend(readSnapshot(intent))
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()

    fun postOptionalChargingNotification(telemetry: BatteryTelemetry) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHARGING_CHANNEL_ID,
                context.getString(R.string.charging_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.charging_channel_description)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_CHARGING_STUDIO, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            204,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = buildString {
            append("${telemetry.percentage}% · ${telemetry.powerSource.label}")
            telemetry.temperatureCelsius?.let { append(" · ${it}°C") }
        }

        val notification = NotificationCompat.Builder(context, CHARGING_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Charging Studio Ready")
            .setContentText(subtitle)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(CHARGING_NOTIFICATION_ID, notification)
    }

    fun dismissChargingNotification() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(CHARGING_NOTIFICATION_ID)
    }

    companion object {
        const val CHARGING_CHANNEL_ID = "minimal_charging_studio"
        const val CHARGING_NOTIFICATION_ID = 7021
        const val EXTRA_OPEN_CHARGING_STUDIO = "extra_open_charging_studio"
    }
}
