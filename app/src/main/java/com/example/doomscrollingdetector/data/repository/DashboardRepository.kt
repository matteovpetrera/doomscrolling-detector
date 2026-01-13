// data/repository/DashboardRepository.kt
package com.example.doomscrollingdetector.data.repository

import android.content.Context
import com.example.doomscrollingdetector.utils.DashboardUiState
import java.util.Calendar
import kotlin.math.roundToInt

class DashboardRepository(ctx: Context) {

  private val sessionsRepo = SessionRepository(ctx)
  private val insightsRepo = InsightsRepository(ctx)
  private val thresholdRepo = ThresholdRepository(ctx)

  fun buildUiState(): DashboardUiState {
    val now = System.currentTimeMillis()

    // 1) tutte le sessioni (fase 2: generiche)
    val all = sessionsRepo.loadAllSessionsGeneric()

    // 2) usage di oggi
    val todayStart = startOfDay(now)
    val todaySessions = all.filter { it.timestamp in todayStart until (todayStart + DAY_MS) }
    val todayUsageMinutes = todaySessions.sumOf { it.metrics.durationMinutes }

    // 3) weekly usage (ultimi 7 giorni, incluso oggi) + giorni validi
    val weeklyDays = (0..6).map { d ->
      val dayStart = todayStart - (6 - d) * DAY_MS
      val dayEnd = dayStart + DAY_MS
      val dayMinutes = all
        .asSequence()
        .filter { it.timestamp in dayStart until dayEnd }
        .sumOf { it.metrics.durationMinutes }

      DayBucket(
        start = dayStart,
        usageMinutes = dayMinutes
      )
    }

    val weeklyUsageMinutes = weeklyDays.map { it.usageMinutes.roundToInt() }

    // Giorni "validi" = giorni con almeno 1 minuto (o almeno una sessione)
    val validDaysCount = weeklyDays.count { it.usageMinutes > 0.0 }.coerceAtLeast(1)

    // 4) doom stats (ultimi 7 giorni)
    val rangeStart = todayStart - 6 * DAY_MS
    val rangeEnd = todayStart + DAY_MS
    val last7Doom = insightsRepo.loadDoomSessionsInRange(rangeStart, rangeEnd)

    val doomMinutes7 = last7Doom.sumOf { it.metrics.durationMinutes }
    val totalMinutes7 = weeklyDays.sumOf { it.usageMinutes }

    val doomPercent =
      if (totalMinutes7 > 0.0) ((doomMinutes7 / totalMinutes7) * 100.0).roundToInt() else 0

    // ✅ medie corrette: divido per i giorni validi, non per 7 fisso
    val avgDailyUsageMinutes = (totalMinutes7 / validDaysCount).roundToInt()
    val avgDailyDoomMinutes = (doomMinutes7 / validDaysCount).roundToInt()

    // 5) thresholds (gate principale: maxSessionDuration -> minuti)
    val thr = thresholdRepo.loadThresholdsObj()
    val doomThresholdMinutes = thr?.minSessionDuration ?: 0

    return DashboardUiState(
      avgDailyUsageMinutes = avgDailyUsageMinutes,
      weeklyUsageMinutes = weeklyUsageMinutes,
      doomPercent = doomPercent,
      avgDailyDoomMinutes = avgDailyDoomMinutes,
      doomThresholdMinutes = doomThresholdMinutes,
      sessionLimitMinutes = null
    )
  }

  private data class DayBucket(
    val start: Long,
    val usageMinutes: Double
  )

  private fun startOfDay(ts: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = ts }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  companion object {
    private const val DAY_MS = 24L * 60 * 60 * 1000
  }
}
