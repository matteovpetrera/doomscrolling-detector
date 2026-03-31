package com.doomscrollingdetector.app.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.doomscrollingdetector.app.components.AppNotificationUi
import com.doomscrollingdetector.app.data.viewmodel.NotificationsViewModel

@Composable
fun NotificationsScreen(
  vm: NotificationsViewModel
) {
  val items by vm.uiState.collectAsState()

  var filter by remember { mutableStateOf(NotificationsViewModel.Filter.ALL) }

  Column(Modifier.fillMaxSize()) {

    // Top actions
    Row(
      Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Notifications", style = MaterialTheme.typography.titleLarge)

      Row {
        TextButton(onClick = { vm.markAllRead() }) { Text("Mark all read") }
        TextButton(onClick = { vm.clearAll() }) { Text("Clear") }
      }
    }

    // Filter chips
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = filter == NotificationsViewModel.Filter.ALL,
        onClick = {
          filter = NotificationsViewModel.Filter.ALL
          vm.setFilter(filter)
        },
        label = { Text("All") }
      )
      FilterChip(
        selected = filter == NotificationsViewModel.Filter.UNREAD,
        onClick = {
          filter = NotificationsViewModel.Filter.UNREAD
          vm.setFilter(filter)
        },
        label = { Text("Unread") }
      )
    }

    Spacer(Modifier.height(12.dp))

    if (items.isEmpty()) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No notifications yet", style = MaterialTheme.typography.bodyMedium)
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(items, key = { it.id }) { n ->
          NotificationCard(
            n = n,
            onClick = { vm.markRead(n.id) }
          )
        }
      }
    }
  }
}

@Composable
private fun NotificationCard(
  n: AppNotificationUi,
  onClick: () -> Unit
) {
  Card(
    onClick = onClick
  ) {
    Column(Modifier.padding(16.dp)) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          n.title,
          style = MaterialTheme.typography.titleMedium
        )
        if (!n.isRead) {
          Text("•", style = MaterialTheme.typography.titleMedium)
        }
      }

      Spacer(Modifier.height(6.dp))

      Text(n.message, style = MaterialTheme.typography.bodyMedium)

      Spacer(Modifier.height(8.dp))

      Text(
        text = java.text.DateFormat.getDateTimeInstance().format(java.util.Date(n.createdAtMillis)),
        style = MaterialTheme.typography.bodySmall
      )
    }
  }
}
