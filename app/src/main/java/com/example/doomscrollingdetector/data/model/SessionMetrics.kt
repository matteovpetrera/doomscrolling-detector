package com.example.doomscrollingdetector.data.model

data class SessionMetrics(
  val startTime: Long,
  val endTime: Long,
  val durationMinutes: Double,
  val totalScrollEvents: Int,
  val avgScrollVelocity: Double,
  val impulsiveScrollRate: Double,
  val interactionsCount: Int,
  val interactionRate: Double,
  val contentSkippedRate: Double,
  val depthOfEngagement: Double,
  val avgWatchTime: Double,
  val contentDistribution: Map<String, Int>
): java.io.Serializable
