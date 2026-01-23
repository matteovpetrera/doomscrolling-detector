package com.example.doomscrollingdetector.data.model

data class DoomSessionSummary(
  val sessionId: String,
  val timestamp: Long,
  val metrics: SessionMetrics,
  val triggeredSignals: List<String> = emptyList(),
  // serie temporale semplice per il grafico (minuti cumulati nel tempo)
  val watchTimes: List<Long> = emptyList(),
  val samplePeriodMs: Long = 30_000L
)
