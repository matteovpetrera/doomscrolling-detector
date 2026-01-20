package com.example.doomscrollingdetector.data.repository

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.doomscrollingdetector.data.dto.ThresholdsEnvelope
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

  fun loadThresholdsObj(): Thresholds? {
    val raw = prefs.getString("thresholds_json", null) ?: return null
    Log.i("THRESHOLDS", "RAW: $raw")
    return try {
      Log.i("THRESHOLDS", "OBJ: ${Gson().fromJson(raw, Thresholds::class.java)}")
      Gson().fromJson(raw, Thresholds::class.java)
    } catch (e: Exception) {
      Log.e("ThresholdRepo", "Failed to parse thresholds", e)
      null
    }
  }

  fun loadThresholds(): String? {
    val raw = prefs.getString("thresholds_json", null) ?: return null
    Log.i("THRESHOLDS", "RAW: $raw")
    return raw
  }

  fun clear() {
    prefs.edit { remove("thresholds_json") }
  }
}
