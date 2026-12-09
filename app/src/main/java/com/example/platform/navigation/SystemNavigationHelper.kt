package com.example.platform.navigation

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

enum class OsNavigationMode(val displayName: String) {
    GESTURES("Gesture Navigation"),
    TWO_BUTTON("2-Button Navigation"),
    THREE_BUTTON("3-Button Navigation")
}

/**
 * Inspects Android's live system navigation bar mode, detects OEMs (such as Xiaomi MIUI / HyperOS)
 * that automatically force 3-button navigation on third-party launchers, and launches the device's
 * native System Navigation or Accessibility Settings screens cleanly.
 */
object SystemNavigationHelper {

    fun detectOsNavigationMode(context: Context): OsNavigationMode {
        val raw = runCatching {
            Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0)
        }.getOrDefault(0)
        return when (raw) {
            2 -> OsNavigationMode.GESTURES
            1 -> OsNavigationMode.TWO_BUTTON
            else -> OsNavigationMode.THREE_BUTTON
        }
    }

    fun isXiaomiMiuiOrHyperOs(): Boolean {
        val mfr = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val display = Build.DISPLAY.orEmpty().lowercase()
        return mfr.contains("xiaomi") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco") ||
            display.contains("miui") ||
            display.contains("hyperos")
    }

    fun isNavigationAssistEnabled(context: Context): Boolean {
        if (MinimalNavigationAccessibilityService.isRunning) return true
        return runCatching {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val expected = ComponentName(
                context,
                MinimalNavigationAccessibilityService::class.java
            ).flattenToString()
            val expectedShort = ComponentName(
                context,
                MinimalNavigationAccessibilityService::class.java
            ).flattenToShortString()
            enabledServices.contains(expected, ignoreCase = true) ||
                enabledServices.contains(expectedShort, ignoreCase = true)
        }.getOrDefault(false)
    }

    /**
     * Opens the device's native System Navigation (Gestures vs 3-Buttons) settings page,
     * probing common AOSP, Nothing OS, Pixel, Xiaomi MIUI/HyperOS, and Samsung intents
     * before falling back cleanly to Display or Main Settings.
     */
    fun openSystemNavigationSettings(context: Context): Boolean {
        val candidates = listOf(
            // Standard Android 10–15 System Navigation Settings
            Intent("android.settings.SYSTEM_NAVIGATION_SETTINGS"),
            // Xiaomi MIUI / HyperOS Full-Screen Display & System Navigation
            Intent().setClassName(
                "com.android.settings",
                "com.android.settings.SubSettings"
            ).putExtra(":settings:show_fragment", "com.android.settings.gestures.SystemNavigationGestureSettings"),
            Intent().setClassName(
                "com.miui.home",
                "com.miui.home.settings.MiuiHomeSettingsActivity"
            ),
            Intent().setClassName(
                "com.android.settings",
                "com.android.settings.Settings\$NavigationBarSettingsActivity"
            ),
            // Samsung One UI Navigation Bar
            Intent().setClassName(
                "com.android.settings",
                "com.android.settings.Settings\$NavigationBarSettingsActivity"
            ),
            // Universal Android fallbacks
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun openAccessibilitySettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
