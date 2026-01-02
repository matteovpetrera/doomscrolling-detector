package com.example.doomscrollingdetector.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.doomscrollingdetector.data.repository.ThresholdRepository

class ThresholdsViewModelFactory(
  private val context: Context
) : ViewModelProvider.Factory {

  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(ThresholdsViewModel::class.java)) {
      return ThresholdsViewModel(
        repository = ThresholdRepository(context)
      ) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class")
  }
}
