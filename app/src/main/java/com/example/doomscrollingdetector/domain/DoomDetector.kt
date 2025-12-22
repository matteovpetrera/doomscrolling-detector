package com.example.doomscrollingdetector.domain

import android.util.Log
import com.example.doomscrollingdetector.data.model.SessionMetrics
import com.example.doomscrollingdetector.data.model.Thresholds

enum class DoomLevel {
  NONE,          // nessun rischio
  WARNING,       // tempo alto ma nessuna metrica “grave”
  DOOM           // doomscrolling rilevato
}

data class DoomDecision(
  val level: DoomLevel,
  val isDoomscrolling: Boolean,
  val triggeredSignals: List<String>
)

object DoomDetector {

  private const val TAG = "DoomDetector"

  fun evaluateSession(
    metrics: SessionMetrics,
    thresholds: Thresholds?
  ): DoomDecision {
    if (thresholds == null) {
      Log.w(TAG, "⚠️ Nessuna soglia disponibile → niente detection")
      return DoomDecision(
        level = DoomLevel.NONE,
        isDoomscrolling = false,
        triggeredSignals = emptyList()
      )
    }

    val duration = metrics.durationMinutes

    // 1️⃣ GATE DEL TEMPO: se non supero la soglia, niente doom
    if (duration < thresholds.minSessionDuration) {
      Log.i(
        TAG,
        "⏱ Sessione breve (${duration}min < soglia ${thresholds.minSessionDuration}min) → no doom"
      )
      return DoomDecision(
        level = DoomLevel.NONE,
        isDoomscrolling = false,
        triggeredSignals = emptyList()
      )
    }

    // 2️⃣ CONTROLLO METRICHE SECONDARIE
    val triggers = mutableListOf<String>()

    thresholds.minImpulsiveScrollRate.let { th ->
      if (metrics.impulsiveScrollRate >= th) {
        triggers.add("impulsiveScrollRate>=${th}")
      }
    }

    thresholds.minContentSkippedRate.let { th ->
      if (metrics.contentSkippedRate >= th) {
        triggers.add("contentSkippedRate>=${th}")
      }
    }

    thresholds.minAvgScrollVelocity.let { th ->
      if (metrics.avgScrollVelocity >= th) {
        triggers.add("avgScrollVelocity>=${th}")
      }
    }

    thresholds.maxDepthOfEngagement.let { th ->
      if (metrics.depthOfEngagement <= th) {
        triggers.add("depthOfEngagement<=${th}")
      }
    }

    // 3️⃣ DECISIONE FINALE
    val isDoom = triggers.isNotEmpty()

    val level = if (isDoom) DoomLevel.DOOM else DoomLevel.WARNING

    Log.i(
      TAG,
      "🚦 Detection → duration=${"%.2f".format(duration)}min, triggers=$triggers, doom=$isDoom"
    )

    return DoomDecision(
      level = level,
      isDoomscrolling = isDoom,
      triggeredSignals = triggers
    )
  }
}
