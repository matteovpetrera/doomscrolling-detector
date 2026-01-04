package com.example.doomscrollingdetector.services

import android.Manifest
import androidx.annotation.RequiresPermission
import com.example.doomscrollingdetector.data.repository.NotificationsRepository
import com.example.doomscrollingdetector.utils.NotificationSender

class NotificationsService(
  private val repo: NotificationsRepository,
  private val sender: NotificationSender
) {
  private var lastRiskHighAt: Long = 0
  private val riskCooldownMs = 5 * 60 * 1000L

  @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
  suspend fun notifyRiskHigh() {
    val now = System.currentTimeMillis()
    if (now - lastRiskHighAt < riskCooldownMs) return
    lastRiskHighAt = now

    val title = "Take a break?"
    val msg = "High doomscrolling risk detected."

    val rowId = repo.add("DOOM_RISK_HIGH", title, msg)
    sender.show(rowId.toInt(), title, msg)
  }

  @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
  suspend fun notifyDailyLimitReached(appName: String, minutes: Int) {
    val title = "Daily limit reached"
    val msg = "$appName exceeded your daily limit ($minutes min)."

    val rowId = repo.add("DAILY_LIMIT_REACHED", title, msg)
    sender.show(rowId.toInt(), title, msg)
  }
}
