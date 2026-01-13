import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.dp
import com.example.doomscrollingdetector.data.viewmodel.ThresholdsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  thresholdViewModel: ThresholdsViewModel,
  settingsViewModel: SettingsViewModel
) {
  val thresholds by thresholdViewModel.thresholds.collectAsState()
  val dailyLimit by settingsViewModel.dailyLimitMinutes.collectAsState()

//  if (thresholds == null) {
//    CircularProgressIndicator()
//    return
//  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(20.dp),
  ) {

    Text(
      text = "Settings",
      style = MaterialTheme.typography.headlineMedium,
      modifier = Modifier.padding(bottom = 20.dp)
    )


    DailyLimitCard(
      minutes = dailyLimit,
      onUpdate = settingsViewModel::updateDailyLimit
    )

    Spacer(Modifier.height(16.dp))

    thresholds?.minSessionDuration?.let {
      SessionLimitCard(
        sessionLimit = it.toInt(),
        onValueChange = thresholdViewModel::updateSessionLimit
      )
    }

    Spacer(Modifier.height(24.dp))

    SettingsSection("Notifications")
    SettingsSection("Privacy")
  }
}


@Composable
fun DailyLimitCard(
  minutes: Int,
  onUpdate: (Int) -> Unit
) {
  var showDialog by remember { mutableStateOf(false) }

  Card {
    Column(Modifier.padding(16.dp)) {
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Daily limit", style = MaterialTheme.typography.titleMedium)

        Text(
          "${minutes / 60}h ${minutes % 60}m",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.clickable { showDialog = true }
        )
      }

      Spacer(Modifier.height(8.dp))

      Text(
        "Set your max usage time per day",
        style = MaterialTheme.typography.bodySmall
      )
    }
  }

  if (showDialog) {
    DailyLimitDialog(
      initialMinutes = minutes,
      onDismiss = { showDialog = false },
      onConfirm = { newMinutes ->
        onUpdate(newMinutes)
        showDialog = false
      }
    )
  }
}

@Composable
private fun DailyLimitDialog(
  initialMinutes: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit
) {
  var hoursText by remember { mutableStateOf((initialMinutes / 60).toString()) }
  var minutesText by remember { mutableStateOf((initialMinutes % 60).toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Daily limit") },
    text = {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = hoursText,
          onValueChange = { hoursText = it.filter { ch -> ch.isDigit() } },
          label = { Text("Hours") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = minutesText,
          onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
          label = { Text("Minutes") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
      }
    },
    confirmButton = {
      TextButton(onClick = {
        val h = hoursText.toIntOrNull() ?: 0
        val m = (minutesText.toIntOrNull() ?: 0).coerceIn(0, 59)
        onConfirm(h * 60 + m)
      }) { Text("Save") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}


@Composable
fun SessionLimitCard(
  sessionLimit: Int,
  onValueChange: (Int) -> Unit
) {
  Card {
    Column(Modifier.padding(16.dp)) {
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Doomscrolling time threshold", style = MaterialTheme.typography.titleMedium)
        Text("$sessionLimit m")
      }

      Spacer(Modifier.height(12.dp))

      Slider(
        value = sessionLimit.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        valueRange = 1f..30f,
        steps = 28
      )
    }
  }
}

@Composable
fun SettingsSection(title: String) {
  Column(
    Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp)
  ) {
    Text(
      title,
      style = MaterialTheme.typography.titleMedium
    )
    Divider(Modifier.padding(top = 8.dp))
  }
}



