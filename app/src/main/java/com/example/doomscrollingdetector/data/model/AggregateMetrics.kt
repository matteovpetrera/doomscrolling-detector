package com.example.doomscrollingdetector.data.model

data class AggregatedMetrics(
  val sessionStart: Long,
  val sessionEnd: Long,
  val sessionMetrics: SessionMetrics,
  val scrollEvents: List<ScrollEvent>,
  val interactionEvents: List<InteractionEvent>,
  val videoWatchTimes: List<Long>
)
