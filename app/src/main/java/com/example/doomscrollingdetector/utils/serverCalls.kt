package com.example.doomscrollingdetector.utils

import android.content.ContentValues.TAG
import android.graphics.Bitmap
import android.util.Log
import com.example.logtest.utils.toJson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream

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

fun classifyViaServer(bitmap: Bitmap): String {
  return try {
    val cropped = cropCenterForVideo(bitmap)

    val stream = ByteArrayOutputStream()
    cropped.compress(Bitmap.CompressFormat.JPEG, 80, stream)
    val jpegBytes = stream.toByteArray()

    val client = okhttp3.OkHttpClient()

    val requestBody = okhttp3.MultipartBody.Builder()
      .setType(okhttp3.MultipartBody.FORM)
      .addFormDataPart(
        "file", "frame.jpg",
        okhttp3.RequestBody.create("image/jpeg".toMediaTypeOrNull(), jpegBytes)
      )
      .build()

    val request = okhttp3.Request.Builder()
      .url("http://192.168.1.138:8080/classify")
      .post(requestBody)
      .build()

    val response = client.newCall(request).execute()
    val result = response.body?.string()

    Log.i(TAG, "🌐 SERVER RESULT: $result")

    result ?: "{}"

  } catch (e: Exception) {
    Log.e(TAG, "❌ ServerClassifier error: ${e.message}")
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
