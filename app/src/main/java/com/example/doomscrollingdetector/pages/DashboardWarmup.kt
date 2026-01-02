package com.example.doomscrollingdetector.pages


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.doomscrollingdetector.domain.AppPhaseManager

@Composable
fun DashboardWarmup(
  phaseManager: AppPhaseManager,
  modifier: Modifier = Modifier
) {
  val daysLeft = phaseManager.daysLeft()

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Text(
      text = "Dashboard",
      style = MaterialTheme.typography.headlineMedium
    )

    Card(
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant
      )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null
        )

        Text(
          text = "Fase di Warm-Up",
          style = MaterialTheme.typography.titleLarge
        )

        Text(
          text = "Stiamo raccogliendo dati per personalizzare le soglie di detection. " +
                  "Durante questa fase non riceverai avvisi di doomscrolling: solo raccolta sessioni e (ogni tanto) labeling.",
          style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.padding(top = 2.dp))

        Text(
          text = "Giorni rimanenti: $daysLeft",
          style = MaterialTheme.typography.titleMedium
        )

        Text(
          text = "Insights: disabilitata durante il warm-up.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline
        )
      }
    }

    Spacer(Modifier.weight(1f))

    Text(
      modifier = Modifier.align(Alignment.CenterHorizontally),
      text = "Doomscrolling Detector è attivo in background.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.outline
    )
  }
}
