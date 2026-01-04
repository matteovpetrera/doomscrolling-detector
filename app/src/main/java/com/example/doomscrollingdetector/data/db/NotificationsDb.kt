package com.example.doomscrollingdetector.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.doomscrollingdetector.data.dao.AppNotificationDao
import com.example.doomscrollingdetector.data.entity.AppNotificationEntity

@Database(
  entities = [AppNotificationEntity::class],
  version = 1,
  exportSchema = false
)
abstract class NotificationDatabase : RoomDatabase() {
  abstract fun notificationsDao(): AppNotificationDao

  companion object {
    @Volatile private var INSTANCE: NotificationDatabase? = null

    fun get(ctx: Context): NotificationDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          ctx.applicationContext,
          NotificationDatabase::class.java,
          "notifications.db"
        ).build().also { INSTANCE = it }
      }
  }
}
