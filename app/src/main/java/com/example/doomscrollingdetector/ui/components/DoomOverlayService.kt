package com.example.doomscrollingdetector.ui.components

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import com.example.doomscrollingdetector.MainActivity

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

    fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // =========================
    // FULLSCREEN DIM OVERLAY
    // =========================
    val overlayContainer = FrameLayout(this).apply {
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
      )
      setBackgroundColor(Color.parseColor("#80000000")) // dim 50%
      isClickable = true
      isFocusable = true
    }

    // Tap fuori -> chiude (se preferisci tenerlo fisso, rimuovi questo listener)
    overlayContainer.setOnClickListener {
      closeOverlay()
    }

    // =========================
    // CARD CENTRATA
    // =========================
    val card = CardView(this).apply {
      radius = dp(20).toFloat()
      cardElevation = dp(12).toFloat()
      setCardBackgroundColor(Color.WHITE)
      useCompatPadding = true

      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
      ).apply {
        gravity = Gravity.CENTER
        leftMargin = dp(16)
        rightMargin = dp(16)
      }
    }

    // Consuma click dentro la card (evita chiusura overlay)
    card.setOnClickListener { /* consume */ }

    val content = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(20), dp(18), dp(20), dp(18))
    }

    // =========================
    // HEADER (ICON + TITLE)
    // =========================
    val headerRow = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }

    val warningIcon = ImageView(this).apply {
      setImageResource(android.R.drawable.ic_dialog_alert)
      layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
        rightMargin = dp(12)
      }
    }

    val title = TextView(this).apply {
      text = "Potential doomscrolling detected\nbased on your habits"
      textSize = 18f
      setTextColor(Color.BLACK)
    }

    val subtitle = TextView(this).apply {
      text = "You have scrolled the feed for $minutes minutes\nwithout significant interactions."
      textSize = 14.5f
      setTextColor("#6B6B6B".toColorInt())
    }

    headerRow.addView(warningIcon)
    headerRow.addView(title)

    content.addView(headerRow)
    content.addView(spaceH(dp(12)))
    content.addView(subtitle)
    content.addView(spaceH(dp(16)))

    // =========================
    // ACTIONS CARD
    // =========================
    val actionsCard = CardView(this).apply {
      radius = dp(16).toFloat()
      cardElevation = 0f
      setCardBackgroundColor("#F4F4F4".toColorInt())
      useCompatPadding = false
    }

    val actions = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(10), dp(10), dp(10), dp(10))
    }

    fun actionRow(iconRes: Int, text: String, onClick: () -> Unit): View {
      val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
      }

      val icon = ImageView(this).apply {
        setImageResource(iconRes)
        layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
          rightMargin = dp(12)
        }
      }

      val label = TextView(this).apply {
        this.text = text
        textSize = 16.5f
        setTextColor(Color.BLACK)
      }

      row.addView(icon)
      row.addView(label)
      return row
    }

    fun divider(): View = View(this).apply {
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(1)
      ).apply {
        leftMargin = dp(12)
        rightMargin = dp(12)
      }
      setBackgroundColor("#DDDDDD".toColorInt())
    }

    // Learn more -> Insights
    actions.addView(
      actionRow(
        iconRes = android.R.drawable.ic_menu_info_details,
        text = "Learn more"
      ) {
        openInsights()
        closeOverlay()
      }
    )

    actions.addView(divider())

    // Take a break -> Home
    actions.addView(
      actionRow(
        iconRes = android.R.drawable.ic_media_pause,
        text = "Take a break"
      ) {
        goHome()
        closeOverlay()
      }
    )

    actions.addView(divider())

    // Ignore -> close overlay
    actions.addView(
      actionRow(
        iconRes = android.R.drawable.ic_menu_close_clear_cancel,
        text = "Ignore for now"
      ) {
        closeOverlay()
      }
    )

    actionsCard.addView(actions)
    content.addView(actionsCard)

    card.addView(content)
    overlayContainer.addView(card)

    // =========================
    // WINDOW PARAMS: FULLSCREEN
    // =========================
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, // NOT focusable removed -> dim intercetta
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP
    }

    windowManager?.addView(overlayContainer, params)
    rootView = overlayContainer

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

  private fun spaceH(px: Int): View = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(1, px)
  }
}
