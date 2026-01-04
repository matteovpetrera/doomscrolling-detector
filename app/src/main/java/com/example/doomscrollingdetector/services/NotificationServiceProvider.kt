package com.example.doomscrollingdetector.services

import android.content.Context
import com.example.doomscrollingdetector.data.db.NotificationDatabase
import com.example.doomscrollingdetector.data.repository.NotificationsRepository
import com.example.doomscrollingdetector.utils.NotificationSender

object NotificationsServiceProvider {
  @Volatile private var INSTANCE: NotificationsService? = null

  fun get(ctx: Context): NotificationsService {
    return INSTANCE ?: synchronized(this) {
      INSTANCE ?: run {
        val db = NotificationDatabase.get(ctx)
        val repo = NotificationsRepository(db.notificationsDao())
        val sender = NotificationSender(ctx.applicationContext)
        NotificationsService(repo, sender)
      }.also { INSTANCE = it }
    }
  }
}
