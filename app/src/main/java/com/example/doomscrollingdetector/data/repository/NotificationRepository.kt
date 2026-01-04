package com.example.doomscrollingdetector.data.repository

import com.example.doomscrollingdetector.data.dao.AppNotificationDao
import com.example.doomscrollingdetector.data.entity.AppNotificationEntity

class NotificationsRepository(private val dao: AppNotificationDao) {
  fun observeAll() = dao.observeAll()
  fun observeUnread() = dao.observeUnread()

  suspend fun add(type: String, title: String, message: String): Long {
    return dao.insert(
      AppNotificationEntity(
        type = type,
        title = title,
        message = message,
        createdAtMillis = System.currentTimeMillis()
      )
    )
  }

  suspend fun markRead(id: Long) = dao.markRead(id)
  suspend fun markAllRead() = dao.markAllRead()
  suspend fun clearAll() = dao.clearAll()
}
