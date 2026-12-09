package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.MinimalPreferences
import com.example.features.launcher.LauncherDestination
import com.example.features.launcher.LauncherUiState
import com.example.platform.packages.IconCacheStats
import com.example.platform.packages.InstalledApp

enum class SettingsSection(
    val number: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    APPEARANCE("01", "Appearance", "Themes, AMOLED black, accents & wallpapers", Icons.Outlined.Palette),
    HOME_SCREEN("02", "Home Screen", "Default launcher, clock, spacing & layout", Icons.Outlined.Home),
    APPLICATIONS("03", "Applications", "Hidden apps, favorites & app indexing", Icons.Outlined.Apps),
    ICONS("04", "Icons", "Icon packs, shapes, monochrome tint & size", Icons.Outlined.Interests),
    TYPOGRAPHY("05", "Typography", "Custom fonts, scale, weight & letter spacing", Icons.Outlined.FormatSize),
    GESTURES("06", "Gestures & Navigation", "Gestures or 3-Button bar, MIUI fix & swipes", Icons.Outlined.Gesture),
    WIDGETS("07", "Widgets", "AppWidgetHost manager & built-in widgets", Icons.Outlined.Widgets),
    NOTIFICATIONS("08", "Notifications", "Opt-in listener, badges & privacy mask", Icons.Outlined.Notifications),
    CHARGING_STUDIO("09", "Charging Studio", "Animations, speed, sound & haptics", Icons.Outlined.Bolt),
    LOCK_SCREEN("10", "Lock-Screen Companion", "Clock preview, wallpapers & AOD mode", Icons.Outlined.LockClock),
    PERFORMANCE("11", "Performance", "Icon cache, battery-conscious mode & haptics", Icons.Outlined.Speed),
    PRIVACY("12", "Privacy", "Permissions audit, zero-internet & data clearing", Icons.Outlined.PrivacyTip),
    BACKUP_RESTORE("13", "Backup & Restore", "Export/import JSON & reset to defaults", Icons.Outlined.Backup),
    ABOUT("14", "About MINIMAL", "Architecture, Nothing Phone (2a) & compatibility", Icons.Outlined.Info)
}

@Composable
fun SettingsDashboardScreen(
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
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }

    BackHandler {
        if (activeSection != null) activeSection = null else onBack()
    }

    val extended = LocalMinimalColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_dashboard_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = {
                    if (activeSection != null) activeSection = null else onBack()
                },
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    text = activeSection?.title?.uppercase() ?: "MINIMAL SETTINGS",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = activeSection?.subtitle ?: "14 personalization & system modules",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText
                )
            }
        }

        if (activeSection == null) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().testTag("settings_sections_list")
            ) {
                items(SettingsSection.entries, key = { it.name }) { section ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                            .clickable {
                                when (section) {
                                    SettingsSection.WIDGETS -> onNavigateDestination(LauncherDestination.WidgetManager)
                                    SettingsSection.CHARGING_STUDIO -> onNavigateDestination(LauncherDestination.ChargingStudio)
                                    SettingsSection.LOCK_SCREEN -> onNavigateDestination(LauncherDestination.LockScreenCompanion)
                                    else -> activeSection = section
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_section_${section.name.lowercase()}")
                    ) {
                        Text(
                            text = section.number,
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.signalAccent
                        )
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            SettingsSectionDetailHost(
                section = activeSection!!,
                state = state,
                cacheStatsProvider = cacheStatsProvider,
                onUpdatePreferences = onUpdatePreferences,
                onNavigateDestination = onNavigateDestination,
                onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                onUnhideApp = onUnhideApp,
                onRefreshApps = onRefreshApps,
                onClearIconCache = onClearIconCache,
                onClearSearchHistory = onClearSearchHistory,
                onClearNotificationHistory = onClearNotificationHistory,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onResetAll = onResetAll,
                onShowMessage = onShowMessage
            )
        }
    }
}
