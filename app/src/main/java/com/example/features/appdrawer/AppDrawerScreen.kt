package com.example.features.appdrawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.LocalMinimalColors
import com.example.features.home.AlphabetWaveRail
import com.example.features.home.AppContextMenuSheet
import com.example.features.home.CenteredLetterScrubStage
import com.example.features.home.MinimalAppIcon
import com.example.features.home.NotificationBadgePill
import com.example.features.launcher.LauncherUiState
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp
import kotlinx.coroutines.launch

private enum class DrawerFilter(val label: String) {
    ALL("A–Z"),
    RECENT("Recent"),
    NEWEST("New");

    fun next(): DrawerFilter {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    initialLetter: Char?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    getShortcuts: (InstalledApp) -> List<AppShortcutItem>,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleFavorite: (InstalledApp) -> Unit,
    onReorderFavorite: (InstalledApp, Int) -> Unit,
    onRenameApp: (InstalledApp, String?) -> Unit,
    onSetCustomIcon: (InstalledApp, String?) -> Unit,
    onTogglePrivateVault: (InstalledApp) -> Unit,
    onToggleHidden: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val extended = LocalMinimalColors.current
    val prefs = state.preferences
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(DrawerFilter.ALL) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }

    // Focused middle scrubbing state while holding the alphabet rail
    var scrubLetter by remember { mutableStateOf<Char?>(null) }

    val displayedApps = remember(filter, state.visibleApps, state.recentApps, state.recentlyInstalledApps) {
        when (filter) {
            DrawerFilter.ALL -> state.visibleApps
            DrawerFilter.RECENT -> state.recentApps
            DrawerFilter.NEWEST -> state.recentlyInstalledApps
        }
    }

    val scrubbedApps = remember(scrubLetter, state.visibleApps) {
        val letter = scrubLetter ?: return@remember emptyList()
        if (letter == '#') emptyList()
        else state.visibleApps.filter { it.sectionChar == letter }
    }

    // Build section index map for O(1) alphabetical jump
    val letterIndexMap = remember(displayedApps, filter) {
        if (filter != DrawerFilter.ALL) emptyMap()
        else {
            val map = LinkedHashMap<Char, Int>()
            var rowIndex = 0
            var lastSection: Char? = null
            for (app in displayedApps) {
                val sec = app.sectionChar
                if (sec != lastSection) {
                    map[sec] = rowIndex
                    rowIndex++ // header row
                    lastSection = sec
                }
                rowIndex++ // app row
            }
            map
        }
    }

    LaunchedEffect(initialLetter, letterIndexMap) {
        if (initialLetter != null && initialLetter != '#' && filter == DrawerFilter.ALL) {
            val targetIdx = letterIndexMap[initialLetter]
                ?: letterIndexMap.entries.firstOrNull { it.key >= initialLetter }?.value
            if (targetIdx != null) {
                listState.scrollToItem(targetIdx)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_drawer_screen")
    ) {
        // Full All-Applications list (shown at rest and immediately upon releasing any A–Z hold)
        AnimatedVisibility(
            visible = scrubLetter == null,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(80)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Single sleek top bar: Back + inline Search pill + compact cycling sort pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("drawer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                            .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                            .clickable(onClick = onOpenSearch)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("drawer_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search apps",
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Search ${state.visibleApps.size} apps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (filter == DrawerFilter.ALL) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.primary
                            )
                            .border(
                                0.5.dp,
                                if (filter == DrawerFilter.ALL) extended.hairline else MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                filter = filter.next()
                                scope.launch { listState.scrollToItem(0) }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("drawer_filter_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = filter.label,
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (filter == DrawerFilter.ALL) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                if (displayedApps.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize().padding(32.dp)
                    ) {
                        Text(
                            text = when (filter) {
                                DrawerFilter.RECENT -> "Launch an app to build your recent list."
                                else -> "No applications found."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = if (filter == DrawerFilter.ALL && prefs.showAlphabetRail) 46.dp else 20.dp,
                            top = 4.dp,
                            bottom = 32.dp
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("drawer_app_list")
                    ) {
                        if (filter == DrawerFilter.ALL) {
                            val grouped = displayedApps.groupBy { it.sectionChar }
                            grouped.forEach { (section, appsInSection) ->
                                item(key = "section_$section") {
                                    Text(
                                        text = section.toString(),
                                        fontFamily = extended.monoFontFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extended.signalAccent,
                                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                                    )
                                }
                                items(appsInSection, key = { it.componentKey }) { app ->
                                    DrawerAppRow(
                                        app = app,
                                        state = state,
                                        loadIcon = loadIcon,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { contextMenuApp = app }
                                    )
                                }
                            }
                            if (prefs.showPrivateVaultInDrawer) {
                                item(key = "drawer_private_vault_container") {
                                    DrawerPrivateVaultContainerCard(
                                        hasSystemPrivateSpace = state.privateSpaceStatus.hasSystemPrivateProfile,
                                        onClick = onOpenPrivateVault
                                    )
                                }
                            }
                        } else {
                            items(displayedApps, key = { "${filter.name}_${it.componentKey}" }) { app ->
                                DrawerAppRow(
                                    app = app,
                                    state = state,
                                    loadIcon = loadIcon,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { contextMenuApp = app }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focused Center Stage while holding a letter on the side rail (hides everything else!)
        AnimatedVisibility(
            visible = scrubLetter != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(80)),
            modifier = Modifier.fillMaxSize()
        ) {
            scrubLetter?.let { letter ->
                CenteredLetterScrubStage(
                    letter = letter,
                    apps = scrubbedApps,
                    preferences = prefs,
                    badgeCounts = state.badgeCounts,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = { contextMenuApp = it }
                )
            }
        }

        if (filter == DrawerFilter.ALL && prefs.showAlphabetRail) {
            AlphabetWaveRail(
                availableLetters = letterIndexMap.keys,
                hapticsEnabled = prefs.hapticsEnabled,
                onLetterSelected = { letter ->
                    scrubLetter = letter
                    if (letter != '#') {
                        val targetIdx = letterIndexMap[letter]
                            ?: letterIndexMap.entries.firstOrNull { it.key >= letter }?.value
                        if (targetIdx != null) {
                            scope.launch { listState.scrollToItem(targetIdx) }
                        }
                    }
                },
                onScrubChanged = { scrubbing, letter ->
                    scrubLetter = if (scrubbing) letter else null
                },
                onLetterCommit = { letter ->
                    scrubLetter = null
                    if (letter == '#') {
                        // Navigating to '#' returns straight to Home
                        onBack()
                    } else {
                        val targetIdx = letterIndexMap[letter]
                            ?: letterIndexMap.entries.firstOrNull { it.key >= letter }?.value
                        if (targetIdx != null) {
                            scope.launch { listState.scrollToItem(targetIdx) }
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .padding(end = 6.dp)
            )
        }
    }

    contextMenuApp?.let { app ->
        AppContextMenuSheet(
            app = app,
            shortcuts = remember(app.componentKey) { getShortcuts(app) },
            onDismiss = { contextMenuApp = null },
            onToggleFavorite = { onToggleFavorite(app) },
            onMoveFavoriteUp = if (app.isFavorite) { { onReorderFavorite(app, -1) } } else null,
            onMoveFavoriteDown = if (app.isFavorite) { { onReorderFavorite(app, 1) } } else null,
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
private fun DrawerAppRow(
    app: InstalledApp,
    state: LauncherUiState,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val prefs = state.preferences
    val extended = LocalMinimalColors.current
    val verticalPad = (prefs.homeSpacing.itemSpacingDp * 0.7f).coerceIn(6f, 12f).dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = verticalPad, horizontal = 4.dp)
            .testTag("drawer_app_${app.packageName}")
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = app.displayLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.isWorkProfile) {
                    Icon(
                        imageVector = Icons.Outlined.WorkOutline,
                        contentDescription = "Work profile",
                        tint = extended.mutedText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        if (app.isFavorite) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = "Pinned to Home",
                tint = extended.mutedText,
                modifier = Modifier.size(15.dp)
            )
        }
        NotificationBadgePill(
            count = state.badgeCounts[app.packageName] ?: 0,
            style = prefs.notificationBadgeStyle
        )
    }
}

@Composable
private fun DrawerPrivateVaultContainerCard(
    hasSystemPrivateSpace: Boolean,
    onClick: () -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.75.dp, extended.hairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("drawer_private_vault_card")
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = "Private Vault",
            tint = extended.signalAccent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Private Vault",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasSystemPrivateSpace) "Private Space & vaulted apps · Tap to unlock"
                else "Protected private apps · Tap to unlock",
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = extended.mutedText,
            modifier = Modifier.size(18.dp)
        )
    }
}
