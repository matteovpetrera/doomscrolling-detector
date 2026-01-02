package com.example.doomscrollingdetector.data.viewmodel

import SettingsViewModel
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.doomscrollingdetector.data.repository.DailyLimitRepository

class SettingsViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
      return SettingsViewModel(DailyLimitRepository(context)) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class")
  }
}
