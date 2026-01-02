package com.example.doomscrollingdetector.data.repository

import android.content.Context
import androidx.core.content.edit
import com.example.doomscrollingdetector.data.model.DoomSessionSummary
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class InsightsRepository(ctx: Context) {

  private val prefs = ctx.getSharedPreferences("insights", Context.MODE_PRIVATE)
  private val gson = Gson()

  fun saveDoomSession(summary: DoomSessionSummary) {
    val all = loadAllDoomSessions().toMutableList()
    all.add(summary)
    prefs.edit {
      putString("doom_sessions_json", gson.toJson(all))
      putString("last_doom_json", gson.toJson(summary)) // comodo per la schermata Insights
    }
  }

  fun loadLastDoomSession(): DoomSessionSummary? {
    val raw = prefs.getString("last_doom_json", null) ?: return null
    return runCatching { gson.fromJson(raw, DoomSessionSummary::class.java) }.getOrNull()
  }

  fun loadAllDoomSessions(): List<DoomSessionSummary> {
    val raw = prefs.getString("doom_sessions_json", "[]")
    val type = object : TypeToken<List<DoomSessionSummary>>() {}.type
    return runCatching { gson.fromJson<List<DoomSessionSummary>>(raw, type) }.getOrElse { emptyList() }
  }

  fun loadDoomSessionsInRange(fromTs: Long, toTs: Long): List<DoomSessionSummary> {
    return loadAllDoomSessions().filter { it.metrics.startTime in fromTs until toTs }
  }
}
