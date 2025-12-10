package com.example.doomscrollingdetector.data.model

data class Thresholds(
  val minSessionDuration: Double,
  val minImpulsiveScrollRate: Double,
  val minContentSkippedRate: Double,
  val maxDepthOfEngagement: Double,
  val maxInteractionRate: Double,
  val minAvgScrollVelocity: Double,
  val maxAvgWatchTime: Double
)