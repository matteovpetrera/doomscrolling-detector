package com.example.doomscrollingdetector.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.doomscrollingdetector.data.model.DoomSessionSummary
import com.example.doomscrollingdetector.data.repository.InsightsRepository
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
  repo: InsightsRepository,
  onBack: () -> Unit
) {
  val last = remember { mutableStateOf<DoomSessionSummary?>(null) }

  LaunchedEffect(Unit) {
    last.value = repo.loadLastDoomSession()
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Insights") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
          }
        }
      )
    }
  ) { padding ->
    val data = last.value

    LazyColumn(
      modifier = Modifier
        .padding(padding)
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp)
        .padding(bottom = 80.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      if (data == null) {
        item{EmptyInsightsCard()}
        return@LazyColumn
      }

      item { ScrollingTimeCard(data) }
      item{ SessionOverviewCard(data) }
      item{ SessionDetailsCard(data) }
      item{ SuggestionsCard(data) }
      item{ DigitalWellbeingCard() }
    }
  }
}

@Composable
private fun EmptyInsightsCard() {
  Card(
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(16.dp)) {
      Text("Nessuna sessione di doomscrolling rilevata", fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(8.dp))
      Text(
        "Quando l’app rileverà una sessione DOOM, qui vedrai il riepilogo e i suggerimenti.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.outline
      )
    }
  }
}

@Composable
private fun ScrollingTimeCard(data: DoomSessionSummary) {
  val totalMin = data.metrics.durationMinutes
  val totalText = formatMinutesSeconds(totalMin)

  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text("Scrolling time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(6.dp))
      Text(totalText, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(12.dp))
      AreaLineChart(
        points = if (data.timeSeriesMinutes.isNotEmpty()) data.timeSeriesMinutes else listOf(0f, totalMin.toFloat()),
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
      )
      Spacer(Modifier.height(6.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("00:00", color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelMedium)
        Text(totalText, color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
private fun SessionOverviewCard(data: DoomSessionSummary) {
  val startedAt = data.metrics.startTime
  val doomMin = estimateDoomMinutes(data) // semplice euristica
  val swipes = data.metrics.totalScrollEvents

  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text("Session overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(10.dp))

      Bullet("Started at ${formatClock(startedAt)}")
      Bullet("Doomscrolled for ${formatMinutesSeconds(doomMin)}")
      Bullet("Swiped past $swipes posts")
    }
  }
}

@Composable
private fun SessionDetailsCard(data: DoomSessionSummary) {
  val m = data.metrics
  val total = formatMinutesSeconds(m.durationMinutes)
  val noInteractionsMin = estimateNoInteractionMinutes(m)
  val speedLabel = speedBucket(m.avgScrollVelocity)

  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text("Session details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(10.dp))

      DetailRow("Total time", total)
      DetailRow("No interactions", formatMinutesSeconds(noInteractionsMin))
      DetailRow("Speed", speedLabel)
    }
  }
}

@Composable
private fun SuggestionsCard(data: DoomSessionSummary) {
  val triggers = data.triggeredSignals

  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text("Personalized suggestions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(12.dp))

      val suggestions = buildSuggestions(triggers)

      suggestions.forEach { s ->
        Text("• $s", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun DigitalWellbeingCard() {
  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text("Digital Wellbeing in TikTok", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(8.dp))
      Text(
        "Puoi usare le funzioni native di TikTok per limitare tempo e notifiche.",
        color = MaterialTheme.colorScheme.outline
      )
      Spacer(Modifier.height(10.dp))
      Text("How to do it?", fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(6.dp))
      Text("Apri TikTok → Settings → Time and wellbeing → Screen time")
    }
  }
}

@Composable
private fun Bullet(text: String) {
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
    Text("• ", style = MaterialTheme.typography.bodyMedium)
    Text(text, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
private fun DetailRow(left: String, right: String) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(left, color = MaterialTheme.colorScheme.outline)
    Text(right, fontWeight = FontWeight.SemiBold)
  }
  Spacer(Modifier.height(10.dp))
}

@Composable
private fun AreaLineChart(points: List<Float>, modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val outlineVariant = MaterialTheme.colorScheme.outlineVariant
  val fillAlpha = 0.12f

  val safePoints = if (points.size >= 2) points else listOf(0f, points.firstOrNull() ?: 0f)
  val maxVal = max(1f, safePoints.maxOrNull() ?: 1f)

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    // baseline
    drawLine(
      color = outlineVariant,
      start = Offset(0f, h),
      end = Offset(w, h),
      strokeWidth = 2f
    )

    val stepX = w / (safePoints.size - 1).toFloat()

    fun mapY(v: Float): Float {
      val ratio = (v / maxVal).coerceIn(0f, 1f)
      return h - (h * 0.85f * ratio) - (h * 0.05f)
    }

    val pathLine = Path()
    safePoints.forEachIndexed { i, v ->
      val x = i * stepX
      val y = mapY(v)
      if (i == 0) pathLine.moveTo(x, y) else pathLine.lineTo(x, y)
    }

    // fill area under curve
    val pathFill = Path().apply {
      addPath(pathLine)
      lineTo(w, h)
      lineTo(0f, h)
      close()
    }

    drawPath(
      path = pathFill,
      color = primary.copy(alpha = fillAlpha)
    )

    // stroke line
    drawPath(
      path = pathLine,
      color = primary.copy(alpha = 0.65f),
      style = Stroke(width = 5f)
    )
  }
}

/* ---------- helpers (semplici/euristiche) ---------- */

private fun formatMinutesSeconds(minutes: Double): String {
  val totalSec = (minutes * 60).toInt().coerceAtLeast(0)
  val m = totalSec / 60
  val s = totalSec % 60
  return if (m > 0) "${m}m ${s}s" else "${s}s"
}

private fun formatMinutesSeconds(minutes: Float): String = formatMinutesSeconds(minutes.toDouble())

private fun formatClock(ts: Long): String {
  val cal = java.util.Calendar.getInstance().apply { timeInMillis = ts }
  val hh = cal.get(java.util.Calendar.HOUR_OF_DAY)
  val mm = cal.get(java.util.Calendar.MINUTE)
  return "%02d:%02d".format(hh, mm)
}

private fun estimateNoInteractionMinutes(m: com.example.doomscrollingdetector.data.model.SessionMetrics): Double {
  // euristica: se interactionRate è basso, una parte della sessione è “senza interazioni”
  val total = m.durationMinutes
  val inv = (1.0 - m.interactionRate).coerceIn(0.0, 1.0)
  return (total * inv).coerceIn(0.0, total)
}

private fun estimateDoomMinutes(data: DoomSessionSummary): Double {
  // euristica: considera doom = porzione sessione con skip alto e poche interazioni
  val m = data.metrics
  val factor = (0.5 + 0.5 * m.contentSkippedRate).coerceIn(0.2, 1.0)
  return (m.durationMinutes.toFloat() * factor).coerceAtLeast(0.0)
}

private fun speedBucket(avgVelocity: Double): String {
  return when {
    avgVelocity >= 8.0 -> "Very fast"
    avgVelocity >= 5.0 -> "Fast"
    avgVelocity >= 2.5 -> "Medium"
    else -> "Slow"
  }
}

private fun buildSuggestions(triggers: List<String>): List<String> {
  // Se non hai trigger, dai 2 consigli generici
  if (triggers.isEmpty()) {
    return listOf(
      "Prova una pausa di 2 minuti (acqua / respiro) e poi decidi se continuare.",
      "Imposta un limite di tempo giornaliero o un promemoria ogni 10 minuti."
    )
  }

  val out = mutableListOf<String>()

  if (triggers.any { it.contains("duration", ignoreCase = true) || it.contains("time", ignoreCase = true) }) {
    out += "Hai superato una durata lunga: prova a impostare una sessione massima (es. 10 minuti)."
  }
  if (triggers.any { it.contains("interaction", ignoreCase = true) }) {
    out += "Poche interazioni: quando scrolli in automatico, fermati e scegli un video da guardare davvero."
  }
  if (triggers.any { it.contains("velocity", ignoreCase = true) || it.contains("speed", ignoreCase = true) }) {
    out += "Scroll molto rapido: prova a rallentare e fare 3 video “completi” prima di swipe."
  }
  if (out.isEmpty()) {
    out += "Prova una pausa breve e riapri solo se hai un obiettivo chiaro (es. cercare un contenuto specifico)."
  }
  return out.take(3)
}
