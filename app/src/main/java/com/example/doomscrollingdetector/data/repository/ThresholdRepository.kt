package com.example.doomscrollingdetector.data.repository

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

class ThresholdRepository(context: Context) {

  private val prefs = context.getSharedPreferences("doom_thresholds", Context.MODE_PRIVATE)

  fun saveThresholds(json: String) {
    prefs.edit {
      putString("thresholds_json", json)
    }
  }

  fun loadThresholds(): JSONObject? {
    val raw = prefs.getString("thresholds_json", null) ?: return null
    return JSONObject(raw)
  }

  fun clear() {
    prefs.edit { remove("thresholds_json") }
  }
}
