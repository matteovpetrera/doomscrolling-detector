package com.example.doomscrollingdetector.data.model

data class ExtractedContent(
  val rawText: String,
  val detectedTags: List<String>,
  val timestamp: Long
)