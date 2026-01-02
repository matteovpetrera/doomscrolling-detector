package com.example.doomscrollingdetector.data.repository

import android.content.Context
import androidx.core.content.edit

class DailyLimitRepository(context: Context) {

  private val prefs = context.getSharedPreferences("doom_settings", Context.MODE_PRIVATE)

  fun loadDailyLimitMinutes(): Int {
    return prefs.getInt("daily_limit_minutes", 150) // default 2h30m
  }

  fun saveDailyLimitMinutes(minutes: Int) {
    prefs.edit { putInt("daily_limit_minutes", minutes) }
  }

  fun clearDailyLimit() {
    prefs.edit { remove("daily_limit_minutes") }
  }
}
