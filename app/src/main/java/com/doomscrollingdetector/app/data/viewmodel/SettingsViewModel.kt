package com.doomscrollingdetector.app.data.viewmodel

import androidx.lifecycle.ViewModel
import com.doomscrollingdetector.app.data.repository.DailyLimitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
  private val repo: DailyLimitRepository
) : ViewModel() {

  private val _dailyLimitMinutes = MutableStateFlow(repo.loadDailyLimitMinutes())
  val dailyLimitMinutes: StateFlow<Int> = _dailyLimitMinutes

  fun updateDailyLimit(minutes: Int) {
    val safe = minutes.coerceIn(0, 24 * 60)
    repo.saveDailyLimitMinutes(safe)
    _dailyLimitMinutes.value = safe
  }
}
