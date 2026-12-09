package com.example.features.appdrawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.WallpaperPreset
import com.example.features.home.AlphabetWaveRail
import com.example.features.home.AppContextMenuSheet
import com.example.features.home.CenteredLetterScrubStage
import com.example.features.home.MinimalAppIcon
import com.example.features.home.MinimalWallpaperLayer
import com.example.features.home.NotificationBadgePill
import com.example.features.launcher.LauncherUiState
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp
import kotlin.math.abs
import kotlinx.coroutines.delay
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

private sealed class DrawerListEntry {
    data class SectionHeader(val letter: Char, val rowIndex: Int) : DrawerListEntry()
    data class AppRow(val app: InstalledApp, val rowIndex: Int) : DrawerListEntry()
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

    // Coordinated spring-settle wave triggered whenever the user releases the alphabet rail
    // (either entering from Home's rail or releasing a letter inside AppDrawer)
    var settleWaveId by remember { mutableIntStateOf(if (initialLetter != null && initialLetter != '#') 1 else 0) }
    var settledLetter by remember { mutableStateOf(initialLetter?.takeIf { it != '#' }) }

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

    // Flatten grouped entries + O(1) section index map so every row knows its exact index distance
    val (flattenedEntries, letterIndexMap) = remember(displayedApps, filter) {
        if (filter != DrawerFilter.ALL) {
            emptyList<DrawerListEntry>() to emptyMap<Char, Int>()
        } else {
            val entries = ArrayList<DrawerListEntry>(displayedApps.size + 28)
            val map = LinkedHashMap<Char, Int>()
            var rowIndex = 0
            var lastSection: Char? = null
            for (app in displayedApps) {
                val sec = app.sectionChar
                if (sec != lastSection) {
                    map[sec] = rowIndex
                    entries.add(DrawerListEntry.SectionHeader(sec, rowIndex))
                    rowIndex++
                    lastSection = sec
                }
                entries.add(DrawerListEntry.AppRow(app, rowIndex))
                rowIndex++
            }
            entries to map
        }
    }

    val settledAnchorRow = remember(settledLetter, letterIndexMap) {
        val letter = settledLetter ?: return@remember 0
        letterIndexMap[letter]
            ?: letterIndexMap.entries.firstOrNull { it.key >= letter }?.value
            ?: 0
    }

    LaunchedEffect(initialLetter, letterIndexMap) {
        if (initialLetter != null && initialLetter != '#' && filter == DrawerFilter.ALL) {
            val targetIdx = letterIndexMap[initialLetter]
                ?: letterIndexMap.entries.firstOrNull { it.key >= initialLetter }?.value
            if (targetIdx != null) {
                listState.scrollToItem(targetIdx, scrollOffset = -48)
                settledLetter = initialLetter
                settleWaveId += 1
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_drawer_screen")
    ) {
        // Unified wallpaper backdrop softly dimmed for crystal-clear list contrast
        if (prefs.wallpaperPreset == WallpaperPreset.PURE_BLACK) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        } else {
            MinimalWallpaperLayer(
                preferences = prefs,
                extraDimAlpha = 0.28f
            )
        }

        // Full All-Applications list (glides and springs into position when alphabet hold is released)
        AnimatedVisibility(
            visible = scrubLetter == null,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            ),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.96f, animationSpec = tween(90)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                            items(
                                items = flattenedEntries,
                                key = { entry ->
                                    when (entry) {
                                        is DrawerListEntry.SectionHeader -> "section_${entry.letter}"
                                        is DrawerListEntry.AppRow -> entry.app.componentKey
                                    }
                                }
                            ) { entry ->
                                when (entry) {
                                    is DrawerListEntry.SectionHeader -> {
                                        val isTargetLetter = settledLetter == entry.letter
                                        SpringSettleWrapper(
                                            waveId = settleWaveId,
                                            signedRowOffset = entry.rowIndex - settledAnchorRow,
                                            isHighlightedAnchor = isTargetLetter,
                                            batteryConscious = prefs.batteryConsciousMode
                                        ) {
                                            Text(
                                                text = entry.letter.toString(),
                                                fontFamily = extended.monoFontFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = extended.signalAccent,
                                                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                                            )
                                        }
                                    }
                                    is DrawerListEntry.AppRow -> {
                                        val isTargetLetter = settledLetter == entry.app.sectionChar
                                        SpringSettleWrapper(
                                            waveId = settleWaveId,
                                            signedRowOffset = entry.rowIndex - settledAnchorRow,
                                            isHighlightedAnchor = isTargetLetter,
                                            batteryConscious = prefs.batteryConsciousMode
                                        ) {
                                            DrawerAppRow(
                                                app = entry.app,
                                                state = state,
                                                loadIcon = loadIcon,
                                                onClick = { onLaunchApp(entry.app) },
                                                onLongClick = { contextMenuApp = entry.app }
                                            )
                                        }
                                    }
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
                            itemsIndexed(displayedApps, key = { _, it -> "${filter.name}_${it.componentKey}" }) { idx, app ->
                                SpringSettleWrapper(
                                    waveId = filter.ordinal + 100,
                                    signedRowOffset = idx,
                                    isHighlightedAnchor = false,
                                    batteryConscious = prefs.batteryConsciousMode
                                ) {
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
        }

        // Focused Center Stage while holding a letter on the side rail (hides everything else!)
        AnimatedVisibility(
            visible = scrubLetter != null,
            enter = fadeIn(tween(110)) + scaleIn(
                initialScale = 0.93f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f)
            ),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.95f, animationSpec = tween(90)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                            scope.launch { listState.scrollToItem(targetIdx, scrollOffset = -48) }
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
                        settledLetter = letter
                        settleWaveId += 1
                        val targetIdx = letterIndexMap[letter]
                            ?: letterIndexMap.entries.firstOrNull { it.key >= letter }?.value
                        if (targetIdx != null) {
                            scope.launch { listState.scrollToItem(targetIdx, scrollOffset = -48) }
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .statusBarsPadding()
                    .navigationBarsPadding()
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

/**
 * Niagara-inspired spring-settle cascade when releasing the side alphabet rail:
 * rows glide smoothly from above/below and settle magnetically into their exact positions,
 * while the released letter's apps softly bloom and settle with a brief accent whisper.
 */
@Composable
private fun SpringSettleWrapper(
    waveId: Int,
    signedRowOffset: Int,
    isHighlightedAnchor: Boolean,
    batteryConscious: Boolean,
    content: @Composable () -> Unit
) {
    val extended = LocalMinimalColors.current
    val dist = abs(signedRowOffset)
    val shouldAnimate = waveId > 0 && !batteryConscious && dist <= 16

    val progress = remember(waveId) { Animatable(if (shouldAnimate) 0f else 1f) }
    val glowAlpha = remember(waveId) { Animatable(if (shouldAnimate && isHighlightedAnchor) 0.22f else 0f) }

    LaunchedEffect(waveId) {
        if (!shouldAnimate) {
            progress.snapTo(1f)
            glowAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        val staggerMs = (dist * 22L).coerceAtMost(210L)
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.70f,
                    stiffness = 340f
                )
            )
        }
        if (isHighlightedAnchor) {
            launch {
                glowAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 560)
                )
            }
        }
    }

    val startOffsetY = when {
        isHighlightedAnchor -> 12f
        signedRowOffset < 0 -> -(22f + (dist.coerceAtMost(8) * 6f))
        else -> 28f + (dist.coerceAtMost(10) * 7f)
    }
    val startScale = if (isHighlightedAnchor) 1.045f else 0.93f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = progress.value
                translationY = startOffsetY * (1f - p)
                val sc = startScale + (1f - startScale) * p
                scaleX = sc
                scaleY = sc
                alpha = if (isHighlightedAnchor) (0.7f + 0.3f * p).coerceIn(0f, 1f) else p.coerceIn(0f, 1f)
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (glowAlpha.value > 0.005f) extended.signalAccent.copy(alpha = glowAlpha.value)
                else Color.Transparent
            )
    ) {
        content()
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "drawer_app_press_scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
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
