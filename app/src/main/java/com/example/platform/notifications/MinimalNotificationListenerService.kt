package com.example.platform.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.core.database.MinimalDatabase
import com.example.core.database.NotificationLogEntity
import com.example.core.preferences.MinimalPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MinimalNotificationCategory(val displayName: String) {
    MESSAGES("Messages"),
    CALLS("Calls"),
    SOCIAL("Social"),
    ALERTS("Alerts"),
    SYSTEM("System & Other")
}

data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val previewText: String,
    val category: MinimalNotificationCategory,
    val postedAt: Long,
    val isOngoing: Boolean
)

object NotificationStateStore {
    private val _activeNotifications = MutableStateFlow<List<ActiveNotificationItem>>(emptyList())
    val activeNotifications: StateFlow<List<ActiveNotificationItem>> = _activeNotifications.asStateFlow()

    private val _badgeCountsByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badgeCountsByPackage: StateFlow<Map<String, Int>> = _badgeCountsByPackage.asStateFlow()

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    fun updateActive(items: List<ActiveNotificationItem>) {
        _activeNotifications.value = items
        _badgeCountsByPackage.value = items
            .filterNot { it.isOngoing }
            .groupingBy { it.packageName }
            .eachCount()
    }

    fun setConnected(connected: Boolean) {
        _isServiceConnected.value = connected
        if (!connected) {
            _activeNotifications.value = emptyList()
            _badgeCountsByPackage.value = emptyMap()
        }
    }

    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val flatComponent = ComponentName(context, MinimalNotificationListenerService::class.java)
            .flattenToString()
        return enabledListeners.contains(flatComponent) ||
            enabledListeners.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

class MinimalNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationStateStore.setConnected(true)
        syncAllActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationStateStore.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        syncAllActive()
        if (sbn != null && sbn.packageName != packageName) {
            recordIfHistoryEnabled(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        syncAllActive()
    }

    private fun syncAllActive() {
        val list = runCatching { activeNotifications.orEmpty() }.getOrDefault(emptyArray())
        val mapped = list
            .filter { it.packageName != packageName }
            .map { mapSbn(it) }
            .sortedByDescending { it.postedAt }
        NotificationStateStore.updateActive(mapped)
    }

    private fun mapSbn(sbn: StatusBarNotification): ActiveNotificationItem {
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val appName = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)

        val category = when (sbn.notification.category) {
            Notification.CATEGORY_MESSAGE, Notification.CATEGORY_EMAIL -> MinimalNotificationCategory.MESSAGES
            Notification.CATEGORY_CALL, Notification.CATEGORY_MISSED_CALL -> MinimalNotificationCategory.CALLS
            Notification.CATEGORY_SOCIAL -> MinimalNotificationCategory.SOCIAL
            Notification.CATEGORY_ALARM, Notification.CATEGORY_REMINDER, Notification.CATEGORY_EVENT ->
                MinimalNotificationCategory.ALERTS
            else -> MinimalNotificationCategory.SYSTEM
        }

        return ActiveNotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title.ifEmpty { appName },
            previewText = text,
            category = category,
            postedAt = sbn.postTime,
            isOngoing = sbn.isOngoing
        )
    }

    private fun recordIfHistoryEnabled(sbn: StatusBarNotification) {
        if (sbn.isOngoing) return
        serviceScope.launch {
            val prefs = MinimalPreferencesRepository(applicationContext).currentPreferences()
            if (!prefs.enableLocalNotificationHistory) return@launch
            val mapped = mapSbn(sbn)
            val dao = MinimalDatabase.getInstance(applicationContext).notificationLogDao()
            dao.insert(
                NotificationLogEntity(
                    packageName = mapped.packageName,
                    appName = mapped.appName,
                    title = if (prefs.hideNotificationContent) "Notification received" else mapped.title,
                    category = mapped.category.displayName,
                    postedAt = mapped.postedAt,
                    isOngoing = false
                )
            )
            dao.pruneOld()
        }
    }
}
