package com.example.features.launcher

import android.app.Application
import android.content.ComponentName
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MinimalApplication
import com.example.core.database.AppMetadataEntity
import com.example.core.database.NotificationLogEntity
import com.example.core.database.PlacedWidgetEntity
import com.example.core.database.SearchHistoryEntity
import com.example.core.preferences.GestureAction
import com.example.core.preferences.MinimalPreferences
import com.example.features.gestures.GestureResolver
import com.example.features.gestures.HomeGestureType
import com.example.platform.battery.BatteryTelemetry
import com.example.platform.notifications.ActiveNotificationItem
import com.example.platform.notifications.NotificationStateStore
import com.example.platform.packages.AppSearchEngine
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.DefaultLauncherHelper
import com.example.platform.packages.IconCacheStats
import com.example.platform.packages.IconPackInfo
import com.example.platform.packages.InstalledApp
import com.example.platform.packages.LaunchResult
import com.example.platform.packages.PrivateSpaceStatus
import com.example.platform.widgets.WidgetProviderOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class LauncherDestination {
    data object Home : LauncherDestination()
    data class AppDrawer(val initialLetter: Char? = null) : LauncherDestination()
    data object Search : LauncherDestination()
    data object Settings : LauncherDestination()
    data object ChargingStudio : LauncherDestination()
    data object LockScreenCompanion : LauncherDestination()
    data object NotificationHub : LauncherDestination()
    data object WidgetManager : LauncherDestination()
    data object PrivateVault : LauncherDestination()
}

data class LauncherUiState(
    val destination: LauncherDestination = LauncherDestination.Home,
    val preferences: MinimalPreferences = MinimalPreferences(),
    val allApps: List<InstalledApp> = emptyList(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val favoriteApps: List<InstalledApp> = emptyList(),
    val recentApps: List<InstalledApp> = emptyList(),
    val recentlyInstalledApps: List<InstalledApp> = emptyList(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val privateVaultApps: List<InstalledApp> = emptyList(),
    val systemPrivateSpaceApps: List<InstalledApp> = emptyList(),
    val privateSpaceStatus: PrivateSpaceStatus = PrivateSpaceStatus(),
    val isPrivateVaultUnlocked: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<InstalledApp> = emptyList(),
    val recentSearches: List<SearchHistoryEntity> = emptyList(),
    val placedWidgets: List<PlacedWidgetEntity> = emptyList(),
    val availableWidgetProviders: List<WidgetProviderOption> = emptyList(),
    val activeNotifications: List<ActiveNotificationItem> = emptyList(),
    val badgeCounts: Map<String, Int> = emptyMap(),
    val notificationHistory: List<NotificationLogEntity> = emptyList(),
    val isNotificationAccessGranted: Boolean = false,
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val isDefaultLauncher: Boolean = false,
    val showQuickCustomizeSheet: Boolean = false,
    val chargingSurgeId: Int = 0,
    val statusMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MinimalApplication
    private val prefsRepo = app.preferencesRepository
    private val db = app.database
    val appsRepo = app.installedAppsRepository
    val batteryMonitor = app.batteryMonitor
    val widgetHostManager = app.widgetHostManager

    private val _destination = MutableStateFlow<LauncherDestination>(LauncherDestination.Home)
    private val _searchQuery = MutableStateFlow("")
    private val _isDefaultLauncher = MutableStateFlow(DefaultLauncherHelper.isDefaultHomeLauncher(application))
    private val _isNotificationGranted = MutableStateFlow(NotificationStateStore.isNotificationAccessGranted(application))
    private val _showQuickCustomizeSheet = MutableStateFlow(false)
    private val _chargingSurgeId = MutableStateFlow(0)
    private val _isPrivateVaultUnlocked = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _widgetProviders = MutableStateFlow<List<WidgetProviderOption>>(emptyList())

    private var wasPluggedIn: Boolean? = null
    private var autoOpenedChargingStudio: Boolean = false
    private var awaitingSystemPrivateSpaceUnlock: Boolean = false

    val preferences: StateFlow<MinimalPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, MinimalPreferences())

    val batteryTelemetry: StateFlow<BatteryTelemetry> = batteryMonitor.observeBattery()
        .stateIn(viewModelScope, SharingStarted.Eagerly, BatteryTelemetry())

    private val mergedAppsFlow: StateFlow<List<InstalledApp>> = combine(
        appsRepo.rawApps,
        db.appMetadataDao().observeAll()
    ) { rawList, metadataList ->
        val metaMap = metadataList.associateBy { it.componentKey }
        rawList.map { raw ->
            val meta = metaMap[raw.componentKey]
            InstalledApp(
                componentKey = raw.componentKey,
                packageName = raw.packageName,
                className = raw.className,
                originalLabel = raw.originalLabel,
                displayLabel = meta?.customLabel?.takeIf { it.isNotBlank() } ?: raw.originalLabel,
                userHandle = raw.userHandle,
                isWorkProfile = raw.isWorkProfile,
                isPrivateSpace = raw.isPrivateSpace,
                installedAt = raw.installedAt,
                isFavorite = meta?.isFavorite ?: false,
                favoriteOrder = meta?.favoriteOrder ?: 0,
                isHidden = meta?.isHidden ?: false,
                isInPrivateVault = meta?.isInPrivateVault ?: false,
                launchCount = meta?.launchCount ?: 0,
                lastLaunchedAt = meta?.lastLaunchedAt ?: 0L,
                customIconKey = meta?.customIconKey,
                appCategory = raw.appCategory
            )
        }.sortedBy { it.displayLabel.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val mergedPrivateSpaceAppsFlow: StateFlow<List<InstalledApp>> = combine(
        appsRepo.privateSpaceApps,
        db.appMetadataDao().observeAll()
    ) { rawPrivate, metadataList ->
        val metaMap = metadataList.associateBy { it.componentKey }
        rawPrivate.map { raw ->
            val meta = metaMap[raw.componentKey]
            InstalledApp(
                componentKey = raw.componentKey,
                packageName = raw.packageName,
                className = raw.className,
                originalLabel = raw.originalLabel,
                displayLabel = meta?.customLabel?.takeIf { it.isNotBlank() } ?: raw.originalLabel,
                userHandle = raw.userHandle,
                isWorkProfile = false,
                isPrivateSpace = true,
                installedAt = raw.installedAt,
                isFavorite = false,
                favoriteOrder = 0,
                isHidden = false,
                isInPrivateVault = true,
                launchCount = meta?.launchCount ?: 0,
                lastLaunchedAt = meta?.lastLaunchedAt ?: 0L,
                customIconKey = meta?.customIconKey,
                appCategory = raw.appCategory
            )
        }.sortedBy { it.displayLabel.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val auxStateFlow = combine(
        _destination,
        _searchQuery,
        _isDefaultLauncher,
        _isNotificationGranted,
        _showQuickCustomizeSheet
    ) { dest, query, isDefault, notifGranted, quickSheet ->
        AuxState(dest, query, isDefault, notifGranted, quickSheet)
    }

    private val roomStateFlow = combine(
        db.searchHistoryDao().observeRecent(),
        db.placedWidgetDao().observeAll(),
        db.notificationLogDao().observeRecent(),
        _widgetProviders,
        _statusMessage
    ) { searches, widgets, notifHistory, providers, msg ->
        RoomAuxState(searches, widgets, notifHistory, providers, msg)
    }

    private val notifStateFlow = combine(
        NotificationStateStore.activeNotifications,
        NotificationStateStore.badgeCountsByPackage,
        batteryTelemetry,
        appsRepo.iconPacks,
        _chargingSurgeId
    ) { activeNotifs, badges, battery, iconPacks, surgeId ->
        SystemAuxState(activeNotifs, badges, battery, iconPacks, surgeId)
    }

    private val privateVaultAuxFlow = combine(
        mergedPrivateSpaceAppsFlow,
        appsRepo.privateSpaceStatus,
        _isPrivateVaultUnlocked
    ) { sysPrivateApps, privateStatus, vaultUnlocked ->
        PrivateVaultAuxState(sysPrivateApps, privateStatus, vaultUnlocked)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        combine(preferences, mergedAppsFlow, privateVaultAuxFlow) { prefs, apps, vaultAux ->
            Triple(prefs, apps, vaultAux)
        },
        auxStateFlow,
        roomStateFlow,
        notifStateFlow
    ) { (prefs, apps, vaultAux), aux, room, sys ->
        val visible = apps.filterNot { it.isHidden || it.isInPrivateVault }
        val vaulted = apps.filter { it.isInPrivateVault }
        val favorites = visible
            .filter { it.isFavorite }
            .sortedWith(compareBy<InstalledApp> { it.favoriteOrder }.thenBy { it.displayLabel.lowercase() })
        val recents = visible
            .filter { it.lastLaunchedAt > 0L }
            .sortedByDescending { it.lastLaunchedAt }
            .take(7)
        val recentlyInstalled = visible
            .filter { it.installedAt > 0L }
            .sortedByDescending { it.installedAt }
            .take(12)
        val hidden = apps.filter { it.isHidden && !it.isInPrivateVault }
        val searchResults = if (aux.searchQuery.isBlank()) {
            emptyList()
        } else {
            AppSearchEngine.search(visible, aux.searchQuery, includeHidden = false)
        }

        LauncherUiState(
            destination = aux.destination,
            preferences = prefs,
            allApps = apps,
            visibleApps = visible,
            favoriteApps = favorites,
            recentApps = recents,
            recentlyInstalledApps = recentlyInstalled,
            hiddenApps = hidden,
            privateVaultApps = vaulted,
            systemPrivateSpaceApps = vaultAux.systemPrivateSpaceApps,
            privateSpaceStatus = vaultAux.privateSpaceStatus,
            isPrivateVaultUnlocked = vaultAux.isPrivateVaultUnlocked,
            searchQuery = aux.searchQuery,
            searchResults = searchResults,
            recentSearches = room.searches,
            placedWidgets = room.widgets,
            availableWidgetProviders = room.providers,
            activeNotifications = sys.activeNotifications,
            badgeCounts = sys.badgeCounts,
            notificationHistory = room.notifHistory,
            isNotificationAccessGranted = aux.isNotificationGranted,
            battery = sys.battery,
            iconPacks = sys.iconPacks,
            isDefaultLauncher = aux.isDefaultLauncher,
            showQuickCustomizeSheet = aux.showQuickCustomizeSheet,
            chargingSurgeId = sys.chargingSurgeId,
            statusMessage = room.statusMessage
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherUiState())

    init {
        appsRepo.registerPackageObserver()
        viewModelScope.launch {
            appsRepo.refreshInstalledApps()
            refreshWidgetProviders()
        }

        // Sync active icon pack with repository when preference changes
        viewModelScope.launch {
            preferences.map { it.selectedIconPackPackage }.distinctUntilChanged().collect { pack ->
                appsRepo.setActiveIconPack(pack)
            }
        }

        // Immediate ACTION_POWER_CONNECTED / DISCONNECTED reaction (zero sticky delay)
        viewModelScope.launch {
            batteryMonitor.connectionEvents.collect { event ->
                when (event) {
                    is com.example.platform.battery.BatteryMonitor.PowerConnectionEvent.Connected -> {
                        wasPluggedIn = true
                        onChargerPluggedIn(event.telemetry)
                    }
                    is com.example.platform.battery.BatteryMonitor.PowerConnectionEvent.Disconnected -> {
                        wasPluggedIn = false
                        onChargerUnplugged()
                    }
                }
            }
        }

        // Fallback observer for devices where only ACTION_BATTERY_CHANGED updates plugged state
        viewModelScope.launch {
            batteryTelemetry.collect { telemetry ->
                val previous = wasPluggedIn
                wasPluggedIn = telemetry.isPluggedIn
                if (previous == false && telemetry.isPluggedIn) {
                    onChargerPluggedIn(telemetry)
                } else if (previous == true && !telemetry.isPluggedIn) {
                    onChargerUnplugged()
                }
            }
        }
    }

    private fun onChargerPluggedIn(telemetry: BatteryTelemetry) {
        val prefs = preferences.value
        _chargingSurgeId.value += 1
        if (prefs.chargingNotificationEnabled) {
            batteryMonitor.postOptionalChargingNotification(telemetry)
        }
        if (prefs.autoOpenChargingStudioInApp) {
            autoOpenedChargingStudio = _destination.value != LauncherDestination.ChargingStudio
            _showQuickCustomizeSheet.value = false
            _destination.value = LauncherDestination.ChargingStudio
        }
    }

    private fun onChargerUnplugged() {
        batteryMonitor.dismissChargingNotification()
        if (autoOpenedChargingStudio && _destination.value == LauncherDestination.ChargingStudio) {
            autoOpenedChargingStudio = false
            _destination.value = LauncherDestination.Home
        }
    }

    fun triggerChargingEffectPreview() {
        _chargingSurgeId.value += 1
    }

    override fun onCleared() {
        super.onCleared()
        appsRepo.unregisterPackageObserver()
    }

    fun refreshSystemStatus() {
        _isDefaultLauncher.value = DefaultLauncherHelper.isDefaultHomeLauncher(app)
        _isNotificationGranted.value = NotificationStateStore.isNotificationAccessGranted(app)
    }

    fun refreshApps() {
        viewModelScope.launch {
            appsRepo.refreshInstalledApps()
            showStatus("Application index refreshed")
        }
    }

    fun refreshWidgetProviders() {
        viewModelScope.launch(Dispatchers.IO) {
            _widgetProviders.value = widgetHostManager.discoverProviders()
        }
    }

    fun navigateTo(destination: LauncherDestination) {
        if (destination !is LauncherDestination.Search) {
            _searchQuery.value = ""
        }
        if (destination !is LauncherDestination.PrivateVault) {
            _isPrivateVaultUnlocked.value = false
        }
        _showQuickCustomizeSheet.value = false
        _destination.value = destination
        if (destination is LauncherDestination.WidgetManager) {
            refreshWidgetProviders()
        } else if (destination is LauncherDestination.PrivateVault) {
            viewModelScope.launch { appsRepo.refreshPrivateSpaceOnly() }
        }
    }

    fun navigateBackToHome() {
        _searchQuery.value = ""
        _showQuickCustomizeSheet.value = false
        awaitingSystemPrivateSpaceUnlock = false
        _isPrivateVaultUnlocked.value = false
        _destination.value = LauncherDestination.Home
    }

    fun setPrivateVaultUnlocked(unlocked: Boolean) {
        _isPrivateVaultUnlocked.value = unlocked
        if (unlocked) {
            viewModelScope.launch { appsRepo.refreshPrivateSpaceOnly() }
        }
    }

    fun onActivityResumed() {
        refreshSystemStatus()
        if (_destination.value is LauncherDestination.PrivateVault) {
            appsRepo.onHostActivityResumedInVault()
        }
        awaitingSystemPrivateSpaceUnlock = false
    }

    fun onActivityStopped() {
        // Keep MINIMAL Private Vault unlocked if the user is merely answering Android's
        // System Private Space biometric/PIN prompt on top of our Activity.
        if (awaitingSystemPrivateSpaceUnlock) return
        lockPrivateVault(alsoLockSystemPrivateSpace = false)
    }

    fun lockPrivateVault(alsoLockSystemPrivateSpace: Boolean = false) {
        awaitingSystemPrivateSpaceUnlock = false
        _isPrivateVaultUnlocked.value = false
        if (alsoLockSystemPrivateSpace && appsRepo.privateSpaceStatus.value.hasSystemPrivateProfile) {
            appsRepo.requestSystemPrivateSpaceLock(true)
        }
    }

    fun requestSystemPrivateSpaceLock(locked: Boolean) {
        if (!locked) {
            awaitingSystemPrivateSpaceUnlock = true
        }
        val ok = appsRepo.requestSystemPrivateSpaceLock(locked)
        if (locked) {
            awaitingSystemPrivateSpaceUnlock = false
            if (ok) {
                showStatus("Android Private Space locked")
            } else {
                showStatus("Lock Private Space from Android quick settings")
            }
        } else if (!ok && !uiState.value.isDefaultLauncher) {
            awaitingSystemPrivateSpaceUnlock = false
            showStatus("Set MINIMAL as default Home app to unlock Android Private Space directly")
        }
    }

    fun openSystemPrivateSpaceSettings() {
        val opened = appsRepo.openSystemPrivateSpaceSettings()
        if (!opened) {
            showStatus("Open Android Settings → Privacy → Private Space")
        }
    }

    fun openQuickCustomize(open: Boolean) {
        _showQuickCustomizeSheet.value = open
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun handleHomeGesture(gesture: HomeGestureType) {
        val action = GestureResolver.resolveAction(gesture, preferences.value)
        executeGestureAction(action)
    }

    fun executeGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_APP_DRAWER -> navigateTo(LauncherDestination.AppDrawer())
            GestureAction.OPEN_SEARCH -> navigateTo(LauncherDestination.Search)
            GestureAction.OPEN_CUSTOMIZATION -> _showQuickCustomizeSheet.value = true
            GestureAction.OPEN_SETTINGS -> navigateTo(LauncherDestination.Settings)
            GestureAction.OPEN_CHARGING_STUDIO -> navigateTo(LauncherDestination.ChargingStudio)
            GestureAction.OPEN_LOCKSCREEN_COMPANION -> navigateTo(LauncherDestination.LockScreenCompanion)
            GestureAction.OPEN_NOTIFICATIONS -> navigateTo(LauncherDestination.NotificationHub)
            GestureAction.OPEN_PRIVATE_VAULT -> navigateTo(LauncherDestination.PrivateVault)
            GestureAction.EXPAND_QUICK_SETTINGS -> {
                val expanded = DefaultLauncherHelper.openQuickSettingsOrPanel(app)
                if (!expanded) {
                    showStatus("Opened System Settings (Android restricts direct shade expansion)")
                }
            }
        }
    }

    fun launchApp(target: InstalledApp, fromSearchQuery: String? = null) {
        val result = appsRepo.launchApp(target)
        when (result) {
            is LaunchResult.Success -> {
                viewModelScope.launch {
                    val existing = db.appMetadataDao().getByKey(target.componentKey)
                    val updated = (existing ?: AppMetadataEntity(
                        componentKey = target.componentKey,
                        packageName = target.packageName
                    )).copy(
                        launchCount = (existing?.launchCount ?: 0) + 1,
                        lastLaunchedAt = System.currentTimeMillis()
                    )
                    db.appMetadataDao().upsert(updated)
                    if (!fromSearchQuery.isNullOrBlank() && preferences.value.saveSearchHistory) {
                        db.searchHistoryDao().upsert(
                            SearchHistoryEntity(
                                query = fromSearchQuery.trim(),
                                lastMatchedComponent = target.componentKey,
                                searchedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            is LaunchResult.Failure -> {
                showStatus(result.reason)
                refreshApps()
            }
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        val result = appsRepo.launchShortcut(shortcut)
        if (result is LaunchResult.Failure) {
            showStatus(result.reason)
        }
    }

    fun getAppShortcuts(target: InstalledApp): List<AppShortcutItem> = appsRepo.getAppShortcuts(target)

    suspend fun loadIcon(target: InstalledApp): ImageBitmap? = appsRepo.loadAppIcon(target)

    fun toggleFavorite(target: InstalledApp) {
        viewModelScope.launch {
            val existing = db.appMetadataDao().getByKey(target.componentKey)
            val nowFav = !(existing?.isFavorite ?: target.isFavorite)
            val nextOrder = if (nowFav) (uiState.value.favoriteApps.size + 1) else 0
            db.appMetadataDao().upsert(
                (existing ?: AppMetadataEntity(
                    componentKey = target.componentKey,
                    packageName = target.packageName
                )).copy(
                    isFavorite = nowFav,
                    favoriteOrder = nextOrder
                )
            )
            showStatus(if (nowFav) "Pinned ${target.displayLabel} to Home" else "Removed ${target.displayLabel} from Home")
        }
    }

    fun reorderFavorite(target: InstalledApp, delta: Int) {
        viewModelScope.launch {
            val favs = uiState.value.favoriteApps.toMutableList()
            val idx = favs.indexOfFirst { it.componentKey == target.componentKey }
            val nextIdx = (idx + delta).coerceIn(0, favs.lastIndex)
            if (idx >= 0 && idx != nextIdx) {
                val moved = favs.removeAt(idx)
                favs.add(nextIdx, moved)
                favs.forEachIndexed { order, fav ->
                    val existing = db.appMetadataDao().getByKey(fav.componentKey)
                    db.appMetadataDao().upsert(
                        (existing ?: AppMetadataEntity(
                            componentKey = fav.componentKey,
                            packageName = fav.packageName,
                            isFavorite = true
                        )).copy(isFavorite = true, favoriteOrder = order)
                    )
                }
            }
        }
    }

    fun openSystemClock() {
        val intent = android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(intent) }
            .onFailure { showStatus("No clock app found") }
    }

    fun openSystemCalendar() {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_APP_CALENDAR)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(intent) }
            .onFailure { showStatus("No calendar app found") }
    }

    fun renameApp(target: InstalledApp, newLabel: String?) {
        viewModelScope.launch {
            val cleaned = newLabel?.trim()?.takeIf { it.isNotEmpty() && it != target.originalLabel }
            val existing = db.appMetadataDao().getByKey(target.componentKey)
            db.appMetadataDao().upsert(
                (existing ?: AppMetadataEntity(
                    componentKey = target.componentKey,
                    packageName = target.packageName
                )).copy(customLabel = cleaned)
            )
            showStatus(if (cleaned != null) "Renamed to $cleaned" else "Restored default name")
        }
    }

    fun setCustomIcon(target: InstalledApp, iconKey: String?) {
        viewModelScope.launch {
            val cleaned = iconKey?.trim()?.takeIf { it.isNotEmpty() }
            val existing = db.appMetadataDao().getByKey(target.componentKey)
            db.appMetadataDao().upsert(
                (existing ?: AppMetadataEntity(
                    componentKey = target.componentKey,
                    packageName = target.packageName
                )).copy(customIconKey = cleaned)
            )
            showStatus(
                when {
                    cleaned == null -> "Restored auto icon for ${target.displayLabel}"
                    cleaned == "system" -> "Using system icon for ${target.displayLabel}"
                    cleaned == "adaptive_mono" -> "Using auto monochrome icon for ${target.displayLabel}"
                    cleaned == "monogram" -> "Using letter badge for ${target.displayLabel}"
                    cleaned.startsWith("maker:") -> "Applied custom-made icon for ${target.displayLabel}"
                    cleaned.startsWith("photo") -> "Applied gallery image icon for ${target.displayLabel}"
                    else -> "Updated custom icon for ${target.displayLabel}"
                }
            )
        }
    }

    fun toggleHidden(target: InstalledApp) {
        viewModelScope.launch {
            val existing = db.appMetadataDao().getByKey(target.componentKey)
            val nowHidden = !(existing?.isHidden ?: target.isHidden)
            db.appMetadataDao().upsert(
                (existing ?: AppMetadataEntity(
                    componentKey = target.componentKey,
                    packageName = target.packageName
                )).copy(
                    isHidden = nowHidden,
                    isFavorite = if (nowHidden) false else (existing?.isFavorite ?: false)
                )
            )
            showStatus(if (nowHidden) "Hidden ${target.displayLabel}" else "Restored ${target.displayLabel}")
        }
    }

    fun togglePrivateVaultApp(target: InstalledApp) {
        if (target.isPrivateSpace) {
            showStatus("${target.displayLabel} is managed by Android Private Space")
            return
        }
        viewModelScope.launch {
            val existing = db.appMetadataDao().getByKey(target.componentKey)
            val nowVaulted = !(existing?.isInPrivateVault ?: target.isInPrivateVault)
            db.appMetadataDao().upsert(
                (existing ?: AppMetadataEntity(
                    componentKey = target.componentKey,
                    packageName = target.packageName
                )).copy(
                    isInPrivateVault = nowVaulted,
                    isFavorite = if (nowVaulted) false else (existing?.isFavorite ?: false),
                    isHidden = if (nowVaulted) false else (existing?.isHidden ?: false)
                )
            )
            showStatus(
                if (nowVaulted) "Moved ${target.displayLabel} to Private Vault"
                else "Removed ${target.displayLabel} from Private Vault"
            )
        }
    }

    fun openAppInfo(packageName: String) = appsRepo.openAppInfo(packageName)

    fun uninstallApp(packageName: String) = appsRepo.requestUninstall(packageName)

    fun clearSearchHistory() {
        viewModelScope.launch {
            db.searchHistoryDao().clearAll()
            showStatus("Search history cleared")
        }
    }

    fun deleteSearchItem(query: String) {
        viewModelScope.launch { db.searchHistoryDao().delete(query) }
    }

    fun persistPlacedWidget(appWidgetId: Int, provider: ComponentName, label: String, minHeightDp: Int) {
        viewModelScope.launch {
            val nextOrder = uiState.value.placedWidgets.size
            db.placedWidgetDao().upsert(
                PlacedWidgetEntity(
                    appWidgetId = appWidgetId,
                    providerComponent = provider.flattenToString(),
                    label = label,
                    heightDp = minHeightDp.coerceIn(100, 320),
                    sortOrder = nextOrder
                )
            )
            updatePreferences { it.copy(showWidgetsOnHome = true) }
            showStatus("Added $label widget")
        }
    }

    fun resizeWidget(widgetId: Int, newHeightDp: Int) {
        viewModelScope.launch {
            db.placedWidgetDao().updateHeight(widgetId, newHeightDp.coerceIn(90, 360))
        }
    }

    fun moveWidget(widgetId: Int, delta: Int) {
        viewModelScope.launch {
            val list = uiState.value.placedWidgets.toMutableList()
            val idx = list.indexOfFirst { it.appWidgetId == widgetId }
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx >= 0 && idx != targetIdx) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
                list.forEachIndexed { index, entity ->
                    db.placedWidgetDao().updateOrder(entity.appWidgetId, index)
                }
            }
        }
    }

    fun removeWidget(widgetId: Int) {
        viewModelScope.launch {
            widgetHostManager.deleteWidgetId(widgetId)
            db.placedWidgetDao().deleteById(widgetId)
            showStatus("Widget removed")
        }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            db.notificationLogDao().clearAll()
            showStatus("Local notification history cleared")
        }
    }

    fun updatePreferences(transform: (MinimalPreferences) -> MinimalPreferences) {
        viewModelScope.launch {
            prefsRepo.update(transform)
        }
    }

    fun resetAllPreferences() {
        viewModelScope.launch {
            prefsRepo.resetToDefaults()
            showStatus("Settings reset to MINIMAL defaults")
        }
    }

    suspend fun exportBackupJson(): String = prefsRepo.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = prefsRepo.importBackupJson(json)
            if (result.isSuccess) {
                showStatus("Backup restored successfully")
            } else {
                showStatus("Backup file is invalid or corrupted")
            }
        }
    }

    fun getIconCacheStats(): IconCacheStats = appsRepo.getCacheStats()

    fun clearIconCache() {
        appsRepo.clearIconCache()
        showStatus("Icon cache cleared")
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    private data class AuxState(
        val destination: LauncherDestination,
        val searchQuery: String,
        val isDefaultLauncher: Boolean,
        val isNotificationGranted: Boolean,
        val showQuickCustomizeSheet: Boolean
    )

    private data class RoomAuxState(
        val searches: List<SearchHistoryEntity>,
        val widgets: List<PlacedWidgetEntity>,
        val notifHistory: List<NotificationLogEntity>,
        val providers: List<WidgetProviderOption>,
        val statusMessage: String?
    )

    private data class SystemAuxState(
        val activeNotifications: List<ActiveNotificationItem>,
        val badgeCounts: Map<String, Int>,
        val battery: BatteryTelemetry,
        val iconPacks: List<IconPackInfo>,
        val chargingSurgeId: Int
    )

    private data class PrivateVaultAuxState(
        val systemPrivateSpaceApps: List<InstalledApp>,
        val privateSpaceStatus: PrivateSpaceStatus,
        val isPrivateVaultUnlocked: Boolean
    )
}
