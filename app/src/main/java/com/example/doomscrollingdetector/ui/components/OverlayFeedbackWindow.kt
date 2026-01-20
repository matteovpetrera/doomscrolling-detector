package com.example.doomscrollingdetector.ui.components

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import com.example.doomscrollingdetector.data.model.LabeledSession
import com.example.doomscrollingdetector.data.model.SessionMetrics
import com.example.doomscrollingdetector.data.remote.FirestoreUploader
import com.example.doomscrollingdetector.data.repository.SessionRepository
import com.example.doomscrollingdetector.utils.dayIdRomeFromEpochMs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

class FeedbackOverlayService : Service() {

  private val TAG = "FeedbackOverlay"

  private var windowManager: WindowManager? = null
  private var rootView: View? = null

  private lateinit var sessionRepository: SessionRepository
  lateinit var radioYes: RadioButton
  lateinit var radioNo: RadioButton

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    sessionRepository = SessionRepository(this)
  }

  override fun onDestroy() {
    super.onDestroy()
    serviceScope.cancel()
  }

  @SuppressLint("SetTextI18n")
  @RequiresApi(Build.VERSION_CODES.O)
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (rootView != null) return START_NOT_STICKY

    val metrics = intent?.getSerializableExtra("sessionMetrics") as? SessionMetrics

    fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // =========================
    // FULLSCREEN DIM OVERLAY
    // =========================
    val overlayContainer = FrameLayout(this).apply {
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
      )
      // Sfondo opaco (dim)
      setBackgroundColor("#80000000".toColorInt()) // ~50%
      isClickable = true
      isFocusable = true
    }

    // =========================
    // CARD (BOTTOM SHEET)
    // =========================
    val card = CardView(this).apply {
      radius = dp(20).toFloat()
      cardElevation = dp(10).toFloat()
      setCardBackgroundColor(Color.WHITE)
      useCompatPadding = true

      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
      ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        leftMargin = dp(16)
        rightMargin = dp(16)
        bottomMargin = dp(24)
      }
    }

    // Consuma click dentro la card (non chiudere l’overlay)
    card.setOnClickListener { /* consume */ }

    val content = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(20), dp(18), dp(20), dp(18))
      gravity = Gravity.CENTER_HORIZONTAL
    }

    // =========================
    // TITLE + SUBTITLE
    // =========================
    val title = TextView(this).apply {
      text = "🧭 Help us improve detection"
      textSize = 19f
      setTextColor(Color.BLACK)
      gravity = Gravity.CENTER_HORIZONTAL
    }

    val subtitle = TextView(this).apply {
      text = "Secondo te, in questa sessione sei caduto in doomscrolling?"
      textSize = 14.5f
      setTextColor("#555555".toColorInt())
      gravity = Gravity.CENTER_HORIZONTAL
    }

    // =========================
    // RADIO YES/NO
    // =========================
    radioYes = RadioButton(this).apply {
      text = "Sì"
      textSize = 16f
    }

    radioNo = RadioButton(this).apply {
      text = "No"
      textSize = 16f
    }

    val radioGroup = RadioGroup(this).apply {
      orientation = RadioGroup.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      addView(radioYes)
      addView(spaceView(dp(12)))
      addView(radioNo)
    }

    // =========================
    // SLIDER + LABELS
    // =========================
    val timeLabel = TextView(this).apply {
      text = "Quanto tempo pensi di aver scrollato?"
      textSize = 14.5f
      setTextColor("#555555".toColorInt())
      gravity = Gravity.CENTER_HORIZONTAL
    }

    val sliderLabel = TextView(this).apply {
      text = "Stima: 10 minuti"
      textSize = 16f
      setTextColor(Color.BLACK)
      gravity = Gravity.CENTER_HORIZONTAL
    }

    val slider = CustomSliderView(this).apply {
      min = 1
      max = 60
      value = 10

      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(44)
      )

      onValueChange = { newValue ->
        sliderLabel.text = "Stima: $newValue minuti"
      }
    }

    // =========================
    // BUTTONS
    // =========================
    fun createButton(txt: String, bg: String): Button {
      return Button(this).apply {
        text = txt
        textSize = 16f
        setTextColor(Color.BLACK)

        background = GradientDrawable().apply {
          cornerRadius = dp(14).toFloat()
          setColor(Color.parseColor(bg))
        }

        setPadding(dp(16), dp(14), dp(16), dp(14))
        stateListAnimator = null

        layoutParams = LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          LinearLayout.LayoutParams.WRAP_CONTENT
        )
      }
    }

    val btnConfirm = createButton("✔ Confirm", "#E8E8E8")
    val btnDismiss = createButton("✖ Skip", "#F9F9F9")

    btnConfirm.setOnClickListener {
      val isRadioSelected = radioYes.isChecked || radioNo.isChecked
      if (!isRadioSelected) {
        Toast.makeText(this, "Seleziona sì o no", Toast.LENGTH_SHORT).show()
        return@setOnClickListener
      }

      val isDoom = radioYes.isChecked
      val minutesGuess = slider.value

      val labeled = metrics?.let { m ->
        LabeledSession(
          sessionId = UUID.randomUUID().toString(),
          timestamp = System.currentTimeMillis(),
          metrics = m,
          userLabelDoom = isDoom,
          userEstimatedMinutes = minutesGuess
        )
      }

      if (labeled != null) {
        //save locale
        sessionRepository.saveSession(labeled)
        //save remote
        serviceScope.launch {
          val dayId = dayIdRomeFromEpochMs(System.currentTimeMillis())
          val uploader = FirestoreUploader(this@FeedbackOverlayService)

          //session
          uploader.uploadLabeledSession(dayId, labeled)
        }
      } else {
        Log.w(TAG, "metrics is null -> nothing saved")
      }

      closeOverlay()
    }

    btnDismiss.setOnClickListener { closeOverlay() }

    // =========================
    // ASSEMBLA
    // =========================
    content.addView(title)
    content.addView(spaceH(dp(8)))
    content.addView(subtitle)
    content.addView(spaceH(dp(16)))
    content.addView(radioGroup)
    content.addView(spaceH(dp(18)))
    content.addView(timeLabel)
    content.addView(spaceH(dp(6)))
    content.addView(sliderLabel)
    content.addView(spaceH(dp(8)))
    content.addView(slider)
    content.addView(spaceH(dp(18)))
    content.addView(btnConfirm)
    content.addView(spaceH(dp(10)))
    content.addView(btnDismiss)

    card.addView(content)
    overlayContainer.addView(card)

    // =========================
    // WINDOW PARAMS (FULLSCREEN)
    // =========================
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP
    }

    windowManager?.addView(overlayContainer, params)
    rootView = overlayContainer

    return START_NOT_STICKY
  }

  private fun closeOverlay() {
    rootView?.let { windowManager?.removeView(it) }
    rootView = null
    stopSelf()
  }

  // Spacer verticale (altezza)
  private fun spaceH(px: Int): View {
    return View(this).apply {
      layoutParams = LinearLayout.LayoutParams(1, px)
    }
  }

  // Spacer orizzontale (larghezza)
  private fun spaceView(px: Int): View {
    return View(this).apply {
      layoutParams = LinearLayout.LayoutParams(px, 1)
    }
  }
}
