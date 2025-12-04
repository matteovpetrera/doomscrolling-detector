package com.example.doomscrollingdetector.domain.analyzer

import com.example.doomscrollingdetector.data.model.ContentTypeEvent
import com.example.doomscrollingdetector.data.model.InteractionEvent
import com.example.doomscrollingdetector.data.model.ScrollEvent
import com.example.doomscrollingdetector.data.model.SessionMetrics

object MetricsAggregator {

  private const val THRESHOLD_IMPULSIVE = 2.0f
  private const val SKIP_THRESHOLD = 2000L // 2 secondi

  fun aggregate(
    scrollEvents: List<ScrollEvent>,
    interactions: List<InteractionEvent>,
    sessionStart: Long,
    sessionEnd: Long,
    videoWatchTimes: List<Long>,
    contentTypes: List<ContentTypeEvent>,
  ): SessionMetrics {

    val durationMinutes = (sessionEnd - sessionStart) / 60000.0

    // Caso sessione vuota
    if (scrollEvents.isEmpty()) {
      return SessionMetrics(
        startTime = sessionStart,
        endTime = sessionEnd,
        durationMinutes = durationMinutes,
        totalScrollEvents = 0,
        avgScrollVelocity = 0.0,
        impulsiveScrollRate = 0.0,
        interactionsCount = interactions.size,
        interactionRate = 0.0,
        contentSkippedRate = 0.0,
        depthOfEngagement = 0.0,
        avgWatchTime = 0.0,
        contentDistribution = emptyMap()
      )
    }

    // -----------------------------
    // SCROLL VELOCITY & IMPULSIVITY
    // -----------------------------
    val avgVelocity = scrollEvents.map { it.velocity }.average()

    val impulsiveRate =
      scrollEvents.count { it.velocity > THRESHOLD_IMPULSIVE }.toDouble() /
              scrollEvents.size.toDouble()

    val interactionRate =
      interactions.size.toDouble() / scrollEvents.size.toDouble()

    // -----------------------------
    // SKIP RATE BASED ON WATCH TIME
    // -----------------------------
    val totalVideos = videoWatchTimes.size
    val skippedVideos = videoWatchTimes.count { it < SKIP_THRESHOLD }

    val skippedRate =
      if (totalVideos > 0) skippedVideos.toDouble() / totalVideos.toDouble()
      else 0.0

    val depthOfEngagement = 1.0 - skippedRate

    // -----------------------------
    // AVERAGE WATCH TIME
    // -----------------------------
    val avgWatchTime =
      if (videoWatchTimes.isNotEmpty()) videoWatchTimes.average()
      else 0.0

    // -----------------------------
    // CONTENT TYPE DISTRIBUTION
    // -----------------------------
    val contentDistribution =
      contentTypes.groupingBy { it.contentType }.eachCount()

    // -----------------------------
    // RETURN METRICS
    // -----------------------------
    return SessionMetrics(
      startTime = sessionStart,
      endTime = sessionEnd,
      durationMinutes = durationMinutes,
      totalScrollEvents = scrollEvents.size,
      avgScrollVelocity = avgVelocity,
      impulsiveScrollRate = impulsiveRate,
      interactionsCount = interactions.size,
      interactionRate = interactionRate,
      contentSkippedRate = skippedRate,
      depthOfEngagement = depthOfEngagement,
      avgWatchTime = avgWatchTime,
      contentDistribution = contentDistribution
    )
  }
}
