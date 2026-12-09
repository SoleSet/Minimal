package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetadataDao {
    @Query("SELECT * FROM app_metadata")
    fun observeAll(): Flow<List<AppMetadataEntity>>

    @Query("SELECT * FROM app_metadata WHERE componentKey = :key LIMIT 1")
    suspend fun getByKey(key: String): AppMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppMetadataEntity)

    @Query("DELETE FROM app_metadata WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM app_metadata")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface PlacedWidgetDao {
    @Query("SELECT * FROM placed_widgets ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<PlacedWidgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(widget: PlacedWidgetEntity)

    @Query("UPDATE placed_widgets SET heightDp = :heightDp WHERE appWidgetId = :widgetId")
    suspend fun updateHeight(widgetId: Int, heightDp: Int)

    @Query("UPDATE placed_widgets SET sortOrder = :order WHERE appWidgetId = :widgetId")
    suspend fun updateOrder(widgetId: Int, order: Int)

    @Query("DELETE FROM placed_widgets WHERE appWidgetId = :widgetId")
    suspend fun deleteById(widgetId: Int)

    @Query("DELETE FROM placed_widgets")
    suspend fun clearAll()
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_log ORDER BY postedAt DESC LIMIT 60")
    fun observeRecent(): Flow<List<NotificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: NotificationLogEntity)

    @Query("DELETE FROM notification_log WHERE id NOT IN (SELECT id FROM notification_log ORDER BY postedAt DESC LIMIT 100)")
    suspend fun pruneOld()

    @Query("DELETE FROM notification_log")
    suspend fun clearAll()
}
