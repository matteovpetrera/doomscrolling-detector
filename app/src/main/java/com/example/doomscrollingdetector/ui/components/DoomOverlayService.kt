package com.example.doomscrollingdetector.ui.components

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import com.example.doomscrollingdetector.MainActivity
import com.example.doomscrollingdetector.R

class DoomOverlayService : Service() {

  private var windowManager: WindowManager? = null
  private var rootView: View? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
  }

  @SuppressLint("SetTextI18n")
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (rootView != null) return START_NOT_STICKY

    if (!Settings.canDrawOverlays(this)) return START_NOT_STICKY

    val minutes = intent?.getIntExtra("minutesScrolled", 10) ?: 10

    // Root layout (bottom)
    val rootLayout = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(24, 24, 24, 48)
      gravity = Gravity.CENTER_HORIZONTAL
    }

    val card = CardView(this).apply {
      radius = 48f
      cardElevation = 22f
      setCardBackgroundColor(Color.WHITE)
      useCompatPadding = true
    }

    val content = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(44, 40, 44, 28)
    }

    // Header row (icon + title)
    val headerRow = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }

    val warningIcon = ImageView(this).apply {
      // usa una tua icona warning. Se non ce l’hai, metti icona di sistema o aggiungila in drawable
      setImageResource(android.R.drawable.ic_dialog_alert)
      layoutParams = LinearLayout.LayoutParams(64, 64).apply { rightMargin = 20 }
    }

    val title = TextView(this).apply {
      text = "Potential doomscrolling detected\nbased on your habits"
      textSize = 18f
      setTextColor(Color.BLACK)
    }

    val subtitle = TextView(this).apply {
      text = "You have scrolled the feed for $minutes minutes\nwithout significant interactions."
      textSize = 15f
      setTextColor("#6B6B6B".toColorInt())
    }

    headerRow.addView(warningIcon)
    headerRow.addView(title)

    content.addView(headerRow)
    content.addView(space(16))
    content.addView(subtitle)
    content.addView(space(26))

    // Actions list (3 rows) – stile “sheet” come immagine
    val actionsCard = CardView(this).apply {
      radius = 28f
      cardElevation = 0f
      setCardBackgroundColor("#F4F4F4".toColorInt())
      useCompatPadding = false
    }

    val actions = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(10, 10, 10, 10)
    }

    fun actionRow(
      iconRes: Int,
      text: String,
      onClick: () -> Unit
    ): View {
      val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(22, 22, 22, 22)
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        background = null
      }

      val icon = ImageView(this).apply {
        setImageResource(iconRes)
        layoutParams = LinearLayout.LayoutParams(56, 56).apply { rightMargin = 18 }
      }

      val label = TextView(this).apply {
        this.text = text
        textSize = 18f
        setTextColor(Color.BLACK)
      }

      row.addView(icon)
      row.addView(label)
      return row
    }

    fun divider(): View = View(this).apply {
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        2
      ).apply { leftMargin = 22; rightMargin = 22 }
      setBackgroundColor("#DDDDDD".toColorInt())
    }

    // Learn more -> Insights
    actions.addView(actionRow(
      iconRes = android.R.drawable.ic_menu_info_details,
      text = "Learn more"
    ) {
      openInsights()
      closeOverlay()
    })

    actions.addView(divider())

    // Take a break -> “chiude TikTok” (torna alla Home)
    actions.addView(actionRow(
      iconRes = android.R.drawable.ic_media_pause,
      text = "Take a break"
    ) {
      goHome()
      closeOverlay()
    })

    actions.addView(divider())

    // Ignore -> chiude solo banner
    actions.addView(actionRow(
      iconRes = android.R.drawable.ic_menu_close_clear_cancel,
      text = "Ignore for now"
    ) {
      closeOverlay()
    })

    actionsCard.addView(actions)

    content.addView(actionsCard)

    card.addView(content)
    rootLayout.addView(card)

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
              WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.BOTTOM
      y = 60
    }

    windowManager?.addView(rootLayout, params)
    rootView = rootLayout

    return START_NOT_STICKY
  }

  private fun openInsights() {
    val intent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      putExtra("open_tab", "INSIGHTS")
    }
    startActivity(intent)
  }

  private fun goHome() {
    // Android non consente di “killare” TikTok; questo lo manda in background tornando alla home.
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    startActivity(homeIntent)
  }

  private fun closeOverlay() {
    rootView?.let { windowManager?.removeView(it) }
    rootView = null
    stopSelf()
  }

  private fun space(px: Int): View = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(1, px)
  }
}
