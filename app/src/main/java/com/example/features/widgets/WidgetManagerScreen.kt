package com.example.features.widgets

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.MinimalPreferences
import com.example.features.launcher.LauncherUiState
import com.example.platform.widgets.WidgetProviderOption

@Composable
fun WidgetManagerScreen(
    state: LauncherUiState,
    onRequestAddWidget: (WidgetProviderOption) -> Unit,
    onResizeWidget: (Int, Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val extended = LocalMinimalColors.current
    var filterText by remember { mutableStateOf("") }

    val filteredProviders = remember(state.availableWidgetProviders, filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) state.availableWidgetProviders
        else state.availableWidgetProviders.filter {
            it.label.lowercase().contains(q) || it.appLabel.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("widget_manager_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("widgets_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "WIDGET ENGINE",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                letterSpacing = 1.5.sp
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "builtin_toggle") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Minimal Power & Clock Card",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Optional built-in monochrome battery telemetry card on Home",
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.mutedText
                        )
                    }
                    Switch(
                        checked = state.preferences.showBuiltInClockBatteryWidget,
                        onCheckedChange = { c ->
                            onUpdatePreferences { it.copy(showBuiltInClockBatteryWidget = c) }
                        }
                    )
                }
            }

            if (state.placedWidgets.isNotEmpty()) {
                item(key = "active_widgets_header") {
                    Text(
                        text = "PINNED APPWIDGETS (${state.placedWidgets.size})",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.signalAccent,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(state.placedWidgets, key = { "placed_${it.appWidgetId}" }) { widget ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widget.label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Height: ${widget.heightDp}dp",
                                fontFamily = extended.monoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.mutedText
                            )
                        }
                        IconButton(onClick = { onResizeWidget(widget.appWidgetId, widget.heightDp - 24) }) {
                            Icon(Icons.Outlined.ExpandLess, contentDescription = "Decrease height")
                        }
                        IconButton(onClick = { onResizeWidget(widget.appWidgetId, widget.heightDp + 24) }) {
                            Icon(Icons.Outlined.ExpandMore, contentDescription = "Increase height")
                        }
                        IconButton(onClick = { onMoveWidget(widget.appWidgetId, -1) }) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(onClick = { onMoveWidget(widget.appWidgetId, 1) }) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                        }
                        IconButton(onClick = { onRemoveWidget(widget.appWidgetId) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove widget",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item(key = "providers_header") {
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = extended.hairline)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "AVAILABLE ANDROID WIDGET PROVIDERS (${filteredProviders.size})",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = { Text("Filter widgets by app or name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filteredProviders, key = { it.componentString }) { provider ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                        .clickable { onRequestAddWidget(provider) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = provider.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${provider.appLabel} · ${provider.minWidthDp}×${provider.minHeightDp}dp",
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add widget",
                        tint = extended.signalAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
