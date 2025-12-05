package com.example.doomscrollingdetector.data.model

data class Thresholds(
  val maxSessionDuration: Double,
  val maxImpulsiveRate: Double,
  val maxSkipRate: Double,
  val maxAvgVelocity: Double
)