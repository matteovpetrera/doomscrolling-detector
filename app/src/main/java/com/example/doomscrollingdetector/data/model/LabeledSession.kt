package com.example.doomscrollingdetector.data.model

data class LabeledSession(
  val sessionId: String,
  val timestamp: Long,
  val metrics: SessionMetrics,
  val userLabelDoom: Boolean,
  val userEstimatedMinutes: Int
)
