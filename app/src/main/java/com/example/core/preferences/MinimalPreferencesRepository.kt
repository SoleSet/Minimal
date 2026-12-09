package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.minimalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "minimal_launcher_preferences"
)

class MinimalPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")

        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
        val SHOW_DATE_ON_HOME = booleanPreferencesKey("show_date_on_home")
        val SHOW_BATTERY_PILL = booleanPreferencesKey("show_battery_pill")
        val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
        val SHOW_WIDGETS_ON_HOME = booleanPreferencesKey("show_widgets_on_home")
        val SHOW_BUILTIN_WIDGET = booleanPreferencesKey("show_builtin_widget")
        val HOME_SPACING = stringPreferencesKey("home_spacing")
        val SHOW_ALPHABET_RAIL = booleanPreferencesKey("show_alphabet_rail")

        val ICON_STYLE_MODE = stringPreferencesKey("icon_style_mode")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val MONOCHROME_ICON_TINT = booleanPreferencesKey("monochrome_icon_tint")

        val UI_FONT = stringPreferencesKey("ui_font")
        val CLOCK_FONT = stringPreferencesKey("clock_font")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val FONT_WEIGHT = stringPreferencesKey("font_weight")
        val LETTER_SPACING = floatPreferencesKey("letter_spacing")

        val NAV_MODE = stringPreferencesKey("nav_mode")
        val MIRROR_NAV_BUTTONS = booleanPreferencesKey("mirror_nav_buttons")
        val HIDE_SYS_NAV_IN_GESTURE = booleanPreferencesKey("hide_sys_nav_in_gesture")
        val ENABLE_SYS_EDGE_GESTURES = booleanPreferencesKey("enable_sys_edge_gestures")
        val SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
        val SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
        val DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
        val LONG_PRESS = stringPreferencesKey("gesture_long_press")
        val SWIPE_LEFT = stringPreferencesKey("gesture_swipe_left")
        val SWIPE_RIGHT = stringPreferencesKey("gesture_swipe_right")

        val AUTO_SEARCH_KEYBOARD = booleanPreferencesKey("auto_search_keyboard")
        val SAVE_SEARCH_HISTORY = booleanPreferencesKey("save_search_history")
        val SHOW_PRIVATE_VAULT_IN_DRAWER = booleanPreferencesKey("show_private_vault_in_drawer")

        val NOTIF_BADGE_STYLE = stringPreferencesKey("notif_badge_style")
        val HIDE_NOTIF_CONTENT = booleanPreferencesKey("hide_notif_content")
        val ENABLE_NOTIF_HISTORY = booleanPreferencesKey("enable_notif_history")

        val CHARGING_STYLE = stringPreferencesKey("charging_style")
        val CHARGING_SPEED = floatPreferencesKey("charging_speed")
        val CHARGING_BG = stringPreferencesKey("charging_bg")
        val CHARGING_SOUND = booleanPreferencesKey("charging_sound")
        val CHARGING_VIBRATION = booleanPreferencesKey("charging_vibration")
        val AUTO_OPEN_CHARGING = booleanPreferencesKey("auto_open_charging")
        val CHARGING_NOTIFICATION = booleanPreferencesKey("charging_notification")

        val LOCK_CLOCK_STYLE = stringPreferencesKey("lock_clock_style")
        val LOCK_DATE_LAYOUT = stringPreferencesKey("lock_date_layout")
        val LOCK_SHOW_BATTERY = booleanPreferencesKey("lock_show_battery")
        val LOCK_SHOW_NOTIF_ICONS = booleanPreferencesKey("lock_show_notif_icons")
        val AOD_SHIFT = booleanPreferencesKey("aod_shift")
        val AOD_BRIGHTNESS = floatPreferencesKey("aod_brightness")

        val BATTERY_CONSCIOUS = booleanPreferencesKey("battery_conscious")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val preferencesFlow: Flow<MinimalPreferences> = context.minimalDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { p -> mapPreferences(p) }

    suspend fun currentPreferences(): MinimalPreferences = preferencesFlow.first()

    suspend fun update(transform: (MinimalPreferences) -> MinimalPreferences) {
        val updated = transform(currentPreferences())
        writeAll(updated)
    }

    suspend fun resetToDefaults() {
        context.minimalDataStore.edit { it.clear() }
    }

    suspend fun exportBackupJson(): String = MinimalBackupCodec.encodeToJson(currentPreferences())

    suspend fun importBackupJson(json: String): Result<MinimalPreferences> {
        val parsed = MinimalBackupCodec.decodeFromJson(json)
        parsed.onSuccess { writeAll(it) }
        return parsed
    }

    private suspend fun writeAll(prefs: MinimalPreferences) {
        context.minimalDataStore.edit { p: MutablePreferences ->
            p[Keys.THEME_MODE] = prefs.themeMode.name
            p[Keys.ACCENT_PRESET] = prefs.accentPreset.name
            p[Keys.WALLPAPER_PRESET] = prefs.wallpaperPreset.name
            if (prefs.customWallpaperUri != null) {
                p[Keys.CUSTOM_WALLPAPER_URI] = prefs.customWallpaperUri
            } else {
                p.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
            p[Keys.WALLPAPER_DIM_ALPHA] = prefs.wallpaperDimAlpha

            p[Keys.CLOCK_STYLE] = prefs.clockStyle.name
            p[Keys.USE_24H_CLOCK] = prefs.use24HourClock
            p[Keys.SHOW_CLOCK_SECONDS] = prefs.showClockSeconds
            p[Keys.SHOW_DATE_ON_HOME] = prefs.showDateOnHome
            p[Keys.SHOW_BATTERY_PILL] = prefs.showBatteryPillOnHome
            p[Keys.SHOW_RECENT_APPS] = prefs.showRecentAppsOnHome
            p[Keys.SHOW_WIDGETS_ON_HOME] = prefs.showWidgetsOnHome
            p[Keys.SHOW_BUILTIN_WIDGET] = prefs.showBuiltInClockBatteryWidget
            p[Keys.HOME_SPACING] = prefs.homeSpacing.name
            p[Keys.SHOW_ALPHABET_RAIL] = prefs.showAlphabetRail

            p[Keys.ICON_STYLE_MODE] = prefs.iconStyleMode.name
            if (prefs.selectedIconPackPackage != null) {
                p[Keys.ICON_PACK_PACKAGE] = prefs.selectedIconPackPackage
            } else {
                p.remove(Keys.ICON_PACK_PACKAGE)
            }
            p[Keys.ICON_SHAPE] = prefs.iconShape.name
            p[Keys.ICON_SIZE_DP] = prefs.iconSizeDp
            p[Keys.SHOW_APP_LABELS] = prefs.showAppLabels
            p[Keys.MONOCHROME_ICON_TINT] = prefs.monochromeIconTint

            p[Keys.UI_FONT] = prefs.uiFont.name
            p[Keys.CLOCK_FONT] = prefs.clockFont.name
            p[Keys.FONT_SCALE] = prefs.fontScale
            p[Keys.FONT_WEIGHT] = prefs.fontWeight.name
            p[Keys.LETTER_SPACING] = prefs.letterSpacingEm

            p[Keys.NAV_MODE] = prefs.navigationMode.name
            p[Keys.MIRROR_NAV_BUTTONS] = prefs.mirrorNavButtons
            p[Keys.HIDE_SYS_NAV_IN_GESTURE] = prefs.hideSystemNavBarInGestureMode
            p[Keys.ENABLE_SYS_EDGE_GESTURES] = prefs.enableSystemWideEdgeGestures
            p[Keys.SWIPE_UP] = prefs.swipeUpAction.name
            p[Keys.SWIPE_DOWN] = prefs.swipeDownAction.name
            p[Keys.DOUBLE_TAP] = prefs.doubleTapAction.name
            p[Keys.LONG_PRESS] = prefs.longPressAction.name
            p[Keys.SWIPE_LEFT] = prefs.swipeLeftAction.name
            p[Keys.SWIPE_RIGHT] = prefs.swipeRightAction.name

            p[Keys.AUTO_SEARCH_KEYBOARD] = prefs.autoShowSearchKeyboard
            p[Keys.SAVE_SEARCH_HISTORY] = prefs.saveSearchHistory
            p[Keys.SHOW_PRIVATE_VAULT_IN_DRAWER] = prefs.showPrivateVaultInDrawer

            p[Keys.NOTIF_BADGE_STYLE] = prefs.notificationBadgeStyle.name
            p[Keys.HIDE_NOTIF_CONTENT] = prefs.hideNotificationContent
            p[Keys.ENABLE_NOTIF_HISTORY] = prefs.enableLocalNotificationHistory

            p[Keys.CHARGING_STYLE] = prefs.chargingAnimationStyle.name
            p[Keys.CHARGING_SPEED] = prefs.chargingAnimationSpeed
            p[Keys.CHARGING_BG] = prefs.chargingBackground.name
            p[Keys.CHARGING_SOUND] = prefs.chargingSoundEnabled
            p[Keys.CHARGING_VIBRATION] = prefs.chargingVibrationEnabled
            p[Keys.AUTO_OPEN_CHARGING] = prefs.autoOpenChargingStudioInApp
            p[Keys.CHARGING_NOTIFICATION] = prefs.chargingNotificationEnabled

            p[Keys.LOCK_CLOCK_STYLE] = prefs.lockClockStyle.name
            p[Keys.LOCK_DATE_LAYOUT] = prefs.lockDateLayout.name
            p[Keys.LOCK_SHOW_BATTERY] = prefs.lockShowBattery
            p[Keys.LOCK_SHOW_NOTIF_ICONS] = prefs.lockShowNotificationIcons
            p[Keys.AOD_SHIFT] = prefs.aodBurnInShiftEnabled
            p[Keys.AOD_BRIGHTNESS] = prefs.aodBrightnessLevel

            p[Keys.BATTERY_CONSCIOUS] = prefs.batteryConsciousMode
            p[Keys.HAPTICS_ENABLED] = prefs.hapticsEnabled
        }
    }

    private fun mapPreferences(p: Preferences): MinimalPreferences {
        val d = MinimalPreferences()
        fun <T : Enum<T>> readEnum(key: Preferences.Key<String>, default: T, entries: List<T>): T {
            val saved = p[key] ?: return default
            return entries.firstOrNull { it.name == saved } ?: default
        }
        return MinimalPreferences(
            themeMode = readEnum(Keys.THEME_MODE, d.themeMode, MinimalThemeMode.entries),
            accentPreset = readEnum(Keys.ACCENT_PRESET, d.accentPreset, AccentPreset.entries),
            wallpaperPreset = readEnum(Keys.WALLPAPER_PRESET, d.wallpaperPreset, WallpaperPreset.entries),
            customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI],
            wallpaperDimAlpha = p[Keys.WALLPAPER_DIM_ALPHA] ?: d.wallpaperDimAlpha,

            clockStyle = readEnum(Keys.CLOCK_STYLE, d.clockStyle, ClockStyle.entries),
            use24HourClock = p[Keys.USE_24H_CLOCK] ?: d.use24HourClock,
            showClockSeconds = p[Keys.SHOW_CLOCK_SECONDS] ?: d.showClockSeconds,
            showDateOnHome = p[Keys.SHOW_DATE_ON_HOME] ?: d.showDateOnHome,
            showBatteryPillOnHome = p[Keys.SHOW_BATTERY_PILL] ?: d.showBatteryPillOnHome,
            showRecentAppsOnHome = p[Keys.SHOW_RECENT_APPS] ?: d.showRecentAppsOnHome,
            showWidgetsOnHome = p[Keys.SHOW_WIDGETS_ON_HOME] ?: d.showWidgetsOnHome,
            showBuiltInClockBatteryWidget = p[Keys.SHOW_BUILTIN_WIDGET] ?: d.showBuiltInClockBatteryWidget,
            homeSpacing = readEnum(Keys.HOME_SPACING, d.homeSpacing, HomeSpacingPreset.entries),
            showAlphabetRail = p[Keys.SHOW_ALPHABET_RAIL] ?: d.showAlphabetRail,

            iconStyleMode = readEnum(Keys.ICON_STYLE_MODE, d.iconStyleMode, IconStyleMode.entries),
            selectedIconPackPackage = p[Keys.ICON_PACK_PACKAGE],
            iconShape = readEnum(Keys.ICON_SHAPE, d.iconShape, IconShapeOption.entries),
            iconSizeDp = p[Keys.ICON_SIZE_DP] ?: d.iconSizeDp,
            showAppLabels = p[Keys.SHOW_APP_LABELS] ?: d.showAppLabels,
            monochromeIconTint = p[Keys.MONOCHROME_ICON_TINT] ?: d.monochromeIconTint,

            uiFont = readEnum(Keys.UI_FONT, d.uiFont, MinimalFontChoice.entries),
            clockFont = readEnum(Keys.CLOCK_FONT, d.clockFont, MinimalFontChoice.entries),
            fontScale = p[Keys.FONT_SCALE] ?: d.fontScale,
            fontWeight = readEnum(Keys.FONT_WEIGHT, d.fontWeight, MinimalFontWeightOption.entries),
            letterSpacingEm = p[Keys.LETTER_SPACING] ?: d.letterSpacingEm,

            navigationMode = readEnum(Keys.NAV_MODE, d.navigationMode, NavigationBarPreference.entries),
            mirrorNavButtons = p[Keys.MIRROR_NAV_BUTTONS] ?: d.mirrorNavButtons,
            hideSystemNavBarInGestureMode = p[Keys.HIDE_SYS_NAV_IN_GESTURE] ?: d.hideSystemNavBarInGestureMode,
            enableSystemWideEdgeGestures = p[Keys.ENABLE_SYS_EDGE_GESTURES] ?: d.enableSystemWideEdgeGestures,
            swipeUpAction = readEnum(Keys.SWIPE_UP, d.swipeUpAction, GestureAction.entries),
            swipeDownAction = readEnum(Keys.SWIPE_DOWN, d.swipeDownAction, GestureAction.entries),
            doubleTapAction = readEnum(Keys.DOUBLE_TAP, d.doubleTapAction, GestureAction.entries),
            longPressAction = readEnum(Keys.LONG_PRESS, d.longPressAction, GestureAction.entries),
            swipeLeftAction = readEnum(Keys.SWIPE_LEFT, d.swipeLeftAction, GestureAction.entries),
            swipeRightAction = readEnum(Keys.SWIPE_RIGHT, d.swipeRightAction, GestureAction.entries),

            autoShowSearchKeyboard = p[Keys.AUTO_SEARCH_KEYBOARD] ?: d.autoShowSearchKeyboard,
            saveSearchHistory = p[Keys.SAVE_SEARCH_HISTORY] ?: d.saveSearchHistory,
            showPrivateVaultInDrawer = p[Keys.SHOW_PRIVATE_VAULT_IN_DRAWER] ?: d.showPrivateVaultInDrawer,

            notificationBadgeStyle = readEnum(Keys.NOTIF_BADGE_STYLE, d.notificationBadgeStyle, NotificationBadgeStyle.entries),
            hideNotificationContent = p[Keys.HIDE_NOTIF_CONTENT] ?: d.hideNotificationContent,
            enableLocalNotificationHistory = p[Keys.ENABLE_NOTIF_HISTORY] ?: d.enableLocalNotificationHistory,

            chargingAnimationStyle = readEnum(Keys.CHARGING_STYLE, d.chargingAnimationStyle, ChargingAnimationStyle.entries),
            chargingAnimationSpeed = p[Keys.CHARGING_SPEED] ?: d.chargingAnimationSpeed,
            chargingBackground = readEnum(Keys.CHARGING_BG, d.chargingBackground, ChargingBackgroundStyle.entries),
            chargingSoundEnabled = p[Keys.CHARGING_SOUND] ?: d.chargingSoundEnabled,
            chargingVibrationEnabled = p[Keys.CHARGING_VIBRATION] ?: d.chargingVibrationEnabled,
            autoOpenChargingStudioInApp = p[Keys.AUTO_OPEN_CHARGING] ?: d.autoOpenChargingStudioInApp,
            chargingNotificationEnabled = p[Keys.CHARGING_NOTIFICATION] ?: d.chargingNotificationEnabled,

            lockClockStyle = readEnum(Keys.LOCK_CLOCK_STYLE, d.lockClockStyle, ClockStyle.entries),
            lockDateLayout = readEnum(Keys.LOCK_DATE_LAYOUT, d.lockDateLayout, LockDateLayout.entries),
            lockShowBattery = p[Keys.LOCK_SHOW_BATTERY] ?: d.lockShowBattery,
            lockShowNotificationIcons = p[Keys.LOCK_SHOW_NOTIF_ICONS] ?: d.lockShowNotificationIcons,
            aodBurnInShiftEnabled = p[Keys.AOD_SHIFT] ?: d.aodBurnInShiftEnabled,
            aodBrightnessLevel = p[Keys.AOD_BRIGHTNESS] ?: d.aodBrightnessLevel,

            batteryConsciousMode = p[Keys.BATTERY_CONSCIOUS] ?: d.batteryConsciousMode,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: d.hapticsEnabled
        )
    }
}
