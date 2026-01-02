package com.example.doomscrollingdetector.data.model

data class DoomSessionSummary(
  val timestamp: Long,
  val metrics: SessionMetrics,
  val triggeredSignals: List<String> = emptyList(),
  // serie temporale semplice per il grafico (minuti cumulati nel tempo)
  val timeSeriesMinutes: List<Float> = emptyList()
)
