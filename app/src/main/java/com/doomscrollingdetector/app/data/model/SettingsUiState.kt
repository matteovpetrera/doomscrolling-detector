package com.doomscrollingdetector.app.data.model

data class SettingsUiState(
  val dailyLimitMinutes: Int = 150,   // 2h 30m
  val sessionLimitMinutes: Int = 6,
  val notificationsEnabled: Boolean = true
)
