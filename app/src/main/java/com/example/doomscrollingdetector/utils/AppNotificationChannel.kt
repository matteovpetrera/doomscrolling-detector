package com.example.doomscrollingdetector.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.doomscrollingdetector.R

object AppNotificationChannels {
  const val DETECTION = "detection_channel"

  fun ensureCreated(ctx: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val channel = NotificationChannel(
      DETECTION,
      "Detection alerts",
      NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
      description = "Notifications about doomscrolling detection and limits."
    }

    nm.createNotificationChannel(channel)
  }
}

class NotificationSender(private val ctx: Context) {

  @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
  fun show(id: Int, title: String, text: String) {
    AppNotificationChannels.ensureCreated(ctx)

    val notification = NotificationCompat.Builder(ctx, AppNotificationChannels.DETECTION)
      .setSmallIcon(R.drawable.ic_notification) // icona
      .setContentTitle(title)
      .setContentText(text)
      .setAutoCancel(true)
      .build()

    NotificationManagerCompat.from(ctx).notify(id, notification)
  }
}

