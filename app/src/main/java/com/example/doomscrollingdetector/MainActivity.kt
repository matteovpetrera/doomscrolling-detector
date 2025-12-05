package com.example.doomscrollingdetector

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import android.widget.TextView
import androidx.core.net.toUri

class MainActivity : AppCompatActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val textView = TextView(this)
    textView.text = "TikTokLogger is running.\nEvents will be logged automatically."
    if (!Settings.canDrawOverlays(this)) {
      startActivity(
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          "package:$packageName".toUri()
        )
      )
    }
    setContentView(textView)
  }
}
