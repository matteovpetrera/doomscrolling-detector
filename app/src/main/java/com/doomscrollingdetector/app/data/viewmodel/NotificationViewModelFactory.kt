package com.doomscrollingdetector.app.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.doomscrollingdetector.app.data.db.NotificationDatabase
import com.doomscrollingdetector.app.data.repository.NotificationsRepository
import com.doomscrollingdetector.app.data.viewmodel.NotificationsViewModel

class NotificationsVmFactory(
  private val ctx: Context
) : ViewModelProvider.Factory {

  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(NotificationsViewModel::class.java)) {
      val db = NotificationDatabase.get(ctx)
      val repo = NotificationsRepository(db.notificationsDao())
      return NotificationsViewModel(repo) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
