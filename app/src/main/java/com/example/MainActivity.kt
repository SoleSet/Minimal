package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.MinimalTheme
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.MinimalThemeMode
import com.example.core.preferences.NavigationBarPreference
import com.example.features.appdrawer.AppDrawerScreen
import com.example.features.charging.ChargingStudioScreen
import com.example.features.home.HomeScreen
import com.example.features.launcher.LauncherDestination
import com.example.features.launcher.LauncherViewModel
import com.example.features.lockscreen.LockScreenCompanionScreen
import com.example.features.notifications.NotificationHubScreen
import com.example.features.search.SearchOverlayScreen
import com.example.features.settings.SettingsDashboardScreen
import com.example.features.vault.PrivateVaultScreen
import com.example.features.widgets.WidgetManagerScreen
import com.example.platform.battery.BatteryMonitor
import com.example.platform.navigation.MinimalGesturePillBar
import com.example.platform.navigation.MinimalNavigationAccessibilityService
import com.example.platform.navigation.OsNavigationMode
import com.example.platform.navigation.SystemNavigationHelper
import com.example.platform.packages.DefaultLauncherHelper
import com.example.platform.widgets.WidgetProviderOption

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private var pendingWidgetId: Int = -1
    private var pendingWidgetOption: WidgetProviderOption? = null

    private lateinit var defaultHomeLauncher: ActivityResultLauncher<Intent>
    private lateinit var bindWidgetLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        defaultHomeLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            viewModel.refreshSystemStatus()
        }

        bindWidgetLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val option = pendingWidgetOption
            val widgetId = pendingWidgetId
            if (result.resultCode == Activity.RESULT_OK && option != null && widgetId != -1) {
                finalizeWidgetAddition(widgetId, option)
            } else if (widgetId != -1) {
                viewModel.widgetHostManager.deleteWidgetId(widgetId)
            }
            pendingWidgetId = -1
            pendingWidgetOption = null
        }

        handleLaunchIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.preferences.themeMode) {
                val isLight = state.preferences.themeMode == MinimalThemeMode.MINIMAL_LIGHT
                val style = if (isLight) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            LaunchedEffect(
                state.preferences.navigationMode,
                state.preferences.hideSystemNavBarInGestureMode
            ) {
                applySystemNavBarVisibility(state.preferences)
            }

            MinimalTheme(preferences = state.preferences) {
                MinimalLauncherApp(
                    viewModel = viewModel,
                    onRequestDefaultHome = {
                        val intent = DefaultLauncherHelper.buildDefaultHomeChooserIntent(this)
                        runCatching { defaultHomeLauncher.launch(intent) }
                            .onFailure { viewModel.showStatus("Open Android Settings → Default apps → Home app") }
                    },
                    onRequestAddWidget = { option -> startAddWidgetFlow(option) }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onActivityResumed()
        applySystemNavBarVisibility(viewModel.uiState.value.preferences)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemNavBarVisibility(viewModel.uiState.value.preferences)
        }
    }

    private fun applySystemNavBarVisibility(prefs: MinimalPreferences) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        val osIsNotGestures = SystemNavigationHelper.detectOsNavigationMode(this) != OsNavigationMode.GESTURES
        val shouldHideForcedNavBar =
            prefs.navigationMode == NavigationBarPreference.GESTURES &&
                prefs.hideSystemNavBarInGestureMode &&
                osIsNotGestures
        if (shouldHideForcedNavBar) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHostManager.stopListening()
        viewModel.onActivityStopped()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(BatteryMonitor.EXTRA_OPEN_CHARGING_STUDIO, false)) {
            viewModel.navigateTo(LauncherDestination.ChargingStudio)
        } else if (intent.categories?.contains(Intent.CATEGORY_HOME) == true) {
            viewModel.navigateBackToHome()
        }
    }

    private fun startAddWidgetFlow(option: WidgetProviderOption) {
        val manager = viewModel.widgetHostManager
        val appWidgetId = manager.allocateWidgetId()
        val bound = manager.bindWidgetIfAllowed(appWidgetId, option.providerInfo.provider)
        if (bound) {
            finalizeWidgetAddition(appWidgetId, option)
        } else {
            pendingWidgetId = appWidgetId
            pendingWidgetOption = option
            val bindIntent = manager.buildBindPermissionIntent(appWidgetId, option.providerInfo.provider)
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                manager.deleteWidgetId(appWidgetId)
                viewModel.showStatus("Unable to request Android widget binding permission")
            }
        }
    }

    private fun finalizeWidgetAddition(appWidgetId: Int, option: WidgetProviderOption) {
        val info = option.providerInfo
        if (info.configure != null) {
            runCatching {
                viewModel.widgetHostManager.appWidgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    appWidgetId,
                    0,
                    REQUEST_CONFIGURE_WIDGET,
                    null
                )
            }
        }
        viewModel.persistPlacedWidget(
            appWidgetId = appWidgetId,
            provider = info.provider,
            label = option.label,
            minHeightDp = info.minHeight.coerceAtLeast(110)
        )
    }

    companion object {
        private const val REQUEST_CONFIGURE_WIDGET = 9042
    }
}

@Composable
private fun MinimalLauncherApp(
    viewModel: LauncherViewModel,
    onRequestDefaultHome: () -> Unit,
    onRequestAddWidget: (WidgetProviderOption) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val batteryConscious = state.preferences.batteryConsciousMode
        AnimatedContent(
            targetState = state.destination,
            transitionSpec = {
                if (batteryConscious) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    when {
                        // Released a letter on Home's Alphabet Rail: crisp handoff straight into AppDrawer's spring-settle wave
                        targetState is LauncherDestination.AppDrawer &&
                            (targetState as LauncherDestination.AppDrawer).initialLetter != null -> {
                            fadeIn(tween(110)) togetherWith fadeOut(tween(80))
                        }
                        // Swipe-up / All Apps drawer entry
                        targetState is LauncherDestination.AppDrawer -> {
                            (slideInVertically(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                initialOffsetY = { it / 9 }
                            ) + fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                            )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                        }
                        // Returning to Home from AppDrawer
                        initialState is LauncherDestination.AppDrawer && targetState is LauncherDestination.Home -> {
                            (fadeIn(tween(170)) + scaleIn(
                                initialScale = 0.97f,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 440f)
                            )) togetherWith (slideOutVertically(
                                animationSpec = tween(150),
                                targetOffsetY = { it / 10 }
                            ) + fadeOut(tween(130)))
                        }
                        // Fast Search overlay drop-in
                        targetState is LauncherDestination.Search -> {
                            (slideInVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
                                initialOffsetY = { -it / 12 }
                            ) + fadeIn(tween(150))) togetherWith fadeOut(tween(110))
                        }
                        // Returning to Home from Search
                        initialState is LauncherDestination.Search && targetState is LauncherDestination.Home -> {
                            fadeIn(tween(150)) togetherWith (slideOutVertically(
                                animationSpec = tween(130),
                                targetOffsetY = { -it / 12 }
                            ) + fadeOut(tween(110)))
                        }
                        // Returning to Home from any Studio / Settings / Vault
                        targetState is LauncherDestination.Home -> {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.97f,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 450f)
                            )) togetherWith (fadeOut(tween(130)) + scaleOut(targetScale = 0.95f, animationSpec = tween(130)))
                        }
                        // Opening Studio / Settings / Private Vault / Charging / Lock-Screen
                        else -> {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                            )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.98f, animationSpec = tween(120)))
                        }
                    }
                }
            },
            label = "launcher_destination"
        ) { destination ->
            when (destination) {
                LauncherDestination.Home -> HomeScreen(
                    state = state,
                    widgetHostManager = viewModel.widgetHostManager,
                    loadIcon = viewModel::loadIcon,
                    getShortcuts = viewModel::getAppShortcuts,
                    onLaunchApp = { viewModel.launchApp(it) },
                    onLaunchShortcut = viewModel::launchShortcut,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onReorderFavorite = viewModel::reorderFavorite,
                    onRenameApp = viewModel::renameApp,
                    onSetCustomIcon = viewModel::setCustomIcon,
                    onTogglePrivateVault = viewModel::togglePrivateVaultApp,
                    onToggleHidden = viewModel::toggleHidden,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstallApp,
                    onOpenClock = viewModel::openSystemClock,
                    onOpenCalendar = viewModel::openSystemCalendar,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onGesture = viewModel::handleHomeGesture,
                    onNavigate = viewModel::navigateTo,
                    onRequestSetDefaultLauncher = onRequestDefaultHome,
                    onDismissQuickCustomize = { viewModel.openQuickCustomize(false) }
                )

                is LauncherDestination.AppDrawer -> AppDrawerScreen(
                    state = state,
                    initialLetter = destination.initialLetter,
                    loadIcon = viewModel::loadIcon,
                    getShortcuts = viewModel::getAppShortcuts,
                    onBack = viewModel::navigateBackToHome,
                    onOpenSearch = { viewModel.navigateTo(LauncherDestination.Search) },
                    onOpenPrivateVault = { viewModel.navigateTo(LauncherDestination.PrivateVault) },
                    onLaunchApp = { viewModel.launchApp(it) },
                    onLaunchShortcut = viewModel::launchShortcut,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onReorderFavorite = viewModel::reorderFavorite,
                    onRenameApp = viewModel::renameApp,
                    onSetCustomIcon = viewModel::setCustomIcon,
                    onTogglePrivateVault = viewModel::togglePrivateVaultApp,
                    onToggleHidden = viewModel::toggleHidden,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstallApp
                )

                LauncherDestination.Search -> SearchOverlayScreen(
                    state = state,
                    loadIcon = viewModel::loadIcon,
                    getShortcuts = viewModel::getAppShortcuts,
                    onQueryChange = viewModel::updateSearchQuery,
                    onBack = viewModel::navigateBackToHome,
                    onLaunchApp = { app, query -> viewModel.launchApp(app, query) },
                    onLaunchShortcut = viewModel::launchShortcut,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onRenameApp = viewModel::renameApp,
                    onSetCustomIcon = viewModel::setCustomIcon,
                    onTogglePrivateVault = viewModel::togglePrivateVaultApp,
                    onToggleHidden = viewModel::toggleHidden,
                    onOpenPrivateVault = { viewModel.navigateTo(LauncherDestination.PrivateVault) },
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstallApp,
                    onClearHistory = viewModel::clearSearchHistory
                )

                LauncherDestination.PrivateVault -> PrivateVaultScreen(
                    state = state,
                    loadIcon = viewModel::loadIcon,
                    getShortcuts = viewModel::getAppShortcuts,
                    onBack = viewModel::navigateBackToHome,
                    onUnlockSuccess = { viewModel.setPrivateVaultUnlocked(true) },
                    onLockNow = { lockSystem -> viewModel.lockPrivateVault(lockSystem) },
                    onLaunchApp = { viewModel.launchApp(it) },
                    onLaunchShortcut = viewModel::launchShortcut,
                    onToggleVaultApp = viewModel::togglePrivateVaultApp,
                    onRenameApp = viewModel::renameApp,
                    onSetCustomIcon = viewModel::setCustomIcon,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstallApp,
                    onRequestSystemPrivateSpaceLock = viewModel::requestSystemPrivateSpaceLock,
                    onOpenSystemPrivateSpaceSettings = viewModel::openSystemPrivateSpaceSettings,
                    onUpdatePreferences = viewModel::updatePreferences
                )

                LauncherDestination.ChargingStudio -> ChargingStudioScreen(
                    telemetry = state.battery,
                    preferences = state.preferences,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onBack = viewModel::navigateBackToHome,
                    surgeTriggerId = state.chargingSurgeId,
                    onTriggerSurgePreview = viewModel::triggerChargingEffectPreview
                )

                LauncherDestination.LockScreenCompanion -> LockScreenCompanionScreen(
                    preferences = state.preferences,
                    battery = state.battery,
                    activeNotificationCount = state.activeNotifications.size,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onShowMessage = viewModel::showStatus,
                    onBack = viewModel::navigateBackToHome
                )

                LauncherDestination.NotificationHub -> NotificationHubScreen(
                    state = state,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onClearHistory = viewModel::clearNotificationHistory,
                    onBack = viewModel::navigateBackToHome
                )

                LauncherDestination.WidgetManager -> WidgetManagerScreen(
                    state = state,
                    onRequestAddWidget = onRequestAddWidget,
                    onResizeWidget = viewModel::resizeWidget,
                    onMoveWidget = viewModel::moveWidget,
                    onRemoveWidget = viewModel::removeWidget,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onBack = viewModel::navigateBackToHome
                )

                LauncherDestination.Settings -> SettingsDashboardScreen(
                    state = state,
                    cacheStatsProvider = viewModel::getIconCacheStats,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onNavigateDestination = viewModel::navigateTo,
                    onRequestSetDefaultLauncher = onRequestDefaultHome,
                    onUnhideApp = viewModel::toggleHidden,
                    onRefreshApps = viewModel::refreshApps,
                    onClearIconCache = viewModel::clearIconCache,
                    onClearSearchHistory = viewModel::clearSearchHistory,
                    onClearNotificationHistory = viewModel::clearNotificationHistory,
                    onExportBackup = viewModel::exportBackupJson,
                    onImportBackup = viewModel::importBackupJson,
                    onResetAll = viewModel::resetAllPreferences,
                    onShowMessage = viewModel::showStatus,
                    onBack = viewModel::navigateBackToHome
                )
            }
        }

        // Only render MINIMAL's bottom gesture pill when the system 3-button bar is GENUINELY hidden
        // (zero nav-bar bottom inset & system nav bar reported hidden). This guarantees the pill NEVER
        // collides with Xiaomi MIUI / HyperOS forced 3-button navigation icons.
        val context = androidx.compose.ui.platform.LocalContext.current
        val density = LocalDensity.current
        val hostView = LocalView.current
        val navBarBottomInsetPx = WindowInsets.navigationBars.getBottom(density)
        val systemNavActuallyVisible = ViewCompat.getRootWindowInsets(hostView)
            ?.isVisible(WindowInsetsCompat.Type.navigationBars())
            ?: (navBarBottomInsetPx > 0)
        val showMinimalPill = state.preferences.navigationMode == NavigationBarPreference.GESTURES &&
            state.preferences.hideSystemNavBarInGestureMode &&
            !systemNavActuallyVisible &&
            navBarBottomInsetPx == 0 &&
            SystemNavigationHelper.detectOsNavigationMode(context) != OsNavigationMode.GESTURES
        if (showMinimalPill) {
            MinimalGesturePillBar(
                isOnHome = state.destination is LauncherDestination.Home,
                hapticsEnabled = state.preferences.hapticsEnabled,
                onSwipeUpHomeOrDrawer = {
                    if (state.destination is LauncherDestination.Home) {
                        viewModel.navigateTo(LauncherDestination.AppDrawer())
                    } else {
                        viewModel.navigateBackToHome()
                    }
                },
                onSwipeUpHoldRecents = {
                    val triggered = MinimalNavigationAccessibilityService.performRecentsAction()
                    if (!triggered) {
                        viewModel.showStatus("Enable Minimal Navigation Gestures in Settings → Gestures & Navigation for Recents")
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
