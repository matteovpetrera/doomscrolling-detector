package com.doomscrollingdetector.app.data.model

data class UnlabeledSession(
  val sessionId: String,
  val timestamp: Long,
  val metrics: SessionMetrics,
)
