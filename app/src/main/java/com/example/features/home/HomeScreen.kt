package com.example.features.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.database.PlacedWidgetEntity
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.IconStyleMode
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.MinimalThemeMode
import com.example.core.preferences.WallpaperPreset
import com.example.features.gestures.GestureResolver
import com.example.features.gestures.HomeGestureType
import com.example.features.launcher.LauncherDestination
import com.example.features.launcher.LauncherUiState
import com.example.platform.battery.BatteryTelemetry
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp
import com.example.platform.widgets.MinimalWidgetHostManager

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: LauncherUiState,
    widgetHostManager: MinimalWidgetHostManager,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    getShortcuts: (InstalledApp) -> List<AppShortcutItem>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleFavorite: (InstalledApp) -> Unit,
    onReorderFavorite: (InstalledApp, Int) -> Unit,
    onRenameApp: (InstalledApp, String?) -> Unit,
    onSetCustomIcon: (InstalledApp, String?) -> Unit,
    onTogglePrivateVault: (InstalledApp) -> Unit,
    onToggleHidden: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onGesture: (HomeGestureType) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onDismissQuickCustomize: () -> Unit
) {
    val prefs = state.preferences
    val extended = LocalMinimalColors.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var dismissDefaultBanner by remember { mutableStateOf(false) }

    // Live Niagara-style home scrubbing state:
    // - Holding '#' keeps us right on Home
    // - Holding 'A'..'Z' hides everything else and shows ONLY that letter's apps centered in the middle
    // - Releasing 'A'..'Z' reveals all applications positioned right at that letter
    var scrubLetter by remember { mutableStateOf<Char?>(null) }
    val isIsolatingLetter = scrubLetter != null && scrubLetter != '#'

    val availableLetters = remember(state.visibleApps) {
        state.visibleApps.map { it.sectionChar }.toSet()
    }
    val scrubbedApps = remember(scrubLetter, state.visibleApps) {
        val letter = scrubLetter ?: return@remember emptyList()
        if (letter == '#') emptyList()
        else state.visibleApps.filter { it.sectionChar == letter }
    }

    val listGestureBridge = remember(prefs) {
        object : NestedScrollConnection {
            var overscrollY = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    overscrollY += available.y
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val delta = overscrollY
                overscrollY = 0f
                when {
                    delta > 110f -> onGesture(HomeGestureType.SWIPE_DOWN)
                    delta < -110f -> onGesture(HomeGestureType.SWIPE_UP)
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(prefs) {
                var startX = 0f
                var startY = 0f
                var dragX = 0f
                var dragY = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        startX = offset.x
                        startY = offset.y
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    },
                    onDragEnd = {
                        val gesture = GestureResolver.classifySwipe(
                            startX = startX,
                            startY = startY,
                            totalDragX = dragX,
                            totalDragY = dragY,
                            containerWidth = containerSize.width.toFloat(),
                            containerHeight = containerSize.height.toFloat()
                        )
                        if (gesture != null) {
                            onGesture(gesture)
                        }
                    }
                )
            }
            .pointerInput(prefs) {
                detectTapGestures(
                    onDoubleTap = { onGesture(HomeGestureType.DOUBLE_TAP) },
                    onLongPress = { onGesture(HomeGestureType.LONG_PRESS) }
                )
            }
            .testTag("home_screen_root")
    ) {
        MinimalWallpaperLayer(preferences = prefs)

        // Normal Home Canvas (smoothly scales & fades while holding A–Z on the side rail; stays visible on '#')
        AnimatedVisibility(
            visible = !isIsolatingLetter,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)
            ),
            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.96f, animationSpec = tween(100)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = if (prefs.showAlphabetRail) 46.dp else 24.dp)
            ) {
                Spacer(modifier = Modifier.height(28.dp))

                MinimalClockHeader(
                    preferences = prefs,
                    battery = state.battery,
                    onBatteryClick = { onNavigate(LauncherDestination.ChargingStudio) },
                    onClockClick = onOpenClock,
                    onDateClick = onOpenCalendar
                )

                if (!state.isDefaultLauncher && !dismissDefaultBanner) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DefaultLauncherPromptPill(
                        onClick = onRequestSetDefaultLauncher,
                        onDismiss = { dismissDefaultBanner = true }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(listGestureBridge)
                        .testTag("home_favorites_list"),
                    verticalArrangement = Arrangement.spacedBy(prefs.homeSpacing.itemSpacingDp.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (prefs.showBuiltInClockBatteryWidget) {
                        item(key = "builtin_widget") {
                            BuiltInMinimalTelemetryWidgetCard(
                                battery = state.battery,
                                onClick = { onNavigate(LauncherDestination.ChargingStudio) }
                            )
                        }
                    }

                    if (prefs.showWidgetsOnHome && state.placedWidgets.isNotEmpty()) {
                        items(state.placedWidgets, key = { "widget_${it.appWidgetId}" }) { widget ->
                            HostedAppWidgetCard(
                                widget = widget,
                                widgetHostManager = widgetHostManager
                            )
                        }
                    }

                    if (state.favoriteApps.isNotEmpty()) {
                        items(state.favoriteApps, key = { "fav_${it.componentKey}" }) { app ->
                            HomeAppRow(
                                app = app,
                                preferences = prefs,
                                badgeCount = state.badgeCounts[app.packageName] ?: 0,
                                loadIcon = loadIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { contextMenuApp = app }
                            )
                        }
                    } else {
                        val quickPreview = state.visibleApps.take(5)
                        if (quickPreview.isEmpty()) {
                            item(key = "empty_home_hint") {
                                EmptyFavoritesHint(
                                    onOpenAllApps = { onNavigate(LauncherDestination.AppDrawer()) }
                                )
                            }
                        } else {
                            items(quickPreview, key = { "quick_${it.componentKey}" }) { app ->
                                HomeAppRow(
                                    app = app,
                                    preferences = prefs,
                                    badgeCount = state.badgeCounts[app.packageName] ?: 0,
                                    loadIcon = loadIcon,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { contextMenuApp = app }
                                )
                            }
                            item(key = "pin_whisper_hint") {
                                Text(
                                    text = "Long-press any app to pin or customize icon",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.mutedText.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                )
                            }
                        }
                    }

                    if (prefs.showRecentAppsOnHome && state.recentApps.isNotEmpty()) {
                        item(key = "recent_strip") {
                            Spacer(modifier = Modifier.height(10.dp))
                            RecentAppsStrip(
                                recentApps = state.recentApps,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = { contextMenuApp = it }
                            )
                        }
                    }
                }

                HomeWhisperBottomBar(
                    activeNotificationCount = state.activeNotifications.size,
                    onSearchClick = { onNavigate(LauncherDestination.Search) },
                    onAllAppsClick = { onNavigate(LauncherDestination.AppDrawer()) },
                    onStudioClick = { onGesture(HomeGestureType.LONG_PRESS) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Focused Center Stage: ONLY the currently held letter's apps appear in the middle
        AnimatedVisibility(
            visible = isIsolatingLetter,
            enter = fadeIn(tween(120)) + scaleIn(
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

        if (prefs.showAlphabetRail) {
            AlphabetWaveRail(
                availableLetters = availableLetters,
                hapticsEnabled = prefs.hapticsEnabled,
                onLetterSelected = { letter -> scrubLetter = letter },
                onScrubChanged = { scrubbing, letter ->
                    scrubLetter = if (scrubbing) letter else null
                },
                onLetterCommit = { letter ->
                    scrubLetter = null
                    // '#' keeps us right on Home; releasing any letter A–Z opens all apps at that letter
                    if (letter != '#') {
                        onNavigate(LauncherDestination.AppDrawer(initialLetter = letter))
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
            onRename = { onRenameApp(app, it) },
            onSetCustomIcon = { onSetCustomIcon(app, it) },
            onTogglePrivateVault = { onTogglePrivateVault(app) },
            onToggleHidden = { onToggleHidden(app) },
            onLaunchShortcut = onLaunchShortcut,
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onUninstall = { onUninstall(app.packageName) },
            onMoveFavoriteUp = if (app.isFavorite) ({ onReorderFavorite(app, -1) }) else null,
            onMoveFavoriteDown = if (app.isFavorite) ({ onReorderFavorite(app, 1) }) else null
        )
    }

    if (state.showQuickCustomizeSheet) {
        QuickCustomizationSheet(
            preferences = prefs,
            onUpdatePreferences = onUpdatePreferences,
            onDismiss = onDismissQuickCustomize,
            onNavigate = {
                onDismissQuickCustomize()
                onNavigate(it)
            },
            onSetDefaultHome = {
                onDismissQuickCustomize()
                onRequestSetDefaultLauncher()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppRow(
    app: InstalledApp,
    preferences: MinimalPreferences,
    badgeCount: Int,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "home_app_press_scale"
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
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("home_app_item_${app.packageName}")
    ) {
        MinimalAppIcon(
            app = app,
            iconShape = preferences.iconShape,
            iconSize = preferences.iconSizeDp.dp,
            monochrome = preferences.monochromeIconTint,
            loadIcon = loadIcon,
            iconStyleMode = preferences.iconStyleMode,
            hasExternalIconPack = preferences.selectedIconPackPackage != null
        )
        if (preferences.showAppLabels || preferences.iconShape.name == "NONE") {
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        NotificationBadgePill(
            count = badgeCount,
            style = preferences.notificationBadgeStyle
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun RecentAppsStrip(
    recentApps: List<InstalledApp>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit
) {
    val extended = LocalMinimalColors.current
    val visibleRecents = remember(recentApps) { recentApps.take(7) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_recent_apps_grid")
    ) {
        Text(
            text = "RECENT",
            fontFamily = extended.monoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = extended.mutedText
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            visibleRecents.forEachIndexed { idx, app ->
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 620f),
                    label = "recent_chip_scale_${app.componentKey}"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f))
                        .border(
                            width = 0.5.dp,
                            color = if (idx == 0) extended.signalAccent.copy(alpha = 0.45f) else extended.hairline,
                            shape = RoundedCornerShape(50)
                        )
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) }
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                        .testTag("recent_app_chip_${app.packageName}")
                ) {
                    if (idx == 0) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(extended.signalAccent)
                        )
                    }
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultLauncherPromptPill(
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            .testTag("set_default_launcher_pill")
    ) {
        Icon(
            imageVector = Icons.Outlined.Home,
            contentDescription = stringResource(R.string.default_launcher_banner_title),
            tint = extended.signalAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.default_launcher_banner_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss",
                tint = extended.mutedText,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun BuiltInMinimalTelemetryWidgetCard(
    battery: BatteryTelemetry,
    onClick: () -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .border(0.5.dp, extended.hairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column {
            Text(
                text = "POWER · ${battery.chargeState.label.uppercase()}",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    append("${battery.percentage}%")
                    battery.temperatureCelsius?.let { append("  ·  ${it}°C") }
                    battery.estimatedWatts?.let { append("  ·  ~${it}W") }
                },
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(
            imageVector = Icons.Outlined.Bolt,
            contentDescription = "Charging Studio",
            tint = if (battery.isPluggedIn) extended.signalAccent else extended.mutedText
        )
    }
}

@Composable
private fun HostedAppWidgetCard(
    widget: PlacedWidgetEntity,
    widgetHostManager: MinimalWidgetHostManager
) {
    val extended = LocalMinimalColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(widget.heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .border(0.5.dp, extended.hairline, RoundedCornerShape(16.dp))
            .padding(6.dp)
    ) {
        AndroidView(
            factory = { ctx ->
                widgetHostManager.createHostView(
                    hostContext = ctx,
                    appWidgetId = widget.appWidgetId,
                    widthDp = 320,
                    heightDp = widget.heightDp
                ) ?: android.widget.TextView(ctx).apply {
                    text = widget.label
                    setTextColor(android.graphics.Color.GRAY)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun EmptyFavoritesHint(onOpenAllApps: () -> Unit) {
    val extended = LocalMinimalColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .border(0.5.dp, extended.hairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenAllApps)
            .padding(20.dp)
    ) {
        Text(
            text = stringResource(R.string.favorites_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.favorites_empty_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = extended.mutedText
        )
    }
}

@Composable
private fun HomeWhisperBottomBar(
    activeNotificationCount: Int,
    onSearchClick: () -> Unit,
    onAllAppsClick: () -> Unit,
    onStudioClick: () -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                .clickable(onClick = onSearchClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("home_search_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.search_placeholder),
                tint = extended.mutedText,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = extended.mutedText
            )
        }

        IconButton(
            onClick = onAllAppsClick,
            modifier = Modifier.testTag("home_all_apps_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = stringResource(R.string.all_apps_title),
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
            )
        }

        Box {
            IconButton(
                onClick = onStudioClick,
                modifier = Modifier.testTag("home_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }
            if (activeNotificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 11.dp, end = 11.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(extended.signalAccent)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickCustomizationSheet(
    preferences: MinimalPreferences,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onDismiss: () -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onSetDefaultHome: () -> Unit
) {
    val extended = LocalMinimalColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quickPhotoPicker = rememberLauncherForActivityResult(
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
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = "MINIMAL STUDIO",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = extended.mutedText
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 1-tap Theme, Icon Style & Wallpaper quick switches right from Home
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    MinimalThemeMode.PURE_BLACK_AMOLED to "AMOLED",
                    MinimalThemeMode.DARK_CHARCOAL to "Charcoal",
                    MinimalThemeMode.MINIMAL_LIGHT to "Light"
                ).forEach { (mode, label) ->
                    val active = preferences.themeMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdatePreferences { it.copy(themeMode = mode) } }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                listOf(
                    com.example.core.preferences.NavigationBarPreference.GESTURES to "Gestures Nav",
                    com.example.core.preferences.NavigationBarPreference.BUTTONS to "3-Button Nav"
                ).forEach { (navMode, label) ->
                    val active = preferences.navigationMode == navMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdatePreferences { it.copy(navigationMode = navMode) } }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                listOf(
                    IconStyleMode.MINIMAL_CUSTOM to "Custom Icons",
                    IconStyleMode.ADAPTIVE_MONO to "Auto Minimal",
                    IconStyleMode.SYSTEM_MONOCHROME to "Mono Icons",
                    IconStyleMode.SYSTEM_ORIGINAL to "Color Icons"
                ).forEach { (style, label) ->
                    val active = preferences.selectedIconPackPackage == null && preferences.iconStyleMode == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) extended.signalAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                0.5.dp,
                                if (active) extended.signalAccent else extended.hairline,
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                onUpdatePreferences {
                                    it.copy(
                                        iconStyleMode = style,
                                        selectedIconPackPackage = null,
                                        monochromeIconTint = style == IconStyleMode.SYSTEM_MONOCHROME ||
                                            style == IconStyleMode.ADAPTIVE_MONO
                                    )
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) extended.signalAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                listOf(
                    WallpaperPreset.PURE_BLACK to "No Wall",
                    WallpaperPreset.OBSIDIAN_GRID to "Grid",
                    WallpaperPreset.MONOCHROME_WAVE to "Wave",
                    WallpaperPreset.LUNAR_ECLIPSE to "Eclipse",
                    WallpaperPreset.KINETIC_MATRIX to "Matrix",
                    WallpaperPreset.LIQUID_AURORA to "Aurora",
                    WallpaperPreset.SYSTEM_LIVE to "System"
                ).forEach { (wp, label) ->
                    val active = preferences.wallpaperPreset == wp
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdatePreferences { it.copy(wallpaperPreset = wp) } }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (preferences.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable {
                            quickPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Photo",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (preferences.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = extended.hairline)

            QuickSheetItem(Icons.Outlined.Lock, "Private Vault") {
                onNavigate(LauncherDestination.PrivateVault)
            }
            QuickSheetItem(Icons.Outlined.Tune, "All 14 Settings & Customization") {
                onNavigate(LauncherDestination.Settings)
            }
            QuickSheetItem(Icons.Outlined.Widgets, "Widgets Engine") {
                onNavigate(LauncherDestination.WidgetManager)
            }
            QuickSheetItem(Icons.Outlined.Bolt, "Charging Studio") {
                onNavigate(LauncherDestination.ChargingStudio)
            }
            QuickSheetItem(Icons.Outlined.LockClock, "Lock-Screen & AOD Companion") {
                onNavigate(LauncherDestination.LockScreenCompanion)
            }
            QuickSheetItem(Icons.Outlined.Notifications, "Notification Hub") {
                onNavigate(LauncherDestination.NotificationHub)
            }
            QuickSheetItem(Icons.Outlined.Home, "Default Home App") {
                onSetDefaultHome()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickSheetItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
