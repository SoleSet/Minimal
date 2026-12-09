package com.example.core.preferences

enum class MinimalThemeMode(val displayName: String) {
    PURE_BLACK_AMOLED("Pure Black AMOLED"),
    DARK_CHARCOAL("Dark Charcoal"),
    MINIMAL_LIGHT("Minimal Light"),
    CUSTOM_ACCENT("Custom Accent"),
    DYNAMIC_COLOR("Dynamic Color")
}

enum class AccentPreset(val displayName: String, val argb: Long) {
    MONOCHROME_WHITE("Pure White", 0xFFFFFFFF),
    SIGNAL_RED("Signal Red", 0xFFFF3B30),
    ACID_LIME("Acid Lime", 0xFFC8FF00),
    COBALT("Cobalt", 0xFF3B82F6),
    AMBER("Amber", 0xFFF59E0B),
    ICE_SILVER("Ice Silver", 0xFFD4D4D8)
}

enum class MinimalFontChoice(val displayName: String, val subtitle: String) {
    SPACE_GROTESK("Space Grotesk", "Geometric minimalist display"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", "Clean modern humanist"),
    JETBRAINS_MONO("JetBrains Mono", "Precision technical monospace"),
    SYNE("Syne", "Editorial bold architecture"),
    SYSTEM_DEFAULT("System Default", "Device native typeface")
}

enum class MinimalFontWeightOption(val displayName: String) {
    LIGHT("Light"),
    REGULAR("Regular"),
    MEDIUM("Medium"),
    SEMIBOLD("SemiBold")
}

enum class ClockStyle(val displayName: String) {
    EDITORIAL_SPLIT("Editorial Split"),
    MONO_MATRIX("Mono Matrix"),
    BOLD_MINIMAL("Bold Minimal"),
    COMPACT_INLINE("Compact Inline")
}

enum class IconShapeOption(val displayName: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded Square"),
    SQUIRCLE("Soft Squircle"),
    NONE("Hidden (Text Only)")
}

enum class IconStyleMode(val displayName: String) {
    MINIMAL_CUSTOM("MINIMAL Custom"),
    ADAPTIVE_MONO("Auto Minimal"),
    SYSTEM_MONOCHROME("System Mono"),
    SYSTEM_ORIGINAL("System Color")
}

enum class GestureAction(val displayName: String) {
    NONE("Disabled"),
    OPEN_APP_DRAWER("Open App List"),
    OPEN_SEARCH("Open Fast Search"),
    OPEN_CUSTOMIZATION("Customization Menu"),
    OPEN_SETTINGS("Minimal Settings"),
    OPEN_CHARGING_STUDIO("Charging Studio"),
    OPEN_LOCKSCREEN_COMPANION("Lock-Screen Companion"),
    OPEN_NOTIFICATIONS("Notification Hub"),
    OPEN_PRIVATE_VAULT("Private Vault"),
    EXPAND_QUICK_SETTINGS("System Quick Settings")
}

enum class NavigationBarPreference(val displayName: String) {
    GESTURES("Gestures"),
    BUTTONS("Buttons")
}

enum class WallpaperPreset(val displayName: String) {
    PURE_BLACK("Pure Black AMOLED"),
    OBSIDIAN_GRID("Obsidian Grid"),
    MONOCHROME_WAVE("Monochrome Wave"),
    LUNAR_ECLIPSE("Lunar Eclipse"),
    KINETIC_MATRIX("Kinetic Matrix"),
    LIQUID_AURORA("Liquid Aurora"),
    SYSTEM_LIVE("System Wallpaper"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class HomeSpacingPreset(val displayName: String, val itemSpacingDp: Int) {
    COMPACT("Compact", 6),
    BALANCED("Balanced", 12),
    AIRY("Airy", 18)
}

enum class NotificationBadgeStyle(val displayName: String) {
    OFF("Off"),
    MINIMAL_DOT("Minimal Dot"),
    COUNT("Numeric Count")
}

enum class ChargingAnimationStyle(val displayName: String, val description: String) {
    CIRCULAR("Circular Ring", "Precision segmented monochrome arc"),
    VERTICAL("Vertical Column", "Architectural energy bar fill"),
    TYPOGRAPHY_ONLY("Typography Only", "Pure oversized kinetic numerals"),
    MONOCHROME_MATRIX("Monochrome Matrix", "Geometric dot-matrix pulse")
}

enum class ChargingBackgroundStyle(val displayName: String) {
    PURE_BLACK("Pure Black AMOLED"),
    DARK_CHARCOAL("Dark Charcoal"),
    MATCH_WALLPAPER("Current Wallpaper")
}

enum class LockDateLayout(val displayName: String) {
    BELOW_CLOCK("Below Clock"),
    ABOVE_CLOCK("Above Clock"),
    COMPACT_PILL("Compact Top Pill")
}

data class MinimalPreferences(
    // 1. Appearance
    val themeMode: MinimalThemeMode = MinimalThemeMode.PURE_BLACK_AMOLED,
    val accentPreset: AccentPreset = AccentPreset.SIGNAL_RED,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.PURE_BLACK,
    val customWallpaperUri: String? = null,
    val wallpaperDimAlpha: Float = 0.28f,

    // 2. Home Screen
    val clockStyle: ClockStyle = ClockStyle.EDITORIAL_SPLIT,
    val use24HourClock: Boolean = false,
    val showClockSeconds: Boolean = false,
    val showDateOnHome: Boolean = true,
    val showBatteryPillOnHome: Boolean = true,
    val showRecentAppsOnHome: Boolean = true,
    val showWidgetsOnHome: Boolean = true,
    val showBuiltInClockBatteryWidget: Boolean = false,
    val homeSpacing: HomeSpacingPreset = HomeSpacingPreset.BALANCED,
    val showAlphabetRail: Boolean = true,

    // 3. Icons
    val iconStyleMode: IconStyleMode = IconStyleMode.MINIMAL_CUSTOM,
    val selectedIconPackPackage: String? = null,
    val iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    val iconSizeDp: Int = 34,
    val showAppLabels: Boolean = true,
    val monochromeIconTint: Boolean = true,

    // 4. Typography
    val uiFont: MinimalFontChoice = MinimalFontChoice.SPACE_GROTESK,
    val clockFont: MinimalFontChoice = MinimalFontChoice.SPACE_GROTESK,
    val fontScale: Float = 1.0f,
    val fontWeight: MinimalFontWeightOption = MinimalFontWeightOption.REGULAR,
    val letterSpacingEm: Float = 0.0f,

    // 5. Gestures & System Navigation
    val navigationMode: NavigationBarPreference = NavigationBarPreference.GESTURES,
    val mirrorNavButtons: Boolean = false,
    val hideSystemNavBarInGestureMode: Boolean = false,
    val enableSystemWideEdgeGestures: Boolean = true,
    val swipeUpAction: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.OPEN_CHARGING_STUDIO,
    val longPressAction: GestureAction = GestureAction.OPEN_CUSTOMIZATION,
    val swipeLeftAction: GestureAction = GestureAction.OPEN_NOTIFICATIONS,
    val swipeRightAction: GestureAction = GestureAction.OPEN_LOCKSCREEN_COMPANION,

    // 6. Search & Private Vault
    val autoShowSearchKeyboard: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val showPrivateVaultInDrawer: Boolean = true,

    // 7. Notifications
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.MINIMAL_DOT,
    val hideNotificationContent: Boolean = true,
    val enableLocalNotificationHistory: Boolean = false,

    // 8. Charging Studio
    val chargingAnimationStyle: ChargingAnimationStyle = ChargingAnimationStyle.CIRCULAR,
    val chargingAnimationSpeed: Float = 1.0f,
    val chargingBackground: ChargingBackgroundStyle = ChargingBackgroundStyle.PURE_BLACK,
    val chargingSoundEnabled: Boolean = false,
    val chargingVibrationEnabled: Boolean = true,
    val autoOpenChargingStudioInApp: Boolean = true,
    val chargingNotificationEnabled: Boolean = false,

    // 9. Lock-Screen & AOD Companion
    val lockClockStyle: ClockStyle = ClockStyle.BOLD_MINIMAL,
    val lockDateLayout: LockDateLayout = LockDateLayout.BELOW_CLOCK,
    val lockShowBattery: Boolean = true,
    val lockShowNotificationIcons: Boolean = true,
    val aodBurnInShiftEnabled: Boolean = true,
    val aodBrightnessLevel: Float = 0.85f,

    // 10. Performance
    val batteryConsciousMode: Boolean = false,
    val hapticsEnabled: Boolean = true
)

object MinimalBackupCodec {
    fun encodeToJson(prefs: MinimalPreferences): String {
        val entries = linkedMapOf<String, Any>(
            "schemaVersion" to 1,
            "app" to "Minimal",
            "themeMode" to prefs.themeMode.name,
            "accentPreset" to prefs.accentPreset.name,
            "wallpaperPreset" to prefs.wallpaperPreset.name,
            "wallpaperDimAlpha" to prefs.wallpaperDimAlpha,
            "clockStyle" to prefs.clockStyle.name,
            "use24HourClock" to prefs.use24HourClock,
            "showClockSeconds" to prefs.showClockSeconds,
            "showDateOnHome" to prefs.showDateOnHome,
            "showBatteryPillOnHome" to prefs.showBatteryPillOnHome,
            "showRecentAppsOnHome" to prefs.showRecentAppsOnHome,
            "showWidgetsOnHome" to prefs.showWidgetsOnHome,
            "showBuiltInClockBatteryWidget" to prefs.showBuiltInClockBatteryWidget,
            "homeSpacing" to prefs.homeSpacing.name,
            "showAlphabetRail" to prefs.showAlphabetRail,
            "iconStyleMode" to prefs.iconStyleMode.name,
            "iconShape" to prefs.iconShape.name,
            "iconSizeDp" to prefs.iconSizeDp,
            "showAppLabels" to prefs.showAppLabels,
            "monochromeIconTint" to prefs.monochromeIconTint,
            "uiFont" to prefs.uiFont.name,
            "clockFont" to prefs.clockFont.name,
            "fontScale" to prefs.fontScale,
            "fontWeight" to prefs.fontWeight.name,
            "letterSpacingEm" to prefs.letterSpacingEm,
            "navigationMode" to prefs.navigationMode.name,
            "mirrorNavButtons" to prefs.mirrorNavButtons,
            "hideSystemNavBarInGestureMode" to prefs.hideSystemNavBarInGestureMode,
            "enableSystemWideEdgeGestures" to prefs.enableSystemWideEdgeGestures,
            "swipeUpAction" to prefs.swipeUpAction.name,
            "swipeDownAction" to prefs.swipeDownAction.name,
            "doubleTapAction" to prefs.doubleTapAction.name,
            "longPressAction" to prefs.longPressAction.name,
            "swipeLeftAction" to prefs.swipeLeftAction.name,
            "swipeRightAction" to prefs.swipeRightAction.name,
            "autoShowSearchKeyboard" to prefs.autoShowSearchKeyboard,
            "saveSearchHistory" to prefs.saveSearchHistory,
            "showPrivateVaultInDrawer" to prefs.showPrivateVaultInDrawer,
            "notificationBadgeStyle" to prefs.notificationBadgeStyle.name,
            "hideNotificationContent" to prefs.hideNotificationContent,
            "enableLocalNotificationHistory" to prefs.enableLocalNotificationHistory,
            "chargingAnimationStyle" to prefs.chargingAnimationStyle.name,
            "chargingAnimationSpeed" to prefs.chargingAnimationSpeed,
            "chargingBackground" to prefs.chargingBackground.name,
            "chargingSoundEnabled" to prefs.chargingSoundEnabled,
            "chargingVibrationEnabled" to prefs.chargingVibrationEnabled,
            "autoOpenChargingStudioInApp" to prefs.autoOpenChargingStudioInApp,
            "chargingNotificationEnabled" to prefs.chargingNotificationEnabled,
            "lockClockStyle" to prefs.lockClockStyle.name,
            "lockDateLayout" to prefs.lockDateLayout.name,
            "lockShowBattery" to prefs.lockShowBattery,
            "lockShowNotificationIcons" to prefs.lockShowNotificationIcons,
            "aodBurnInShiftEnabled" to prefs.aodBurnInShiftEnabled,
            "aodBrightnessLevel" to prefs.aodBrightnessLevel,
            "batteryConsciousMode" to prefs.batteryConsciousMode,
            "hapticsEnabled" to prefs.hapticsEnabled
        )
        return buildString {
            appendLine("{")
            val iter = entries.entries.iterator()
            while (iter.hasNext()) {
                val (k, v) = iter.next()
                val formatted = when (v) {
                    is String -> "\"${v.replace("\\", "\\\\").replace("\"", "\\\"")}\""
                    else -> v.toString()
                }
                append("  \"$k\": $formatted")
                if (iter.hasNext()) append(",")
                appendLine()
            }
            append("}")
        }
    }

    fun decodeFromJson(raw: String): Result<MinimalPreferences> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("{") && trimmed.endsWith("}")) { "Invalid JSON object" }
        val map = HashMap<String, String>()
        val pairRegex = Regex("\"([A-Za-z0-9_]+)\"\\s*:\\s*(\"[^\"]*\"|true|false|-?[0-9]+(?:\\.[0-9]+)?)")
        pairRegex.findAll(trimmed).forEach { m ->
            val key = m.groupValues[1]
            val value = m.groupValues[2].removeSurrounding("\"")
            map[key] = value
        }
        require(map.isNotEmpty()) { "Empty JSON payload" }

        val d = MinimalPreferences()
        fun <T : Enum<T>> optEnum(key: String, default: T, values: Array<T>): T {
            val saved = map[key] ?: return default
            return values.firstOrNull { it.name == saved } ?: default
        }
        fun optBool(key: String, default: Boolean): Boolean =
            map[key]?.toBooleanStrictOrNull() ?: default
        fun optFloat(key: String, default: Float, min: Float, max: Float): Float =
            (map[key]?.toFloatOrNull() ?: default).coerceIn(min, max)
        fun optInt(key: String, default: Int, min: Int, max: Int): Int =
            (map[key]?.toIntOrNull() ?: default).coerceIn(min, max)

        MinimalPreferences(
            themeMode = optEnum("themeMode", d.themeMode, MinimalThemeMode.entries.toTypedArray()),
            accentPreset = optEnum("accentPreset", d.accentPreset, AccentPreset.entries.toTypedArray()),
            wallpaperPreset = optEnum("wallpaperPreset", d.wallpaperPreset, WallpaperPreset.entries.toTypedArray()),
            wallpaperDimAlpha = optFloat("wallpaperDimAlpha", d.wallpaperDimAlpha, 0f, 0.9f),
            clockStyle = optEnum("clockStyle", d.clockStyle, ClockStyle.entries.toTypedArray()),
            use24HourClock = optBool("use24HourClock", d.use24HourClock),
            showClockSeconds = optBool("showClockSeconds", d.showClockSeconds),
            showDateOnHome = optBool("showDateOnHome", d.showDateOnHome),
            showBatteryPillOnHome = optBool("showBatteryPillOnHome", d.showBatteryPillOnHome),
            showRecentAppsOnHome = optBool("showRecentAppsOnHome", d.showRecentAppsOnHome),
            showWidgetsOnHome = optBool("showWidgetsOnHome", d.showWidgetsOnHome),
            showBuiltInClockBatteryWidget = optBool("showBuiltInClockBatteryWidget", d.showBuiltInClockBatteryWidget),
            homeSpacing = optEnum("homeSpacing", d.homeSpacing, HomeSpacingPreset.entries.toTypedArray()),
            showAlphabetRail = optBool("showAlphabetRail", d.showAlphabetRail),
            iconStyleMode = optEnum("iconStyleMode", d.iconStyleMode, IconStyleMode.entries.toTypedArray()),
            iconShape = optEnum("iconShape", d.iconShape, IconShapeOption.entries.toTypedArray()),
            iconSizeDp = optInt("iconSizeDp", d.iconSizeDp, 22, 52),
            showAppLabels = optBool("showAppLabels", d.showAppLabels),
            monochromeIconTint = optBool("monochromeIconTint", d.monochromeIconTint),
            uiFont = optEnum("uiFont", d.uiFont, MinimalFontChoice.entries.toTypedArray()),
            clockFont = optEnum("clockFont", d.clockFont, MinimalFontChoice.entries.toTypedArray()),
            fontScale = optFloat("fontScale", d.fontScale, 0.85f, 1.3f),
            fontWeight = optEnum("fontWeight", d.fontWeight, MinimalFontWeightOption.entries.toTypedArray()),
            letterSpacingEm = optFloat("letterSpacingEm", d.letterSpacingEm, -0.04f, 0.12f),
            navigationMode = optEnum("navigationMode", d.navigationMode, NavigationBarPreference.entries.toTypedArray()),
            mirrorNavButtons = optBool("mirrorNavButtons", d.mirrorNavButtons),
            hideSystemNavBarInGestureMode = optBool("hideSystemNavBarInGestureMode", d.hideSystemNavBarInGestureMode),
            enableSystemWideEdgeGestures = optBool("enableSystemWideEdgeGestures", d.enableSystemWideEdgeGestures),
            swipeUpAction = optEnum("swipeUpAction", d.swipeUpAction, GestureAction.entries.toTypedArray()),
            swipeDownAction = optEnum("swipeDownAction", d.swipeDownAction, GestureAction.entries.toTypedArray()),
            doubleTapAction = optEnum("doubleTapAction", d.doubleTapAction, GestureAction.entries.toTypedArray()),
            longPressAction = optEnum("longPressAction", d.longPressAction, GestureAction.entries.toTypedArray()),
            swipeLeftAction = optEnum("swipeLeftAction", d.swipeLeftAction, GestureAction.entries.toTypedArray()),
            swipeRightAction = optEnum("swipeRightAction", d.swipeRightAction, GestureAction.entries.toTypedArray()),
            autoShowSearchKeyboard = optBool("autoShowSearchKeyboard", d.autoShowSearchKeyboard),
            saveSearchHistory = optBool("saveSearchHistory", d.saveSearchHistory),
            showPrivateVaultInDrawer = optBool("showPrivateVaultInDrawer", d.showPrivateVaultInDrawer),
            notificationBadgeStyle = optEnum("notificationBadgeStyle", d.notificationBadgeStyle, NotificationBadgeStyle.entries.toTypedArray()),
            hideNotificationContent = optBool("hideNotificationContent", d.hideNotificationContent),
            enableLocalNotificationHistory = optBool("enableLocalNotificationHistory", d.enableLocalNotificationHistory),
            chargingAnimationStyle = optEnum("chargingAnimationStyle", d.chargingAnimationStyle, ChargingAnimationStyle.entries.toTypedArray()),
            chargingAnimationSpeed = optFloat("chargingAnimationSpeed", d.chargingAnimationSpeed, 0.5f, 2.0f),
            chargingBackground = optEnum("chargingBackground", d.chargingBackground, ChargingBackgroundStyle.entries.toTypedArray()),
            chargingSoundEnabled = optBool("chargingSoundEnabled", d.chargingSoundEnabled),
            chargingVibrationEnabled = optBool("chargingVibrationEnabled", d.chargingVibrationEnabled),
            autoOpenChargingStudioInApp = optBool("autoOpenChargingStudioInApp", d.autoOpenChargingStudioInApp),
            chargingNotificationEnabled = optBool("chargingNotificationEnabled", d.chargingNotificationEnabled),
            lockClockStyle = optEnum("lockClockStyle", d.lockClockStyle, ClockStyle.entries.toTypedArray()),
            lockDateLayout = optEnum("lockDateLayout", d.lockDateLayout, LockDateLayout.entries.toTypedArray()),
            lockShowBattery = optBool("lockShowBattery", d.lockShowBattery),
            lockShowNotificationIcons = optBool("lockShowNotificationIcons", d.lockShowNotificationIcons),
            aodBurnInShiftEnabled = optBool("aodBurnInShiftEnabled", d.aodBurnInShiftEnabled),
            aodBrightnessLevel = optFloat("aodBrightnessLevel", d.aodBrightnessLevel, 0.35f, 1.0f),
            batteryConsciousMode = optBool("batteryConsciousMode", d.batteryConsciousMode),
            hapticsEnabled = optBool("hapticsEnabled", d.hapticsEnabled)
        )
    }
}
