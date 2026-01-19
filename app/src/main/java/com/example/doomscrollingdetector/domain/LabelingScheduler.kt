package com.example.doomscrollingdetector.domain

import android.content.Context
import androidx.core.content.edit
import kotlin.random.Random

class LabelingScheduler(context: Context) {

  private val prefs = context.getSharedPreferences("labeling_policy", Context.MODE_PRIVATE)

  companion object {
    private const val SESSION_COUNTER = "session_counter"
    private const val LAST_LABEL_DAY = "last_label_day"
    private const val DAILY_LABEL_COUNT = "daily_label_count"

    private const val DAILY_LIMIT = 10                 // max 7 overlay al giorno
    private const val MIN_SESSIONS_BEFORE_ASK = 3    // prima possibilità dopo 3 sessioni
    private const val ASK_PROBABILITY = 0.50f        // 25% probabilità
  }

  fun shouldAskLabel(): Boolean {
    val now = System.currentTimeMillis()
    val todayStart = now - (now % (24*60*60*1000))

    val counter = prefs.getInt(SESSION_COUNTER, 0)
    val lastDay = prefs.getLong(LAST_LABEL_DAY, 0)
    val dailyCount = prefs.getInt(DAILY_LABEL_COUNT, 0)

    // Reset giornaliero
    if (lastDay < todayStart) {
      prefs.edit {
        putLong(LAST_LABEL_DAY, todayStart)
        putInt(DAILY_LABEL_COUNT, 0)
      }
    }

    // Troppi overlay oggi → NO
    if (dailyCount >= DAILY_LIMIT) return false

    // Non abbastanza sessioni → NO
    if (counter < MIN_SESSIONS_BEFORE_ASK) return false

    // Applicazione della probabilità random
    val hit = Random.nextFloat() < ASK_PROBABILITY

    return hit
  }

  fun onSessionFinished() {
    val counter = prefs.getInt(SESSION_COUNTER, 0)
    prefs.edit {
      putInt(SESSION_COUNTER, counter + 1)
    }
  }

  fun onLabelAsked() {
    val daily = prefs.getInt(DAILY_LABEL_COUNT, 0)
    prefs.edit {
      putInt(DAILY_LABEL_COUNT, daily + 1)
      putInt(SESSION_COUNTER, 0) // reset sessioni
    }
  }
}
