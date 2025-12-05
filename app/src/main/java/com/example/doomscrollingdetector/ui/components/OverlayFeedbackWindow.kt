package com.example.doomscrollingdetector.ui.components

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.cardview.widget.CardView
import com.example.doomscrollingdetector.data.model.LabeledSession
import com.example.doomscrollingdetector.data.model.SessionMetrics
import com.example.doomscrollingdetector.data.repository.SessionRepository
import java.util.UUID
import androidx.core.graphics.toColorInt

class FeedbackOverlayService : Service() {

  private var windowManager: WindowManager? = null
  private var rootView: View? = null

  private lateinit var sessionRepository: SessionRepository
  lateinit var radioYes: RadioButton
  lateinit var radioNo: RadioButton

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    sessionRepository = SessionRepository(this)
  }

  @SuppressLint("SetTextI18n")
  @RequiresApi(Build.VERSION_CODES.O)
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (rootView != null) return START_NOT_STICKY

    val metrics = intent?.getSerializableExtra("sessionMetrics") as? SessionMetrics

    // ROOT + padding
    val rootLayout = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(32, 32, 32, 64)
      gravity = Gravity.CENTER_HORIZONTAL
    }

    // CARD (rounded sheet)
    val card = CardView(this).apply {
      radius = 42f
      cardElevation = 20f
      setCardBackgroundColor(Color.WHITE)
      useCompatPadding = true
    }

    val content = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(56, 48, 56, 48)
    }

    // TITLE
    val title = TextView(this).apply {
      text = "🧭 Help us improve detection"
      textSize = 18f
      setTextColor(Color.BLACK)
    }

    // SUBTITLE
    val subtitle = TextView(this).apply {
      text = "Secondo te, in questa sessione sei caduto in doomscrolling?"
      textSize = 15f
      setTextColor("#555555".toColorInt())
    }

    // ---- YES / NO RADIO BUTTONS ----

    radioYes = RadioButton(this).apply {
      text = "Sì"
    }

    radioNo = RadioButton(this).apply {
      text = "No"
    }

    val radioGroup = RadioGroup(this).apply {
      orientation = RadioGroup.HORIZONTAL
      addView(radioYes)
      addView(radioNo)
    }

    // ---- TIME INPUT ----
    val timeLabel = TextView(this).apply {
      text = "Quanto tempo pensi di aver scrollato?"
      textSize = 15f
      setTextColor(Color.parseColor("#555555"))
    }
    // SLIDER LABEL
    val sliderLabel = TextView(this).apply {
      text = "Stima: 5 minuti"
      textSize = 16f
      setTextColor(Color.BLACK)
    }

    // SLIDER MINUTI
    val slider = CustomSliderView(this).apply {
      min = 1
      max = 60
      value = 10

      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        120  // altezza in pixel
      )

      onValueChange = { newValue ->
        sliderLabel.text = "Stima: $newValue minuti"
      }
    }



    // ---- BUTTONS ----

    fun createButton(txt: String, bg: String): Button {
      return Button(this).apply {
        text = txt
        textSize = 16f
        setBackgroundColor(Color.parseColor(bg))
        setTextColor(Color.BLACK)
        setPadding(20, 32, 20, 32)
        stateListAnimator = null
      }
    }

    val btnConfirm = createButton("✔ Confirm", "#E8E8E8")
    val btnDismiss = createButton("✖ Skip", "#F9F9F9")

    // CONFIRM LOGIC
    btnConfirm.setOnClickListener {
      val isRadioSelected = radioYes.isChecked || radioNo.isChecked
      if (!isRadioSelected) {
        Toast.makeText(this, "Seleziona sì o no", Toast.LENGTH_SHORT).show()
        return@setOnClickListener
      }


      val isDoom = radioYes.isChecked

      val minutesGuess = slider.value


      val labeled = metrics?.let { it1 ->
        LabeledSession(
          sessionId = UUID.randomUUID().toString(),
          metrics = it1,
          timestamp = System.currentTimeMillis(),
          userLabelDoom = isDoom,
          userEstimatedMinutes = minutesGuess,
        )
      }

      if (labeled != null) {
        sessionRepository.saveSession(labeled)
      }

      closeOverlay()
    }

    btnDismiss.setOnClickListener {
      closeOverlay()
    }

    // ASSEMBLA
    content.addView(title)
    content.addView(spaceView(12))
    content.addView(subtitle)
    content.addView(spaceView(20))
    content.addView(radioGroup)
    content.addView(spaceView(28))
    content.addView(timeLabel)
    content.addView(spaceView(8))
    content.addView(sliderLabel)
    content.addView(slider)
    content.addView(spaceView(36))
    content.addView(btnConfirm)
    content.addView(spaceView(12))
    content.addView(btnDismiss)

    card.addView(content)
    rootLayout.addView(card)

    // PARAMS
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.BOTTOM
      y = 60
    }

    windowManager?.addView(rootLayout, params)
    rootView = rootLayout

    return START_NOT_STICKY
  }

  private fun closeOverlay() {
    rootView?.let { windowManager?.removeView(it) }
    rootView = null
    stopSelf()
  }

  private fun spaceView(px: Int): View {
    return View(this).apply {
      layoutParams = LinearLayout.LayoutParams(1, px)
    }
  }
}
