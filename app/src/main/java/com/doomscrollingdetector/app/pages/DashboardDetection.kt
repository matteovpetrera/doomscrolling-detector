package com.doomscrollingdetector.app.pages

import com.doomscrollingdetector.app.data.viewmodel.SettingsViewModel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.doomscrollingdetector.app.utils.DashboardUiState
import kotlin.math.max
import kotlin.math.round

@Composable
fun DashboardDetection(
  state: DashboardUiState,
  modifier: Modifier = Modifier,
  settingsViewModel: SettingsViewModel
) {

  val dailyLimit by settingsViewModel.dailyLimitMinutes.collectAsState()

  Scaffold(
    bottomBar = { DashboardBottomBar() }
  ) { padding ->
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .padding(padding)
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      Text(
        text = "Dashboard",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp)
      )

      Spacer(Modifier.height(8.dp))

      UsageCard(
        avgMinutes = state.avgDailyUsageMinutes,
        weeklyMinutes = state.weeklyUsageMinutes
      )

      Spacer(Modifier.height(16.dp))

      DoomCard(
        doomPercent = state.doomPercent,
        avgDoomMinutes = state.avgDailyDoomMinutes,
        doomThresholdMinutes = state.doomThresholdMinutes,
        dailyLimitMinutes = dailyLimit
      )
    }
  }
}

@Composable
private fun UsageCard(
  avgMinutes: Int,
  weeklyMinutes: List<Int>
) {
  ElevatedCard(
    shape = RoundedCornerShape(18.dp),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(16.dp)) {
      Text(
        "Average daily usage",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
      )
      Spacer(Modifier.height(6.dp))
      Text(
        formatMinutesHhMm(avgMinutes),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold
      )

      Spacer(Modifier.height(14.dp))

      MiniBarChart(
        values = weeklyMinutes.take(7).ifEmpty { listOf(0,0,0,0,0,0,0) }
      )
    }
  }
}

@Composable
private fun DoomCard(
  doomPercent: Int,
  avgDoomMinutes: Int,
  doomThresholdMinutes: Number,
  dailyLimitMinutes: Int?
) {
  ElevatedCard(
    shape = RoundedCornerShape(18.dp),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(16.dp)) {
      Text(
        "Average daily doomscrolling",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
      )

      Spacer(Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically
      ) {
        Donut(
          percent = doomPercent.coerceIn(0, 100),
          modifier = Modifier.size(92.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column {
          Text(
            "${doomPercent.coerceIn(0,100)}%",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Spacer(Modifier.height(4.dp))
          Text(
            formatMinutesHhMm(avgDoomMinutes),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(Modifier.height(16.dp))
      Divider()
      Spacer(Modifier.height(12.dp))

      InfoRow(
        label = "Doomscrolling threshold",
        value = "${round(doomThresholdMinutes.toDouble())}m"
      )

      Spacer(Modifier.height(10.dp))

      InfoRow(
        label = "Daily limit",
        value = dailyLimitMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "—"
      )
    }
  }
}

@Composable
private fun InfoRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun MiniBarChart(values: List<Int>) {
  val maxVal = max(1, values.maxOrNull() ?: 1)
  val labels = listOf("M", "T", "W", "T", "F", "S", "S")

  // 🎨 colori letti in composable scope
  val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
  val baselineColor = MaterialTheme.colorScheme.outlineVariant
  val labelColor = MaterialTheme.colorScheme.outline
  val labelStyle = MaterialTheme.typography.labelMedium

  Column {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(120.dp)
    ) {
      val w = size.width
      val h = size.height

      val barCount = 7
      val spacing = w * 0.04f
      val barW = (w - spacing * (barCount + 1)) / barCount

      // baseline
      drawLine(
        color = baselineColor,
        start = Offset(0f, h),
        end = Offset(w, h),
        strokeWidth = 2f
      )

      for (i in 0 until barCount) {
        val v = values.getOrNull(i) ?: 0
        val ratio = v.toFloat() / maxVal.toFloat()
        val barH = (h * 0.85f) * ratio

        val left = spacing + i * (barW + spacing)
        val top = h - barH

        drawRoundRect(
          color = barColor,
          topLeft = Offset(left, top),
          size = Size(barW, barH),
          cornerRadius = CornerRadius(12f, 12f)
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      labels.forEach { day ->
        Text(
          text = day,
          style = labelStyle,
          color = labelColor
        )
      }
    }
  }
}


@Composable
private fun Donut(
  percent: Int,
  modifier: Modifier = Modifier
) {
  val primary = MaterialTheme.colorScheme.primary
  val background = primary.copy(alpha = 0.18f)
  val foreground = primary.copy(alpha = 0.85f)

  Canvas(modifier = modifier) {
    val stroke = Stroke(width = 14f, cap = StrokeCap.Round)

    // background ring
    drawArc(
      color = background,
      startAngle = 0f,
      sweepAngle = 360f,
      useCenter = false,
      style = stroke
    )

    // foreground arc
    val sweep = 360f * (percent.coerceIn(0, 100) / 100f)
    drawArc(
      color = foreground,
      startAngle = -90f,
      sweepAngle = sweep,
      useCenter = false,
      style = stroke
    )
  }
}


@Composable
private fun DashboardBottomBar() {
  NavigationBar {
    NavigationBarItem(
      selected = true,
      onClick = { },
      icon = { Icon(Icons.Outlined.Home, contentDescription = "Dashboard") },
      label = { Text("Dashboard") }
    )
    NavigationBarItem(
      selected = false,
      onClick = { },
      icon = { Icon(Icons.Outlined.BarChart, contentDescription = "Insights") },
      label = { Text("Insights") }
    )
    NavigationBarItem(
      selected = false,
      onClick = { },
      icon = { Icon(Icons.Outlined.Notifications, contentDescription = "Notifications") },
      label = { Text("Notifications") }
    )
    NavigationBarItem(
      selected = false,
      onClick = { },
      icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
      label = { Text("Settings") }
    )
  }
}

private fun formatMinutesHhMm(minutes: Int): String {
  val m = minutes.coerceAtLeast(0)
  val h = m / 60
  val rem = m % 60
  return if (h > 0) "${h}h ${rem}m" else "${rem}m"
}
