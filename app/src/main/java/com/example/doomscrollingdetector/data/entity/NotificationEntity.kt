package com.example.doomscrollingdetector.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val type: String,
  val title: String,
  val message: String,
  val createdAtMillis: Long,
  val isRead: Boolean = false
)
