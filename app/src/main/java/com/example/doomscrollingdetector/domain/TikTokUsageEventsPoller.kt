package com.example.doomscrollingdetector.domain

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TikTokUsageEventsPoller(
  private val ctx: Context,
  private val scope: CoroutineScope,
  private val onTikTokForeground: (ts: Long) -> Unit,
  private val onTikTokBackground: (ts: Long) -> Unit,
) {
  private val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
  private var job: Job? = null

  private var lastProcessedTs: Long = System.currentTimeMillis() - 5_000L
  private var isTikTokInForeground: Boolean? = null

  private val TIKTOK_PKG = "com.zhiliaoapp.musically"

  fun start() {
    if (job != null) return

    job = scope.launch(Dispatchers.IO) {
      while (isActive) {
        pollOnce()
        delay(1500L)
      }
    }
  }

  fun stop() {
    job?.cancel()
    job = null
  }

  private fun pollOnce() {
    val now = System.currentTimeMillis()
    val events = usm.queryEvents(lastProcessedTs, now)
    val e = UsageEvents.Event()

    var newestTs = lastProcessedTs

    while (events.hasNextEvent()) {
      events.getNextEvent(e)
      newestTs = maxOf(newestTs, e.timeStamp)

      if (e.packageName != TIKTOK_PKG) continue

      when (e.eventType) {
        // Foreground
        UsageEvents.Event.MOVE_TO_FOREGROUND,
        UsageEvents.Event.ACTIVITY_RESUMED -> {
          if (isTikTokInForeground != true) {
            isTikTokInForeground = true
            onTikTokForeground(e.timeStamp)
          }
        }

        // Background
        UsageEvents.Event.MOVE_TO_BACKGROUND,
        UsageEvents.Event.ACTIVITY_PAUSED,
        UsageEvents.Event.ACTIVITY_STOPPED -> {
          if (isTikTokInForeground != false) {
            isTikTokInForeground = false
            onTikTokBackground(e.timeStamp)
          }
        }
      }
    }

    lastProcessedTs = newestTs + 1 // +1 per non riprocessare l’ultimo evento
  }
}
