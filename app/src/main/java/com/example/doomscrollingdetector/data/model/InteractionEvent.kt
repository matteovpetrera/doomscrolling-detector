package com.example.doomscrollingdetector.data.model

public data class InteractionEvent(
  val timestamp: Long,
  val type: InteractionType
)

enum class InteractionType {
  LIKE, GENERAL, UNKNOWN
} //General si riferisce a una interazione generica (like, commento, share)
