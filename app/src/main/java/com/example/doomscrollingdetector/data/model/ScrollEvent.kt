package com.example.doomscrollingdetector.data.model

data class ScrollEvent(
  val timestamp: Long,
  val totalDelta: Int,
  val durationMs: Long,
  val velocity: Float,
  val direction: String
)

