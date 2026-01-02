package com.example.doomscrollingdetector.utils

data class DashboardUiState(
  val avgDailyUsageMinutes: Int,
  val weeklyUsageMinutes: List<Int>,   // 7 valori (Mon..Sun)
  val doomPercent: Int,                // es 41
  val avgDailyDoomMinutes: Int,        // es 64
  val doomThresholdMinutes: Number,       // es 6
  val sessionLimitMinutes: Int? = null // se non lo usi ancora
)
