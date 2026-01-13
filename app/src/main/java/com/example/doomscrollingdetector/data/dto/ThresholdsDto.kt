package com.example.doomscrollingdetector.data.dto

import com.example.doomscrollingdetector.data.model.Thresholds

data class ThresholdsEnvelope(
  val thresholds: ThresholdsServerDto?,
  val notes: String? = null
)

data class ThresholdsServerDto(
  val minSessionDuration: Double? = null,
  val minImpulsiveScrollRate: Double? = null,
  val minContentSkippedRate: Double? = null,
  val maxDepthOfEngagement: Double? = null,
  val maxInteractionRate: Double? = null,
  val minAvgScrollVelocity: Double? = null,
  val maxAvgWatchTime: Double? = null
){
  fun toDomain(): Thresholds{
    return Thresholds(
      minSessionDuration = this.minSessionDuration ?: 0.0,
      maxInteractionRate = this.maxInteractionRate?: 0.0,
      minImpulsiveScrollRate = this.minImpulsiveScrollRate?: 0.0,
      maxDepthOfEngagement = this.maxDepthOfEngagement?: 0.0,
      maxAvgWatchTime = this.maxAvgWatchTime?: 0.0,
      minAvgScrollVelocity = this.minAvgScrollVelocity?: 0.0,
      minContentSkippedRate = this.minContentSkippedRate?: 0.0,
      )
  }
}



