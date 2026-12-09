package com.example.features.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.AccentPreset
import com.example.core.preferences.ClockStyle
import com.example.core.preferences.GestureAction
import com.example.core.preferences.HomeSpacingPreset
import com.example.core.preferences.IconShapeOption
import com.example.core.preferences.MinimalFontChoice
import com.example.core.preferences.MinimalFontWeightOption
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.MinimalThemeMode
import com.example.core.preferences.NotificationBadgeStyle
import com.example.core.preferences.WallpaperPreset
import com.example.features.launcher.LauncherDestination
import com.example.features.launcher.LauncherUiState
import com.example.platform.notifications.NotificationStateStore
import com.example.platform.packages.IconCacheStats
import com.example.platform.packages.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSectionDetailHost(
    section: SettingsSection,
    state: LauncherUiState,
    cacheStatsProvider: () -> IconCacheStats,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onNavigateDestination: (LauncherDestination) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onUnhideApp: (InstalledApp) -> Unit,
    onRefreshApps: () -> Unit,
    onClearIconCache: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearNotificationHistory: () -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String) -> Unit,
    onResetAll: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val prefs = state.preferences
    val extended = LocalMinimalColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persisted = com.example.platform.wallpaper.MinimalWallpaperHelper.persistPickedWallpaper(
                    context = context,
                    sourceUri = uri
                )
                if (persisted != null) {
                    onUpdatePreferences {
                        it.copy(
                            wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                            customWallpaperUri = persisted
                        )
                    }
                    onShowMessage("Custom wallpaper updated")
                } else {
                    onShowMessage("Could not load selected image")
                }
            }
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = onExportBackup()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                onShowMessage(if (ok) "Backup exported to JSON" else "Export failed")
            }
        }
    }

    val importDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw != null) onImportBackup(raw) else onShowMessage("Could not read backup file")
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("settings_detail_${section.name.lowercase()}")
    ) {
        when (section) {
            SettingsSection.APPEARANCE -> {
                SettingHeader("THEME MODE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalThemeMode.entries.forEach { mode ->
                        SettingChip(mode.displayName, prefs.themeMode == mode) {
                            onUpdatePreferences { it.copy(themeMode = mode) }
                        }
                    }
                }

                SettingHeader("SIGNAL ACCENT")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = prefs.accentPreset == preset
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (selected) 1.5.dp else 0.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else extended.hairline,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { onUpdatePreferences { it.copy(accentPreset = preset) } }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.argb))
                                    .border(0.5.dp, extended.hairline, CircleShape)
                            )
                            Text(preset.displayName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                SettingHeader("WALLPAPER GALLERY")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WallpaperPreset.entries.forEach { wp ->
                        val selected = prefs.wallpaperPreset == wp
                        val isCustom = wp == WallpaperPreset.CUSTOM_PHOTO
                        val cardPrefs = remember(wp, prefs.accentPreset, prefs.customWallpaperUri) {
                            prefs.copy(
                                wallpaperPreset = wp,
                                wallpaperDimAlpha = 0.12f
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 96.dp, height = 128.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (selected) 2.dp else 0.75.dp,
                                    color = if (selected) extended.signalAccent else extended.hairline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (isCustom) {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        onUpdatePreferences { it.copy(wallpaperPreset = wp) }
                                    }
                                }
                                .testTag("wallpaper_card_${wp.name.lowercase()}")
                        ) {
                            if (wp == WallpaperPreset.SYSTEM_LIVE) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                colors = listOf(Color(0xFF1A1E2E), Color(0xFF0E0F14), Color(0xFF221A24))
                                            )
                                        )
                                )
                            } else {
                                com.example.features.home.MinimalWallpaperLayer(
                                    preferences = cardPrefs,
                                    animateLiveWallpapers = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isCustom) "Pick Photo" else wp.displayName.replace(" AMOLED", ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) extended.signalAccent else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = com.example.platform.wallpaper.MinimalWallpaperHelper.applyWallpaperToSystem(
                                    context = context,
                                    preferences = prefs,
                                    flag = android.app.WallpaperManager.FLAG_SYSTEM
                                )
                                onShowMessage(if (ok) "Applied to Android Home wallpaper" else "Unable to apply system wallpaper")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Home Wall", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = com.example.platform.wallpaper.MinimalWallpaperHelper.applyWallpaperToSystem(
                                    context = context,
                                    preferences = prefs,
                                    flag = android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK
                                )
                                onShowMessage(if (ok) "Applied to Home & Lock screen" else "Unable to apply system wallpaper")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Both", maxLines = 1)
                    }
                }

                Text("Wallpaper Dimming (${(prefs.wallpaperDimAlpha * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.wallpaperDimAlpha,
                    onValueChange = { v -> onUpdatePreferences { it.copy(wallpaperDimAlpha = v) } },
                    valueRange = 0.0f..0.85f
                )
            }

            SettingsSection.HOME_SCREEN -> {
                SettingCard {
                    Text("Default Home Launcher", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (state.isDefaultLauncher) "MINIMAL is active as your default Android Home launcher."
                        else "MINIMAL is not yet set as your default Home app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onRequestSetDefaultLauncher,
                        modifier = Modifier.testTag("settings_set_default_home_btn")
                    ) {
                        Text(if (state.isDefaultLauncher) "Change Home App" else "Set MINIMAL as Default Home")
                    }
                }

                SettingHeader("CLOCK APPEARANCE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClockStyle.entries.forEach { style ->
                        SettingChip(style.displayName, prefs.clockStyle == style) {
                            onUpdatePreferences { it.copy(clockStyle = style) }
                        }
                    }
                }

                SettingHeader("HOME SPACING")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSpacingPreset.entries.forEach { spacing ->
                        SettingChip(spacing.displayName, prefs.homeSpacing == spacing) {
                            onUpdatePreferences { it.copy(homeSpacing = spacing) }
                        }
                    }
                }

                SettingToggle("24-Hour Clock Format", prefs.use24HourClock) { v ->
                    onUpdatePreferences { it.copy(use24HourClock = v) }
                }
                SettingToggle("Show Clock Seconds", prefs.showClockSeconds) { v ->
                    onUpdatePreferences { it.copy(showClockSeconds = v) }
                }
                SettingToggle("Show Date & Day", prefs.showDateOnHome) { v ->
                    onUpdatePreferences { it.copy(showDateOnHome = v) }
                }
                SettingToggle("Show Battery Pill", prefs.showBatteryPillOnHome) { v ->
                    onUpdatePreferences { it.copy(showBatteryPillOnHome = v) }
                }
                SettingToggle("Show Recent Apps Strip", prefs.showRecentAppsOnHome) { v ->
                    onUpdatePreferences { it.copy(showRecentAppsOnHome = v) }
                }
                SettingToggle("Show Alphabetical Wave Rail", prefs.showAlphabetRail) { v ->
                    onUpdatePreferences { it.copy(showAlphabetRail = v) }
                }
                SettingToggle("Show Pinned Widgets", prefs.showWidgetsOnHome) { v ->
                    onUpdatePreferences { it.copy(showWidgetsOnHome = v) }
                }
            }

            SettingsSection.APPLICATIONS -> {
                SettingCard {
                    Text("Indexed Applications: ${state.allApps.size}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Favorites: ${state.favoriteApps.size} · Vaulted: ${state.privateVaultApps.size} · Hidden: ${state.hiddenApps.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRefreshApps) {
                            Text("Re-index Apps")
                        }
                        Button(onClick = { onNavigateDestination(LauncherDestination.PrivateVault) }) {
                            Text("Open Private Vault")
                        }
                    }
                }

                SettingToggle("Show Private Vault in All Apps", prefs.showPrivateVaultInDrawer) { v ->
                    onUpdatePreferences { it.copy(showPrivateVaultInDrawer = v) }
                }
                SettingToggle("Auto-show Keyboard in Search", prefs.autoShowSearchKeyboard) { v ->
                    onUpdatePreferences { it.copy(autoShowSearchKeyboard = v) }
                }
                SettingToggle("Save Local Search History", prefs.saveSearchHistory) { v ->
                    onUpdatePreferences { it.copy(saveSearchHistory = v) }
                }

                SettingHeader("HIDDEN APPLICATIONS (${state.hiddenApps.size})")
                if (state.hiddenApps.isEmpty()) {
                    Text(
                        text = "No hidden apps. Long-press any app in All Apps to hide it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                } else {
                    state.hiddenApps.forEach { hiddenApp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.5.dp, extended.hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(hiddenApp.displayLabel, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onUnhideApp(hiddenApp) }) {
                                Text("Unhide")
                            }
                        }
                    }
                }
            }

            SettingsSection.ICONS -> {
                SettingHeader("LIVE ICON SHOWCASE")
                SettingCard {
                    val previewShape = when (prefs.iconShape) {
                        IconShapeOption.CIRCLE -> androidx.compose.foundation.shape.CircleShape
                        IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(8.dp)
                        IconShapeOption.SQUIRCLE -> RoundedCornerShape(12.dp)
                        IconShapeOption.NONE -> androidx.compose.foundation.shape.CircleShape
                    }
                    val showcaseIds = listOf(
                        "whatsapp" to "WhatsApp",
                        "game_freefire" to "Free Fire",
                        "game_pubg" to "PUBG",
                        "game_cod" to "COD",
                        "spotify" to "Spotify",
                        "instagram" to "Insta"
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        showcaseIds.forEach { (id, label) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                com.example.core.design.MinimalCustomIconBadge(
                                    appLabel = label,
                                    glyph = com.example.core.design.MinimalCustomIconCatalog.findById(id),
                                    shape = previewShape,
                                    iconSize = prefs.iconSizeDp.coerceIn(28, 44).dp
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.mutedText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = "Every installed app & game auto-matches a bespoke emblem or adaptive monochrome logo. Long-press any app → Custom icon to make a custom badge or pick a gallery photo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }

                SettingHeader("MINIMAL ICON STYLE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.core.preferences.IconStyleMode.entries.forEach { style ->
                        val active = prefs.selectedIconPackPackage == null && prefs.iconStyleMode == style
                        SettingChip(style.displayName, active) {
                            onUpdatePreferences {
                                it.copy(
                                    iconStyleMode = style,
                                    selectedIconPackPackage = null,
                                    monochromeIconTint = style == com.example.core.preferences.IconStyleMode.SYSTEM_MONOCHROME ||
                                        style == com.example.core.preferences.IconStyleMode.ADAPTIVE_MONO
                                )
                            }
                        }
                    }
                }

                if (state.iconPacks.isNotEmpty()) {
                    SettingHeader("THIRD-PARTY ICON PACKS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.iconPacks.forEach { pack ->
                            SettingChip(pack.label, prefs.selectedIconPackPackage == pack.packageName) {
                                onUpdatePreferences { it.copy(selectedIconPackPackage = pack.packageName) }
                            }
                        }
                    }
                }

                SettingHeader("ICON SHAPE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconShapeOption.entries.forEach { shape ->
                        SettingChip(shape.displayName, prefs.iconShape == shape) {
                            onUpdatePreferences { it.copy(iconShape = shape) }
                        }
                    }
                }

                Text("Icon Size (${prefs.iconSizeDp}dp)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.iconSizeDp.toFloat(),
                    onValueChange = { v -> onUpdatePreferences { it.copy(iconSizeDp = v.toInt()) } },
                    valueRange = 24f..48f
                )

                SettingToggle("Show App Labels on Home", prefs.showAppLabels) { v ->
                    onUpdatePreferences { it.copy(showAppLabels = v) }
                }
            }

            SettingsSection.TYPOGRAPHY -> {
                SettingCard {
                    Text(
                        text = "MINIMAL DESIGN 09:41",
                        fontFamily = extended.clockFontFamily,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Live preview of your chosen typeface, weight, scale and spacing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.mutedText
                    )
                }

                SettingHeader("INTERFACE FONT")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalFontChoice.entries.forEach { font ->
                        SettingChip(font.displayName, prefs.uiFont == font) {
                            onUpdatePreferences { it.copy(uiFont = font) }
                        }
                    }
                }

                SettingHeader("CLOCK FONT")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalFontChoice.entries.forEach { font ->
                        SettingChip(font.displayName, prefs.clockFont == font) {
                            onUpdatePreferences { it.copy(clockFont = font) }
                        }
                    }
                }

                SettingHeader("FONT WEIGHT")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalFontWeightOption.entries.forEach { w ->
                        SettingChip(w.displayName, prefs.fontWeight == w) {
                            onUpdatePreferences { it.copy(fontWeight = w) }
                        }
                    }
                }

                Text("Font Scale (${String.format("%.0f%%", prefs.fontScale * 100)})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.fontScale,
                    onValueChange = { v -> onUpdatePreferences { it.copy(fontScale = v) } },
                    valueRange = 0.85f..1.25f
                )

                Text("Letter Spacing (${String.format("%.2fem", prefs.letterSpacingEm)})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.letterSpacingEm,
                    onValueChange = { v -> onUpdatePreferences { it.copy(letterSpacingEm = v) } },
                    valueRange = -0.02f..0.10f
                )
            }

            SettingsSection.GESTURES -> {
                com.example.platform.navigation.SystemNavigationPickerSection(
                    prefs = prefs,
                    onUpdatePreferences = onUpdatePreferences,
                    onShowMessage = onShowMessage
                )
                HorizontalDivider(color = extended.hairline)
                SettingHeader("HOME SCREEN SWIPE SHORTCUTS")
                Text(
                    text = "Edge gestures (left/right back & bottom home bar) are automatically excluded so Android navigation never conflicts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )
                GestureSelectorBlock("Swipe Up", prefs.swipeUpAction) { a ->
                    onUpdatePreferences { it.copy(swipeUpAction = a) }
                }
                GestureSelectorBlock("Swipe Down", prefs.swipeDownAction) { a ->
                    onUpdatePreferences { it.copy(swipeDownAction = a) }
                }
                GestureSelectorBlock("Double Tap Home", prefs.doubleTapAction) { a ->
                    onUpdatePreferences { it.copy(doubleTapAction = a) }
                }
                GestureSelectorBlock("Long Press Home", prefs.longPressAction) { a ->
                    onUpdatePreferences { it.copy(longPressAction = a) }
                }
                GestureSelectorBlock("Swipe Left", prefs.swipeLeftAction) { a ->
                    onUpdatePreferences { it.copy(swipeLeftAction = a) }
                }
                GestureSelectorBlock("Swipe Right", prefs.swipeRightAction) { a ->
                    onUpdatePreferences { it.copy(swipeRightAction = a) }
                }
            }

            SettingsSection.NOTIFICATIONS -> {
                SettingCard {
                    Text(
                        text = if (state.isNotificationAccessGranted) "Notification Access: Authorized"
                        else "Notification Access: Not Enabled (Opt-In)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Strictly on-device. Never reads or transmits notification data externally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { NotificationStateStore.openNotificationAccessSettings(context) }) {
                            Text("System Access")
                        }
                        OutlinedButton(onClick = { onNavigateDestination(LauncherDestination.NotificationHub) }) {
                            Text("Open Hub")
                        }
                    }
                }

                SettingHeader("BADGE STYLE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotificationBadgeStyle.entries.forEach { style ->
                        SettingChip(style.displayName, prefs.notificationBadgeStyle == style) {
                            onUpdatePreferences { it.copy(notificationBadgeStyle = style) }
                        }
                    }
                }

                SettingToggle("Mask Notification Text (Privacy)", prefs.hideNotificationContent) { v ->
                    onUpdatePreferences { it.copy(hideNotificationContent = v) }
                }
                SettingToggle("Local Notification History", prefs.enableLocalNotificationHistory) { v ->
                    onUpdatePreferences { it.copy(enableLocalNotificationHistory = v) }
                }
            }

            SettingsSection.PERFORMANCE -> {
                val stats = remember(state.allApps.size) { cacheStatsProvider() }
                SettingCard {
                    Text("Icon LRU Cache Telemetry", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Cached: ${stats.cachedCount}/${stats.maxCapacity} · Hits: ${stats.hitCount} · Misses: ${stats.missCount}",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onClearIconCache) {
                        Text("Clear Icon Cache")
                    }
                }

                SettingToggle("Battery-Conscious Mode (Reduced Motion)", prefs.batteryConsciousMode) { v ->
                    onUpdatePreferences { it.copy(batteryConsciousMode = v) }
                }
                SettingToggle("Tactile Haptic Feedback", prefs.hapticsEnabled) { v ->
                    onUpdatePreferences { it.copy(hapticsEnabled = v) }
                }

                SettingCard {
                    Text("Zero-Polling Architecture", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Battery monitoring uses event-driven BroadcastReceivers only while active. App discovery uses LauncherApps.Callback with zero background wake locks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }
            }

            SettingsSection.PRIVACY -> {
                SettingCard {
                    Text("Privacy-First Guarantees", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    PrivacyAuditRow("INTERNET permission", "NOT DECLARED (100% Offline)")
                    PrivacyAuditRow("Analytics / Telemetry SDKs", "NONE")
                    PrivacyAuditRow("Installed Apps Query", "Local launcher index only")
                    PrivacyAuditRow("Notification Listener", if (state.isNotificationAccessGranted) "Opted-in (Local only)" else "Off by default")
                    PrivacyAuditRow("Storage Access", "Zero-permission Photo Picker & SAF")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.weight(1f)) {
                        Text("Clear Search Logs")
                    }
                    OutlinedButton(onClick = onClearNotificationHistory, modifier = Modifier.weight(1f)) {
                        Text("Clear Notif Logs")
                    }
                }
            }

            SettingsSection.BACKUP_RESTORE -> {
                var confirmReset by remember { mutableStateOf(false) }

                SettingCard {
                    Text("Local JSON Backup (Storage Access Framework)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Export or restore all MINIMAL appearance, typography, gesture, and studio preferences without broad storage permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportDocLauncher.launch("minimal_backup.json") },
                            modifier = Modifier.testTag("export_backup_btn")
                        ) {
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { importDocLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.testTag("import_backup_btn")
                        ) {
                            Text("Import JSON")
                        }
                    }
                }

                SettingCard {
                    Text("Factory Reset", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Restore all MINIMAL settings to Pure Black AMOLED defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { confirmReset = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("reset_defaults_btn")
                    ) {
                        Text("Reset All Settings")
                    }
                }

                if (confirmReset) {
                    AlertDialog(
                        onDismissRequest = { confirmReset = false },
                        title = { Text("Reset MINIMAL to Defaults?") },
                        text = { Text("All theme, typography, gesture, and Charging Studio preferences will return to their initial values.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmReset = false
                                onResetAll()
                            }) { Text("Reset") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
                        }
                    )
                }
            }

            SettingsSection.ABOUT -> {
                SettingCard {
                    Text("MINIMAL · v1.0.0", fontFamily = extended.monoFontFamily, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "An original, open-source, AMOLED-first Android launcher and personalization ecosystem crafted for Nothing Phone (2a) and modern Android devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }

                SettingCard {
                    Text("Platform Compatibility Matrix", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    PrivacyAuditRow("Default HOME Launcher", "Native (RoleManager + HOME filter)")
                    PrivacyAuditRow("Work Profile & Shortcuts", "Native (LauncherApps API)")
                    PrivacyAuditRow("Third-Party Icon Packs", "Native (appfilter.xml, no root)")
                    PrivacyAuditRow("Android AppWidgetHost", "Native (Bind, Resize, Persist)")
                    PrivacyAuditRow("Charging Studio", "In-app + optional notification")
                    PrivacyAuditRow("System Lock Screen / AOD", "Companion & WallpaperManager (System UI preserved)")
                    PrivacyAuditRow("Nothing OS Quick Settings", "Preserved natively")
                }
            }

            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingHeader(text: String) {
    Text(
        text = text,
        fontFamily = LocalMinimalColors.current.monoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        color = LocalMinimalColors.current.signalAccent
    )
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, LocalMinimalColors.current.hairline, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun SettingChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val extended = LocalMinimalColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingToggle(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GestureSelectorBlock(
    title: String,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    val extended = LocalMinimalColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GestureAction.entries.forEach { action ->
                SettingChip(action.displayName, selected == action) { onSelect(action) }
            }
        }
    }
}

@Composable
private fun PrivacyAuditRow(key: String, value: String) {
    val extended = LocalMinimalColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = value,
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText
            )
        }
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = extended.hairline)
    }
}
