package com.example.doomscrollingdetector.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.doomscrollingdetector.data.entity.AppNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppNotificationDao {
  @Query("SELECT * FROM app_notifications ORDER BY createdAtMillis DESC")
  fun observeAll(): Flow<List<AppNotificationEntity>>

  @Query("SELECT * FROM app_notifications WHERE isRead = 0 ORDER BY createdAtMillis DESC")
  fun observeUnread(): Flow<List<AppNotificationEntity>>

  @Insert
  suspend fun insert(n: AppNotificationEntity): Long

  @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :id")
  suspend fun markRead(id: Long)

  @Query("UPDATE app_notifications SET isRead = 1")
  suspend fun markAllRead()

  @Query("DELETE FROM app_notifications")
  suspend fun clearAll()
}
