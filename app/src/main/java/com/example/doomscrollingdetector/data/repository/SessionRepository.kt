package com.example.doomscrollingdetector.data.repository

import android.content.ContentValues.TAG
import android.content.Context
import android.util.Log
import com.example.doomscrollingdetector.data.model.LabeledSession
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import androidx.core.content.edit
import com.example.logtest.utils.toJson

class SessionRepository(context: Context) {

  private val prefs = context.getSharedPreferences("sessions", Context.MODE_PRIVATE)
  private val gson = Gson()

  fun saveSession(session: LabeledSession) {
    val all = loadAllSessions().toMutableList()
    all.add(session)
    prefs.edit() {
      putString("sessions_json", gson.toJson(all))
    }
    Log.i(TAG, "LABELED SESSION: ${session}")
    Log.i(TAG, "ALL LABELED SESSION: ${loadAllSessions().toJson()}")
  }

  fun loadAllSessions(): List<LabeledSession> {
    val json = prefs.getString("sessions_json", "[]")
    val type = object : TypeToken<List<LabeledSession>>() {}.type
    return gson.fromJson(json, type)
  }

  fun getTodaySessionCount(): Int {
    val today = getTodayDate()
    return loadAllSessions().count {
      isSameDay(it.timestamp, today)
    }
  }

  private fun isSameDay(ts: Long, todayStart: Long): Boolean {
    return ts >= todayStart && ts < todayStart + 24*60*60*1000
  }

  private fun getTodayDate(): Long {
    val now = System.currentTimeMillis()
    return now - (now % (24*60*60*1000))
  }
}
