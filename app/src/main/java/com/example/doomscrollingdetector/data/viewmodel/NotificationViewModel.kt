package com.example.doomscrollingdetector.data.viewmodel

import com.example.doomscrollingdetector.data.repository.NotificationsRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doomscrollingdetector.ui.components.AppNotificationUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationsViewModel(
  private val repo: NotificationsRepository
) : ViewModel() {

  enum class Filter { ALL, UNREAD }

  private val filter = MutableStateFlow(Filter.ALL)

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<List<AppNotificationUi>> =
    filter.flatMapLatest { f ->
      when (f) {
        Filter.ALL -> repo.observeAll()
        Filter.UNREAD -> repo.observeUnread()
      }
    }.map { list ->
      list.map {
        AppNotificationUi(
          id = it.id,
          title = it.title,
          message = it.message,
          createdAtMillis = it.createdAtMillis,
          isRead = it.isRead,
          type = it.type
        )
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun setFilter(f: Filter) { filter.value = f }

  fun markRead(id: Long) {
    viewModelScope.launch { repo.markRead(id) }
  }

  fun markAllRead() {
    viewModelScope.launch { repo.markAllRead() }
  }

  fun clearAll() {
    viewModelScope.launch { repo.clearAll() }
  }
}
