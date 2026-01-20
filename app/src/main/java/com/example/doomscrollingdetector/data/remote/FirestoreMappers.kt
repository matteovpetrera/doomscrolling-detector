package com.example.doomscrollingdetector.data.remote

import com.example.doomscrollingdetector.data.model.SessionMetrics

fun SessionMetrics.toFirestoreMap(): Map<String, Any> = mapOf(
  "startTime" to startTime,
  "endTime" to endTime,
  "durationMinutes" to durationMinutes,
  "totalScrollEvents" to totalScrollEvents,
  "avgScrollVelocity" to avgScrollVelocity,
  "impulsiveScrollRate" to impulsiveScrollRate,
  "interactionsCount" to interactionsCount,
  "interactionRate" to interactionRate,
  "contentSkippedRate" to contentSkippedRate,
  "depthOfEngagement" to depthOfEngagement,
  "avgWatchTime" to avgWatchTime,
  "contentDistribution" to contentDistribution // Map<String, Int> ok
)
