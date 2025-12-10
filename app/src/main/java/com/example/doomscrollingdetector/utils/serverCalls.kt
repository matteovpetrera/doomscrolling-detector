package com.example.doomscrollingdetector.utils

import android.util.Log
import com.example.logtest.utils.toJson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

private var SERVER_IP = "172.20.10.3"

fun generateThresholdsViaServer(datasetJson: String): String {
  return try {
    val client = okhttp3.OkHttpClient()

    val requestBody = datasetJson
      .toRequestBody("application/json".toMediaTypeOrNull())
    Log.i("DATASET", requestBody.toString())

    val request = okhttp3.Request.Builder()
      .url("http://${SERVER_IP}:8080/thresholds/compute")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val result = response.body?.string()

    Log.i("ThresholdsGen", "🌐 SERVER THRESHOLDS RESULT: $result")

    result ?: "{}"

  } catch (e: Exception) {
    Log.e("ThresholdsGen", "❌ Threshold server error: ${e.message}")
    "{}"
  }
}

fun updateThresholdsViaServer(newSessionsJson: String): String {
  return try {
    val client = okhttp3.OkHttpClient()

    val requestBody = newSessionsJson
      .toRequestBody("application/json".toMediaTypeOrNull())
    Log.i("NEW SESSIONS", requestBody.toString())

    val request = okhttp3.Request.Builder()
      .url("http://${SERVER_IP}:8080/thresholds/update")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val result = response.body?.string()

    Log.i("ThresholdUpdate", "🌐 SERVER THRESHOLDS RESULT: $result")

    result ?: "{}"

  } catch (e: Exception) {
    Log.e("ThresholdUpdate", "❌ Threshold server error: ${e.message}")
    "{}"
  }
}
