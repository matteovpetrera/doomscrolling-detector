package com.example.doomscrollingdetector.utils

import android.content.ContentValues.TAG
import android.graphics.Bitmap
import android.util.Log
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val BASE_URL = "https://doomscrolling-detector-server.onrender.com"

// OkHttp client riutilizzabile (meglio di crearne uno ogni volta)
private val client: okhttp3.OkHttpClient = okhttp3.OkHttpClient.Builder()
  .connectTimeout(15, TimeUnit.SECONDS)
  .readTimeout(60, TimeUnit.SECONDS)
  .writeTimeout(60, TimeUnit.SECONDS)
  .build()

fun generateThresholdsViaServer(datasetJson: String): String {
  return try {
    val requestBody = datasetJson
      .toRequestBody("application/json".toMediaTypeOrNull())

    val request = okhttp3.Request.Builder()
      .url("$BASE_URL/thresholds/compute")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val body = response.body?.string()

    if (!response.isSuccessful) {
      Log.e("ThresholdsGen", "❌ HTTP ${response.code}: $body")
      return "{}"
    }

    Log.i("ThresholdsGen", "🌐 SERVER THRESHOLDS RESULT: $body")
    body ?: "{}"

  } catch (e: Exception) {
    Log.e("ThresholdsGen", "❌ Threshold server error: ${e.message}", e)
    "{}"
  }
}

fun updateThresholdsViaServer(newSessionsJson: String): String {
  return try {
    val requestBody = newSessionsJson
      .toRequestBody("application/json".toMediaTypeOrNull())

    val request = okhttp3.Request.Builder()
      .url("$BASE_URL/thresholds/update")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val body = response.body?.string()

    if (!response.isSuccessful) {
      Log.e("ThresholdUpdate", "❌ HTTP ${response.code}: $body")
      return "{}"
    }

    Log.i("ThresholdUpdate", "🌐 SERVER THRESHOLDS RESULT: $body")
    body ?: "{}"

  } catch (e: Exception) {
    Log.e("ThresholdUpdate", "❌ Threshold server error: ${e.message}", e)
    "{}"
  }
}

fun classifyViaServer(bitmap: Bitmap): String {
  return try {
    val cropped = cropCenterForVideo(bitmap)

    val stream = ByteArrayOutputStream()
    cropped.compress(Bitmap.CompressFormat.JPEG, 80, stream)
    val jpegBytes = stream.toByteArray()

    val requestBody = okhttp3.MultipartBody.Builder()
      .setType(okhttp3.MultipartBody.FORM)
      .addFormDataPart(
        "file",
        "frame.jpg",
        okhttp3.RequestBody.create("image/jpeg".toMediaTypeOrNull(), jpegBytes)
      )
      .build()

    val request = okhttp3.Request.Builder()
      .url("$BASE_URL/classify")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val body = response.body?.string()

    if (!response.isSuccessful) {
      Log.e(TAG, "❌ HTTP ${response.code}: $body")
      return "{}"
    }

    Log.i(TAG, "🌐 SERVER RESULT: $body")
    body ?: "{}"

  } catch (e: Exception) {
    Log.e(TAG, "❌ ServerClassifier error: ${e.message}", e)
    "{}"
  }
}

private fun cropCenterForVideo(bmp: Bitmap): Bitmap {
  val w = bmp.width
  val h = bmp.height

  val cropW = (w * 0.90).toInt()
  val cropH = (h * 0.70).toInt()
  val left = (w - cropW) / 2
  val top = ((h - cropH) / 2.5).toInt()

  return Bitmap.createBitmap(bmp, left, top, cropW, cropH)
}
