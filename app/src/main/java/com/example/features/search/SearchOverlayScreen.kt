package com.example.features.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.LocalMinimalColors
import com.example.features.home.AppContextMenuSheet
import com.example.features.home.MinimalAppIcon
import com.example.features.launcher.LauncherUiState
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SearchOverlayScreen(
    state: LauncherUiState,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    getShortcuts: (InstalledApp) -> List<AppShortcutItem>,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onLaunchApp: (InstalledApp, String?) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleFavorite: (InstalledApp) -> Unit,
    onRenameApp: (InstalledApp, String?) -> Unit,
    onSetCustomIcon: (InstalledApp, String?) -> Unit,
    onTogglePrivateVault: (InstalledApp) -> Unit,
    onToggleHidden: (InstalledApp) -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    BackHandler(onBack = onBack)

    val extended = LocalMinimalColors.current
    val prefs = state.preferences
    val focusRequester = remember { FocusRequester() }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }

    LaunchedEffect(prefs.autoShowSearchKeyboard) {
        if (prefs.autoShowSearchKeyboard) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("search_overlay_screen")
    ) {
        // Keyboard-first minimalist search input bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Close search",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                if (state.searchQuery.isEmpty()) {
                    Text(
                        text = "Type app name · Enter to launch",
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.mutedText
                    )
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(extended.signalAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            state.searchResults.firstOrNull()?.let { top ->
                                onLaunchApp(top, state.searchQuery)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_query_input")
                )
            }

            if (state.searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("search_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear query",
                        tint = extended.mutedText
                    )
                }
            }
        }

        HorizontalDivider(color = extended.hairline)

        val trimmedQuery = state.searchQuery.trim().lowercase()
        val matchesPrivateVaultTrigger = trimmedQuery.length >= 4 && (
            "private vault".contains(trimmedQuery) ||
                "private space".contains(trimmedQuery) ||
                trimmedQuery == "vault" ||
                trimmedQuery == "private"
            )

        if (state.searchQuery.isBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.recentSearches.isNotEmpty()) {
                    item(key = "recent_searches") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "RECENT SEARCHES",
                                    fontFamily = extended.monoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.mutedText
                                )
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.recentSearches.forEach { entry ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                                            .clickable { onQueryChange(entry.query) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            tint = extended.mutedText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = entry.query,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.recentApps.isNotEmpty()) {
                    item(key = "recent_apps_header") {
                        Text(
                            text = "FREQUENTLY & RECENTLY USED",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.mutedText
                        )
                    }
                    itemsIndexed(state.recentApps, key = { _, app -> "sr_${app.componentKey}" }) { _, app ->
                        SearchResultRow(
                            app = app,
                            isTopMatch = false,
                            state = state,
                            loadIcon = loadIcon,
                            onClick = { onLaunchApp(app, null) },
                            onLongClick = { contextMenuApp = app }
                        )
                    }
                }
            }
        } else if (state.searchResults.isEmpty() && !matchesPrivateVaultTrigger) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No matching apps for \"${state.searchQuery}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try a shorter prefix or package keyword.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize().testTag("search_results_list")
            ) {
                if (matchesPrivateVaultTrigger) {
                    item(key = "stealth_private_vault_shortcut") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.75.dp, extended.signalAccent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenPrivateVault)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("search_private_vault_card")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Open Private Vault",
                                tint = extended.signalAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Open Private Vault",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Unlock Private Space & hidden vault apps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.NorthEast,
                                contentDescription = null,
                                tint = extended.signalAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                itemsIndexed(state.searchResults, key = { _, app -> app.componentKey }) { index, app ->
                    SearchResultRow(
                        app = app,
                        isTopMatch = index == 0 && !matchesPrivateVaultTrigger,
                        state = state,
                        loadIcon = loadIcon,
                        onClick = { onLaunchApp(app, state.searchQuery) },
                        onLongClick = { contextMenuApp = app }
                    )
                }
            }
        }
    }

    contextMenuApp?.let { app ->
        AppContextMenuSheet(
            app = app,
            shortcuts = remember(app.componentKey) { getShortcuts(app) },
            onDismiss = { contextMenuApp = null },
            onToggleFavorite = { onToggleFavorite(app) },
            onRename = { onRenameApp(app, it) },
            onSetCustomIcon = { onSetCustomIcon(app, it) },
            onTogglePrivateVault = { onTogglePrivateVault(app) },
            onToggleHidden = { onToggleHidden(app) },
            onLaunchShortcut = onLaunchShortcut,
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onUninstall = { onUninstall(app.packageName) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultRow(
    app: InstalledApp,
    isTopMatch: Boolean,
    state: LauncherUiState,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val prefs = state.preferences
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isTopMatch) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.background
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("search_result_${app.packageName}")
    ) {
        MinimalAppIcon(
            app = app,
            iconShape = prefs.iconShape,
            iconSize = prefs.iconSizeDp.dp,
            monochrome = prefs.monochromeIconTint,
            loadIcon = loadIcon,
            iconStyleMode = prefs.iconStyleMode,
            hasExternalIconPack = prefs.selectedIconPackPackage != null
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = extended.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isTopMatch) {
            Icon(
                imageVector = Icons.Outlined.NorthEast,
                contentDescription = "Launch top result",
                tint = extended.signalAccent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
