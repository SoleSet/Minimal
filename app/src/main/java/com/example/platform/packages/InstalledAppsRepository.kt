package com.example.platform.packages

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

data class RawDiscoveredApp(
    val componentKey: String,
    val packageName: String,
    val className: String,
    val originalLabel: String,
    val userHandle: UserHandle?,
    val isWorkProfile: Boolean,
    val isPrivateSpace: Boolean = false,
    val installedAt: Long
)

data class IconCacheStats(
    val cachedCount: Int,
    val maxCapacity: Int,
    val hitCount: Int,
    val missCount: Int
)

class InstalledAppsRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        context.getSystemService(Context.USER_SERVICE) as? UserManager

    private val _rawApps = MutableStateFlow<List<RawDiscoveredApp>>(emptyList())
    val rawApps: StateFlow<List<RawDiscoveredApp>> = _rawApps.asStateFlow()

    /**
     * Strictly separated Android 15+ System Private Space apps.
     * Always empty while the Private Space profile is locked (quiet mode enabled).
     */
    private val _privateSpaceApps = MutableStateFlow<List<RawDiscoveredApp>>(emptyList())
    val privateSpaceApps: StateFlow<List<RawDiscoveredApp>> = _privateSpaceApps.asStateFlow()

    private val _privateSpaceStatus = MutableStateFlow(
        PrivateSpaceStatus(isSupportedByOs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)
    )
    val privateSpaceStatus: StateFlow<PrivateSpaceStatus> = _privateSpaceStatus.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val iconCache = object : LruCache<String, ImageBitmap>(180) {}
    private var activeIconPackPackage: String? = null
    private var iconPackMap: Map<String, String> = emptyMap()
    private var callbackRegistered = false
    private var profileReceiverRegistered = false

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            evictPackageFromCache(packageName)
            refreshNowAsync()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            refreshNowAsync()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            evictPackageFromCache(packageName)
            refreshNowAsync()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            refreshNowAsync()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            packageNames.forEach(::evictPackageFromCache)
            refreshNowAsync()
        }
    }

    private val profileAvailabilityReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_PROFILE_AVAILABLE,
                Intent.ACTION_PROFILE_UNAVAILABLE,
                Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
                Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE -> {
                    refreshNowAsync()
                }
            }
        }
    }

    private fun refreshNowAsync() {
        val snapshot = discoverInstalledAppsSync()
        _rawApps.value = snapshot.standardApps
        _privateSpaceApps.value = snapshot.privateApps
        _privateSpaceStatus.value = snapshot.privateStatus
        _iconPacks.value = discoverIconPacksSync()
    }

    fun registerPackageObserver() {
        if (!callbackRegistered) {
            try {
                launcherApps?.registerCallback(launcherAppsCallback)
                callbackRegistered = true
            } catch (_: SecurityException) {
                // Safely ignored if OEM restricts callback registration
            }
        }
        if (!profileReceiverRegistered) {
            try {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                    addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        addAction(Intent.ACTION_PROFILE_AVAILABLE)
                        addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                    }
                }
                ContextCompat.registerReceiver(
                    context,
                    profileAvailabilityReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                profileReceiverRegistered = true
            } catch (_: Exception) {
                // Safely ignore on restricted OEMs
            }
        }
    }

    fun unregisterPackageObserver() {
        if (callbackRegistered) {
            try {
                launcherApps?.unregisterCallback(launcherAppsCallback)
            } catch (_: Exception) {
                // Safe cleanup
            } finally {
                callbackRegistered = false
            }
        }
        if (profileReceiverRegistered) {
            try {
                context.unregisterReceiver(profileAvailabilityReceiver)
            } catch (_: Exception) {
                // Safe cleanup
            } finally {
                profileReceiverRegistered = false
            }
        }
    }

    suspend fun refreshInstalledApps() = withContext(Dispatchers.IO) {
        val snapshot = discoverInstalledAppsSync()
        _rawApps.value = snapshot.standardApps
        _privateSpaceApps.value = snapshot.privateApps
        _privateSpaceStatus.value = snapshot.privateStatus
        _iconPacks.value = discoverIconPacksSync()
    }

    /**
     * Requests Android 15+ to lock (`locked = true`) or unlock (`locked = false`) the system
     * Private Space profile via UserManager.requestQuietModeEnabled.
     */
    fun requestSystemPrivateSpaceLock(locked: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val handle = _privateSpaceStatus.value.privateUserHandle ?: return false
        val um = userManager ?: return false
        return runCatching {
            val result = um.requestQuietModeEnabled(locked, handle)
            refreshNowAsync()
            result
        }.getOrDefault(false)
    }

    fun openSystemPrivateSpaceSettings(): Boolean {
        val candidates = listOf(
            Intent("android.settings.PRIVATE_SPACE_SETTINGS"),
            Intent(Settings.ACTION_PRIVACY_SETTINGS),
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        )
        for (candidate in candidates) {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching {
                context.startActivity(candidate)
                true
            }.getOrDefault(false)
            if (started) return true
        }
        return false
    }

    private fun isPrivateProfile(profile: UserHandle, myHandle: UserHandle): Boolean {
        if (profile == myHandle) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        val lApps = launcherApps ?: return false
        return runCatching {
            val userInfo = lApps.getLauncherUserInfo(profile)
            userInfo?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
        }.getOrDefault(false)
    }

    private data class DiscoverySnapshot(
        val standardApps: List<RawDiscoveredApp>,
        val privateApps: List<RawDiscoveredApp>,
        val privateStatus: PrivateSpaceStatus
    )

    private fun discoverInstalledAppsSync(): DiscoverySnapshot {
        val myPkg = context.packageName
        val standardResults = LinkedHashMap<String, RawDiscoveredApp>()
        val privateResults = LinkedHashMap<String, RawDiscoveredApp>()
        val myHandle = Process.myUserHandle()

        val profiles = runCatching { userManager?.userProfiles }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(myHandle)

        var detectedPrivateHandle: UserHandle? = null
        var isPrivateLocked = true

        val lApps = launcherApps
        if (lApps != null) {
            for (profile in profiles) {
                val isPrivate = isPrivateProfile(profile, myHandle)
                if (isPrivate) {
                    detectedPrivateHandle = profile
                    isPrivateLocked = runCatching {
                        userManager?.isQuietModeEnabled(profile) ?: true
                    }.getOrDefault(true)

                    // Android 15 Private Space rule: NEVER expose apps while profile is locked!
                    if (isPrivateLocked) continue

                    val activities = runCatching {
                        lApps.getActivityList(null, profile)
                    }.getOrDefault(emptyList())

                    for (info in activities) {
                        val component = info.componentName
                        if (component.packageName == myPkg) continue
                        val key = buildComponentKey(
                            packageName = component.packageName,
                            className = component.className,
                            isWorkProfile = false,
                            isPrivateSpace = true
                        )
                        val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: component.packageName
                        privateResults[key] = RawDiscoveredApp(
                            componentKey = key,
                            packageName = component.packageName,
                            className = component.className,
                            originalLabel = label,
                            userHandle = profile,
                            isWorkProfile = false,
                            isPrivateSpace = true,
                            installedAt = info.firstInstallTime
                        )
                    }
                    continue
                }

                val isWork = profile != myHandle
                val activities = runCatching {
                    lApps.getActivityList(null, profile)
                }.getOrDefault(emptyList())

                for (info in activities) {
                    val component = info.componentName
                    if (component.packageName == myPkg) continue
                    val key = buildComponentKey(
                        packageName = component.packageName,
                        className = component.className,
                        isWorkProfile = isWork,
                        isPrivateSpace = false
                    )
                    val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: component.packageName
                    standardResults[key] = RawDiscoveredApp(
                        componentKey = key,
                        packageName = component.packageName,
                        className = component.className,
                        originalLabel = label,
                        userHandle = profile,
                        isWorkProfile = isWork,
                        isPrivateSpace = false,
                        installedAt = info.firstInstallTime
                    )
                }
            }
        }

        // Fallback to PackageManager if LauncherApps returned empty (e.g., Robolectric or restricted profile)
        if (standardResults.isEmpty()) {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    mainIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(mainIntent, 0)
            }
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                val cls = ri.activityInfo?.name ?: continue
                if (pkg == myPkg) continue
                val key = buildComponentKey(pkg, cls, isWorkProfile = false, isPrivateSpace = false)
                val label = ri.loadLabel(packageManager).toString().takeIf { it.isNotBlank() } ?: pkg
                val installedAt = runCatching {
                    packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                standardResults[key] = RawDiscoveredApp(
                    componentKey = key,
                    packageName = pkg,
                    className = cls,
                    originalLabel = label,
                    userHandle = myHandle,
                    isWorkProfile = false,
                    isPrivateSpace = false,
                    installedAt = installedAt
                )
            }
        }

        val status = PrivateSpaceStatus(
            isSupportedByOs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM,
            hasSystemPrivateProfile = detectedPrivateHandle != null,
            isSystemPrivateLocked = isPrivateLocked,
            privateUserHandle = detectedPrivateHandle
        )

        return DiscoverySnapshot(
            standardApps = standardResults.values.sortedBy { it.originalLabel.lowercase() },
            privateApps = privateResults.values.sortedBy { it.originalLabel.lowercase() },
            privateStatus = status
        )
    }

    private fun discoverIconPacksSync(): List<IconPackInfo> {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val seen = LinkedHashMap<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!seen.containsKey(pkg)) {
                    val label = ri.loadLabel(packageManager).toString().takeIf { it.isNotBlank() } ?: pkg
                    seen[pkg] = IconPackInfo(pkg, label)
                }
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    suspend fun setActiveIconPack(packPackage: String?) = withContext(Dispatchers.IO) {
        if (activeIconPackPackage == packPackage) return@withContext
        activeIconPackPackage = packPackage
        iconCache.evictAll()
        iconPackMap = if (packPackage.isNullOrBlank()) {
            emptyMap()
        } else {
            parseIconPackAppFilter(packPackage)
        }
    }

    private fun parseIconPackAppFilter(packPackage: String): Map<String, String> {
        val mapping = HashMap<String, String>()
        runCatching {
            val res = packageManager.getResourcesForApplication(packPackage)
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                val parser = res.getXml(xmlId)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val comp = parser.getAttributeValue(null, "component")
                        val drawableName = parser.getAttributeValue(null, "drawable")
                        if (!comp.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                            mapping[comp] = drawableName
                        }
                    }
                    event = parser.next()
                }
            }
        }
        return mapping
    }

    suspend fun loadAppIcon(app: InstalledApp): ImageBitmap? {
        val cacheKey = "${activeIconPackPackage ?: "sys"}|${app.componentKey}"
        iconCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            val drawable: Drawable? = loadIconPackDrawable(app) ?: loadSystemIconDrawable(app)
            val bmp = drawable?.let { drawableToImageBitmap(it, 96) }
            if (bmp != null) {
                iconCache.put(cacheKey, bmp)
            }
            bmp
        }
    }

    private fun loadIconPackDrawable(app: InstalledApp): Drawable? {
        val packPkg = activeIconPackPackage ?: return null
        val componentTag = "ComponentInfo{${app.packageName}/${app.className}}"
        val drawableName = iconPackMap[componentTag] ?: return null
        return runCatching {
            val res = packageManager.getResourcesForApplication(packPkg)
            val id = res.getIdentifier(drawableName, "drawable", packPkg)
            if (id != 0) res.getDrawable(id, null) else null
        }.getOrNull()
    }

    private fun loadSystemIconDrawable(app: InstalledApp): Drawable? {
        return runCatching {
            val lApps = launcherApps
            val handle = app.userHandle
            if (lApps != null && handle != null) {
                val info = lApps.resolveActivity(Intent().setComponent(app.componentName), handle)
                info?.getBadgedIcon(0)
            } else {
                null
            }
        }.getOrNull() ?: runCatching {
            packageManager.getActivityIcon(app.componentName)
        }.getOrNull() ?: runCatching {
            packageManager.getApplicationIcon(app.packageName)
        }.getOrNull()
    }

    fun launchApp(app: InstalledApp): LaunchResult {
        val lApps = launcherApps
        val handle = app.userHandle

        // For Android 15 Private Space or Work Profile apps, launch directly via LauncherApps + UserHandle
        if (lApps != null && handle != null && (app.isPrivateSpace || app.isWorkProfile || handle != Process.myUserHandle())) {
            val enabled = runCatching { lApps.isPackageEnabled(app.packageName, handle) }.getOrDefault(true)
            if (!enabled) {
                return LaunchResult.Failure("${app.displayLabel} is locked or unavailable.")
            }
            return runCatching {
                lApps.startMainActivity(app.componentName, handle, null, null)
                LaunchResult.Success
            }.getOrElse { err ->
                LaunchResult.Failure(err.message ?: "Unable to launch ${app.displayLabel}")
            }
        }

        val pkgAvailable = runCatching {
            val appInfo = packageManager.getApplicationInfo(app.packageName, 0)
            appInfo.enabled
        }.getOrDefault(false)

        if (!pkgAvailable) {
            return LaunchResult.Failure("${app.displayLabel} is disabled or no longer installed.")
        }

        if (lApps != null && handle != null) {
            val launchedViaLauncherApps = runCatching {
                lApps.startMainActivity(app.componentName, handle, null, null)
                true
            }.getOrDefault(false)
            if (launchedViaLauncherApps) return LaunchResult.Success
        }

        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = app.componentName
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        return runCatching {
            context.startActivity(launchIntent)
            LaunchResult.Success
        }.recoverCatching {
            val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
                ?: throw IllegalStateException("No launchable activity found.")
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
            LaunchResult.Success
        }.getOrElse { err ->
            LaunchResult.Failure(err.message ?: "Unable to launch ${app.displayLabel}")
        }
    }

    fun getAppShortcuts(app: InstalledApp): List<AppShortcutItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        val lApps = launcherApps ?: return emptyList()
        val handle = app.userHandle ?: Process.myUserHandle()
        if (!lApps.hasShortcutHostPermission()) return emptyList()

        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            lApps.getShortcuts(query, handle).orEmpty().take(5).map { shortcut ->
                AppShortcutItem(
                    id = shortcut.id,
                    packageName = shortcut.`package`,
                    shortLabel = shortcut.shortLabel?.toString() ?: shortcut.id,
                    longLabel = shortcut.longLabel?.toString() ?: shortcut.shortLabel?.toString() ?: shortcut.id,
                    userHandle = shortcut.userHandle
                )
            }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem): LaunchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            return LaunchResult.Failure("App shortcuts require Android 7.1+.")
        }
        val lApps = launcherApps ?: return LaunchResult.Failure("LauncherApps unavailable.")
        return runCatching {
            lApps.startShortcut(shortcut.packageName, shortcut.id, null, null, shortcut.userHandle)
            LaunchResult.Success
        }.getOrElse { LaunchResult.Failure("Could not open shortcut.") }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun getCacheStats(): IconCacheStats = IconCacheStats(
        cachedCount = iconCache.size(),
        maxCapacity = iconCache.maxSize(),
        hitCount = iconCache.hitCount(),
        missCount = iconCache.missCount()
    )

    fun clearIconCache() {
        iconCache.evictAll()
    }

    private fun evictPackageFromCache(packageName: String) {
        val snapshot = iconCache.snapshot()
        snapshot.keys.filter { it.contains("|$packageName/") }.forEach { iconCache.remove(it) }
    }

    companion object {
        fun buildComponentKey(
            packageName: String,
            className: String,
            isWorkProfile: Boolean,
            isPrivateSpace: Boolean = false
        ): String {
            return when {
                isPrivateSpace -> "$packageName/$className#private"
                isWorkProfile -> "$packageName/$className#work"
                else -> "$packageName/$className"
            }
        }

        private fun drawableToImageBitmap(drawable: Drawable, targetSizePx: Int): ImageBitmap {
            if (drawable is BitmapDrawable && drawable.bitmap != null &&
                drawable.bitmap.width <= targetSizePx * 2 && drawable.bitmap.height <= targetSizePx * 2
            ) {
                return drawable.bitmap.asImageBitmap()
            }
            val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            return bitmap.asImageBitmap()
        }
    }
}
