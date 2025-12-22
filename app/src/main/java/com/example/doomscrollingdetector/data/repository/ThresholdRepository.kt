package com.example.doomscrollingdetector.data.repository

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.doomscrollingdetector.data.model.Thresholds
import com.google.gson.Gson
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

  fun loadThresholdsObj(): Thresholds? {
    val raw = prefs.getString("thresholds_json", null) ?: return null
    return try {
      Gson().fromJson(raw, Thresholds::class.java)
    } catch (e: Exception) {
      Log.e("ThresholdRepo", "Failed to parse thresholds", e)
      null
    }
  }

  fun clear() {
    prefs.edit { remove("thresholds_json") }
  }
}
