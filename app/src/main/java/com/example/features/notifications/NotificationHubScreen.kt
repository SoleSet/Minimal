package com.example.features.notifications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.MinimalPreferences
import com.example.features.launcher.LauncherUiState
import com.example.platform.notifications.NotificationStateStore
import com.example.platform.packages.DefaultLauncherHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationHubScreen(
    state: LauncherUiState,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extended = LocalMinimalColors.current
    val prefs = state.preferences
    var showHistoryTab by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("notification_hub_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "NOTIFICATIONS",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                letterSpacing = 1.5.sp
            )
            IconButton(
                onClick = { DefaultLauncherHelper.openQuickSettingsOrPanel(context) },
                modifier = Modifier.testTag("open_quick_settings_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Native Quick Settings"
                )
            }
        }

        if (!state.isNotificationAccessGranted) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, extended.hairline, RoundedCornerShape(18.dp))
                    .padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    tint = extended.signalAccent,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Optional Notification Integration",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "MINIMAL never requests notification access by default. If you choose to authorize NotificationListenerService, your active alerts stay 100% on-device to power minimal dot badges and categorized digests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { NotificationStateStore.openNotificationAccessSettings(context) },
                        modifier = Modifier.testTag("grant_notification_access_btn")
                    ) {
                        Text("Authorize Access")
                    }
                    OutlinedButton(
                        onClick = { DefaultLauncherHelper.openQuickSettingsOrPanel(context) }
                    ) {
                        Text("System Shade")
                    }
                }
            }
        }

        // Privacy Controls & Tab Switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            HubTabChip("Active (${state.activeNotifications.size})", !showHistoryTab) {
                showHistoryTab = false
            }
            HubTabChip("Local History (${state.notificationHistory.size})", showHistoryTab) {
                showHistoryTab = true
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PrivacyTip,
                    contentDescription = null,
                    tint = extended.mutedText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Privacy Mask (Hide message text)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Switch(
                checked = prefs.hideNotificationContent,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(hideNotificationContent = c) } }
            )
        }

        if (!showHistoryTab) {
            if (state.activeNotifications.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = extended.mutedText,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (state.isNotificationAccessGranted) "All quiet — no active notifications."
                            else "Authorize notification access above to view categorized notifications.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText
                        )
                    }
                }
            } else {
                val grouped = remember(state.activeNotifications) {
                    state.activeNotifications.groupBy { it.category }
                }
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    grouped.forEach { (category, list) ->
                        item(key = "cat_${category.name}") {
                            Text(
                                text = "${category.displayName.uppercase()} (${list.size})",
                                fontFamily = extended.monoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.signalAccent,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(list, key = { it.key }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.appName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatTime(item.postedAt),
                                        fontFamily = extended.monoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.mutedText
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (prefs.hideNotificationContent) "Notification content hidden" else item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!prefs.hideNotificationContent && item.previewText.isNotBlank()) {
                                    Text(
                                        text = item.previewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text("Record Local History (On-Device Only)", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.notificationHistory.isNotEmpty()) {
                            IconButton(onClick = onClearHistory) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Clear History",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Switch(
                            checked = prefs.enableLocalNotificationHistory,
                            onCheckedChange = { c ->
                                onUpdatePreferences { it.copy(enableLocalNotificationHistory = c) }
                            }
                        )
                    }
                }

                if (state.notificationHistory.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp)
                    ) {
                        Text(
                            text = if (prefs.enableLocalNotificationHistory) "No logged notifications yet."
                            else "Local notification history is off for maximum privacy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        items(state.notificationHistory, key = { it.id }) { entry ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, extended.hairline, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.appName, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatTime(entry.postedAt),
                                    fontFamily = extended.monoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatTime(epochMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
}
