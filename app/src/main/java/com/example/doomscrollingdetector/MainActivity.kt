// MainActivity.kt
package com.example.doomscrollingdetector

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.core.net.toUri
import com.example.doomscrollingdetector.ui.components.AppRoot

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val initialTab = intent?.getStringExtra("open_tab")

    // overlay permission (utile per warning / feedback overlay)
    if (!Settings.canDrawOverlays(this)) {
      startActivity(
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          "package:$packageName".toUri()
        )
      )
    }

    setContent {
      MaterialTheme {
        Surface {
          AppRoot(initialTab = initialTab)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }
}
