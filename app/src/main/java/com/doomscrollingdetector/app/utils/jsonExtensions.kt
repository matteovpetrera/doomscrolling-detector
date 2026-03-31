package com.doomscrollingdetector.app.utils

import com.doomscrollingdetector.app.data.model.LabeledSession
import com.doomscrollingdetector.app.data.model.Thresholds
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser

private val gson: Gson = GsonBuilder().create()

fun Any.toJson(): String = gson.toJson(this)


fun parseAndValidateThresholdsOrThrow(json: String?): Thresholds {
  val raw = json?.trim().orEmpty()
  if (raw.isBlank() || raw == "{}" || raw.equals("null", ignoreCase = true)) {
    throw IllegalStateException("Empty thresholds response")
  }

  val root = try {
    JsonParser.parseString(raw).asJsonObject
  } catch (e: Exception) {
    throw IllegalStateException("Invalid JSON from server", e)
  }

  if (root.has("error")) {
    throw IllegalStateException("Server error: ${root.get("error").asString}")
  }

  val tObj = if (root.has("thresholds") && root.get("thresholds").isJsonObject) {
    root.getAsJsonObject("thresholds")
  } else {
    root
  }

  fun num(key: String): Double {
    if (!tObj.has(key)) throw IllegalStateException("Missing key: $key")
    val el = tObj.get(key)
    if (!el.isJsonPrimitive || !el.asJsonPrimitive.isNumber) {
      throw IllegalStateException("Non-numeric key: $key")
    }
    val v = el.asDouble
    if (!v.isFinite()) throw IllegalStateException("Non-finite value for $key")
    return v
  }

  return Thresholds(
    minSessionDuration = num("minSessionDuration"),
    minImpulsiveScrollRate = num("minImpulsiveScrollRate"),
    minContentSkippedRate = num("minContentSkippedRate"),
    maxDepthOfEngagement = num("maxDepthOfEngagement"),
    maxInteractionRate = num("maxInteractionRate"),
    minAvgScrollVelocity = num("minAvgScrollVelocity"),
    maxAvgWatchTime = num("maxAvgWatchTime")
  )
}

fun computeFallbackThresholdsFromDataset(dataset: List<LabeledSession>): Thresholds {
  fun avg(values: List<Double>): Double =
    if (values.isEmpty()) 0.0 else values.sum() / values.size

  fun safe(v: Double): Double = if (v.isFinite()) v else 0.0

  val durations = dataset.map { it.metrics.durationMinutes }
  val impulsive = dataset.map { it.metrics.impulsiveScrollRate }
  val skipped = dataset.map { it.metrics.contentSkippedRate }
  val depth = dataset.map { it.metrics.depthOfEngagement }
  val interaction = dataset.map { it.metrics.interactionRate }
  val velocity = dataset.map { it.metrics.avgScrollVelocity }
  val watch = dataset.map { it.metrics.avgWatchTime }

  return Thresholds(
    minSessionDuration = safe(avg(durations)),
    minImpulsiveScrollRate = safe(avg(impulsive)),
    minContentSkippedRate = safe(avg(skipped)),
    maxDepthOfEngagement = safe(avg(depth)),
    maxInteractionRate = safe(avg(interaction)),
    minAvgScrollVelocity = safe(avg(velocity)),
    maxAvgWatchTime = safe(avg(watch))
  )
}