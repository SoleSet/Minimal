package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val customLabel: String? = null,
    val customIconKey: String? = null,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = 0,
    val isHidden: Boolean = false,
    val isInPrivateVault: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val lastMatchedComponent: String? = null,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "placed_widgets")
data class PlacedWidgetEntity(
    @PrimaryKey val appWidgetId: Int,
    val providerComponent: String,
    val label: String,
    val heightDp: Int = 140,
    val sortOrder: Int = 0
)

@Entity(tableName = "notification_log")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val title: String,
    val category: String,
    val postedAt: Long = System.currentTimeMillis(),
    val isOngoing: Boolean = false
)
