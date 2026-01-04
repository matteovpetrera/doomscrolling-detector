package com.example.doomscrollingdetector.ui.components

data class AppNotificationUi(
  val id: Long,
  val title: String,
  val message: String,
  val createdAtMillis: Long,
  val isRead: Boolean,
  val type: String
)
