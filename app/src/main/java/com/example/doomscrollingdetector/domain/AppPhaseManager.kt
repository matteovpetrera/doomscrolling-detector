package com.example.doomscrollingdetector.domain

import android.content.Context
import androidx.core.content.edit

class AppPhaseManager(context: Context) {

  private val prefs = context.getSharedPreferences("app_phase", Context.MODE_PRIVATE)

  companion object {
    private const val KEY_START_TS = "warmup_start_ts"
    private const val KEY_PHASE = "phase" // "WARMUP" | "DETECTION"
    private const val WARMUP_DAYS = 14
  }

  fun currentPhase(): Phase {
    val phaseStr = prefs.getString(KEY_PHASE, null)

    // prima installazione: inizializza warmup
    if (phaseStr == null) {
      val now = System.currentTimeMillis()
      prefs.edit() { putString(KEY_PHASE, Phase.WARMUP.name).putLong(KEY_START_TS, now) }
      return Phase.WARMUP
    }

    val phase = Phase.valueOf(phaseStr)

    // auto switch se warmup finito
    if (phase == Phase.WARMUP) {
      val start = prefs.getLong(KEY_START_TS, 0L)
      val elapsedDays = (System.currentTimeMillis() - start) / (24L * 60 * 60 * 1000)
      if (elapsedDays >= WARMUP_DAYS) {
        prefs.edit() { putString(KEY_PHASE, Phase.DETECTION.name) }
        return Phase.DETECTION
      }
    }

    return phase
  }

  fun daysLeft(): Int {
    val start = prefs.getLong(KEY_START_TS, 0L)
    val elapsed = (System.currentTimeMillis() - start) / (24L * 60 * 60 * 1000)
    return (WARMUP_DAYS - elapsed).coerceAtLeast(0).toInt()
  }

  enum class Phase { WARMUP, DETECTION }
}
