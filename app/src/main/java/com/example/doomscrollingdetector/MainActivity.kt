package com.example.doomscrollingdetector

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.core.net.toUri
import com.example.doomscrollingdetector.services.TikTokEventCaptureService
import com.example.doomscrollingdetector.ui.components.AppRoot
import com.google.firebase.auth.FirebaseAuth


class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val initialTab = intent?.getStringExtra("open_tab")
    FirebaseAuth.getInstance().signInAnonymously()

    // 1) Overlay permission (per banner/overlay)
    if (!Settings.canDrawOverlays(this)) {
      startActivity(
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          "package:$packageName".toUri()
        )
      )
    }

    // 2) Usage Access (per UsageEvents polling: foreground/background TikTok)
    if (!hasUsageAccess(this)) {
      // apre schermata dove l'utente deve abilitare "Accesso ai dati di utilizzo"
      startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    // 3) Accessibility Service (necessario per catturare scroll/click)
    if (!isAccessibilityServiceEnabled(this, TikTokEventCaptureService::class.java)) {
      startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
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

  private fun hasUsageAccess(ctx: Context): Boolean {
    val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.checkOpNoThrow(
      AppOpsManager.OPSTR_GET_USAGE_STATS,
      android.os.Process.myUid(),
      ctx.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
  }

  private fun isAccessibilityServiceEnabled(ctx: Context, service: Class<*>): Boolean {
    val expected = ComponentName(ctx, service).flattenToString()
    val enabled = Settings.Secure.getString(
      ctx.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabled)
    while (splitter.hasNext()) {
      val s = splitter.next()
      if (s.equals(expected, ignoreCase = true)) return true
    }
    return false
  }
}
