package com.example.doomscrollingdetector.utils

import android.util.Log
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

fun generateThresholdsViaServer(datasetJson: String): String {
  return try {
    val client = okhttp3.OkHttpClient()

    val requestBody = datasetJson
      .toRequestBody("application/json".toMediaTypeOrNull())
    Log.i("DATASET", requestBody.toString())

    val request = okhttp3.Request.Builder()
      .url("http://172.20.10.3:8080/thresholds/compute")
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