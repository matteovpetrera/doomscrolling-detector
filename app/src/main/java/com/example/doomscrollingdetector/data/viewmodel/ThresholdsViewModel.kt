package com.example.doomscrollingdetector.data.viewmodel

import androidx.lifecycle.ViewModel
import com.example.doomscrollingdetector.data.model.Thresholds
import com.example.doomscrollingdetector.data.repository.ThresholdRepository
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ThresholdsViewModel(
  private val repository: ThresholdRepository
) : ViewModel() {

  private val _thresholds = MutableStateFlow<Thresholds?>(null)
  val thresholds: StateFlow<Thresholds?> = _thresholds

  init {
    load()
  }

  private fun load() {
    _thresholds.value = repository.loadThresholdsObj()
  }

  fun updateSessionLimit(minutes: Int) {
    val current = _thresholds.value ?: return
    val updated = current.copy(minSessionDuration = minutes.toDouble())

    repository.saveThresholds(Gson().toJson(updated))
    _thresholds.value = updated
  }
}
