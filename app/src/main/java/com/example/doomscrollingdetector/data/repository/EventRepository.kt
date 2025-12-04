package com.example.doomscrollingdetector.data.repository

import com.example.doomscrollingdetector.data.model.ContentTypeEvent
import com.example.doomscrollingdetector.data.model.InteractionEvent
import com.example.doomscrollingdetector.data.model.ScrollEvent
import com.example.doomscrollingdetector.data.model.SessionMetrics
import com.example.doomscrollingdetector.domain.analyzer.MetricsAggregator

class EventRepository {

  private val scrollEvents = mutableListOf<ScrollEvent>()
  private val interactionEvents = mutableListOf<InteractionEvent>()
  private val watchTimes = mutableListOf<Long>()
  private val contentEvents = mutableListOf<ContentTypeEvent>()

  fun addScrollEvent(event: ScrollEvent) {
    scrollEvents.add(event)
  }

  fun addInteractionEvent(event: InteractionEvent) {
    interactionEvents.add(event)
  }

  fun addWatchTime(time: Long) {
    watchTimes.add(time)
  }

  fun getScrollEvents() = scrollEvents.toList()
  fun getInteractionEvents() = interactionEvents.toList()
  fun getWatchTimes() = watchTimes.toList()

  fun addContentTypeEvent(event: ContentTypeEvent) {
    contentEvents.add(event)
  }

  fun getContentTypeEvents(): List<ContentTypeEvent> = contentEvents.toList()

  fun clear() {
    scrollEvents.clear()
    interactionEvents.clear()
    watchTimes.clear()
  }
}
