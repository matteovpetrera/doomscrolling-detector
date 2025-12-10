package com.example.doomscrollingdetector.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.doomscrollingdetector.data.model.ContentTypeEvent
import com.example.doomscrollingdetector.data.model.InteractionEvent
import com.example.doomscrollingdetector.data.model.InteractionType
import com.example.doomscrollingdetector.data.model.ScrollEvent
import com.example.doomscrollingdetector.data.model.SessionMetrics
import com.example.doomscrollingdetector.data.repository.EventRepository
import com.example.doomscrollingdetector.data.repository.SessionRepository
import com.example.doomscrollingdetector.data.repository.ThresholdRepository
import com.example.doomscrollingdetector.domain.LabelingScheduler
import com.example.doomscrollingdetector.domain.MetricsAggregator
import com.example.doomscrollingdetector.ui.components.FeedbackOverlayService
import com.example.doomscrollingdetector.utils.updateThresholdsViaServer
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import androidx.core.content.edit
import com.example.doomscrollingdetector.MainActivity
import com.example.doomscrollingdetector.utils.generateThresholdsViaServer
import com.google.gson.Gson

class TikTokEventCaptureService : AccessibilityService() {

  private val TAG = "TikTokEventCapture"

  private val handler = Handler(Looper.getMainLooper())
  private val eventRepo = EventRepository()

  // ----------------------------
  // Variabili scroll singoli
  // ----------------------------
  private var lastScrollEventTime = 0L
  private var lastScrollY = 0
  private var scrollStartTime = 0L
  private var scrollStartY = 0
  private var isScrolling = false

  private var lastVideoStartTime = 0L
  private var eventsCountDuringGesture = 0
  private var cumulativeDelta = 0

  private val NO_SCROLL_TIMEOUT = 250L
  private val MIN_TOTAL_DELTA = 30
  private val MIN_EVENTS_PER_GESTURE = 2
  private val MIN_SCROLL_DELTA = 10

  private var scrollEndRunnable: Runnable? = null

  // ----------------------------
  // Variabili scroll session
  // ----------------------------
  private var sessionStartTime = 0L
  private var lastScrollTime = 0L
  private var isSessionActive = false
  private var sessionEndRunnable: Runnable? = null
  private val SESSION_IDLE_TIMEOUT_MS = 20000L // 20 secondi

  // ----------------------------
  // Interazioni (click)
  // ----------------------------
  private var lastClickTime = 0L
  private val DOUBLE_TAP_THRESHOLD_MS = 300L

  // ----------------------------
  // Screenshot routine
  // ----------------------------
  private var screenshotJob: Job? = null

  // ----------------------------
  // scheduler + session repo + overlay ui
  // ----------------------------
  private lateinit var labelingScheduler: LabelingScheduler
  private lateinit var sessionRepository: SessionRepository
  private lateinit var thresholdRepository: ThresholdRepository


  override fun onServiceConnected() {
    super.onServiceConnected()

    labelingScheduler = LabelingScheduler(this)
    sessionRepository = SessionRepository(this)
    thresholdRepository = ThresholdRepository(this)

    Log.i(TAG, "Service connected ✅")
    //Log.i(TAG, "TODAY THRESHOLDS" + thresholdRepository.loadThresholds().toString())
  }

  @RequiresApi(Build.VERSION_CODES.R)
  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    if (event.packageName?.toString() != "com.zhiliaoapp.musically") return

    val ts = System.currentTimeMillis()

    when (event.eventType) {
      AccessibilityEvent.TYPE_VIEW_SCROLLED -> handleScrollEvent(event, ts)
      AccessibilityEvent.TYPE_VIEW_CLICKED -> handleClickEvent(event, ts)
    }
  }

  // ----------------------------
  // CLICK / INTERACTION HANDLER
  // ----------------------------
  private fun handleClickEvent(event: AccessibilityEvent, timestamp: Long) {
    val viewId = try {
      event.source?.viewIdResourceName ?: "unknown"
    } catch (_: Throwable) {
      "no-source"
    }

    val diff = timestamp - lastClickTime

    if (diff in 50..DOUBLE_TAP_THRESHOLD_MS) {
      Log.i(TAG, "Detected DOUBLE TAP (LIKE)")
      eventRepo.addInteractionEvent(InteractionEvent(timestamp, InteractionType.LIKE))
    }else if (!viewId.contains("mf", ignoreCase = true) && !viewId.contains("long_press_layout", ignoreCase = true)){
      Log.i(TAG, "General Video Interaction on: $viewId")
      eventRepo.addInteractionEvent(InteractionEvent(timestamp, InteractionType.GENERAL))
    }else if (viewId.contains("mf", ignoreCase = true)){
      Log.i(TAG, "Switch Tab: $viewId")
      //termino la sessione di scroll
      if(isSessionActive){
        endScrollSession()
      }
    }

    lastClickTime = timestamp

  }

  // ----------------------------
  // SCROLL EVENT HANDLER
  // ----------------------------
  @RequiresApi(Build.VERSION_CODES.R)
  private fun handleScrollEvent(event: AccessibilityEvent, timestamp: Long) {
    val dx = event.scrollX
    val dy = event.scrollY

    if (abs(dy) <= MIN_SCROLL_DELTA || abs(dy) <= abs(dx)) return

    // ---------------------------
    // SESSION START
    // ---------------------------
    if (!isSessionActive) {
      isSessionActive = true
      sessionStartTime = timestamp

      Log.i(TAG, "🚀 Scroll SESSION START")

      checkAndRunDailyThresholdUpdate()
      startScreenshotRoutine()
      startSessionEndWatcher()
    }

    lastScrollTime = timestamp

    // ---------------------------
    // GESTURE START
    // ---------------------------
    if (!isScrolling) {

      if (lastVideoStartTime != 0L) {
        val watchTime = timestamp - lastVideoStartTime
        Log.i(TAG, "⏱ Video watch time = ${watchTime}ms")
        eventRepo.addWatchTime(watchTime)
      }

      isScrolling = true
      scrollStartTime = timestamp
      scrollStartY = dy
      cumulativeDelta = 0
      eventsCountDuringGesture = 0

      Log.i(TAG, "🟢 Gesture START at Y=$scrollStartY")
    }

    val deltaY = dy - lastScrollY
    cumulativeDelta += abs(deltaY)
    eventsCountDuringGesture++
    lastScrollY = dy
    lastScrollEventTime = timestamp

    Log.d(TAG, "↕ Scroll deltaY=$deltaY cumulative=$cumulativeDelta")

    // ---------------------------
    // GESTURE END TIMER
    // ---------------------------
    scrollEndRunnable?.let { handler.removeCallbacks(it) }
    scrollEndRunnable = Runnable {
      val elapsed = System.currentTimeMillis() - lastScrollEventTime
      if (elapsed >= NO_SCROLL_TIMEOUT && isScrolling) {
        finishScrollGesture()
      }
    }
    handler.postDelayed(scrollEndRunnable!!, NO_SCROLL_TIMEOUT)
  }

  // ----------------------------
  // FINE GESTURE
  // ----------------------------
  private fun finishScrollGesture() {
    val gestureEndTime = lastScrollEventTime
    val duration = gestureEndTime - scrollStartTime
    val totalDelta = lastScrollY - scrollStartY
    val velocity = if (duration > 0) abs(totalDelta).toFloat() / duration else 0f
    val direction = when {
      totalDelta > 0 -> "DOWN"
      totalDelta < 0 -> "UP"
      else -> "NONE"
    }

    if (cumulativeDelta >= MIN_TOTAL_DELTA && eventsCountDuringGesture >= MIN_EVENTS_PER_GESTURE) {

      Log.i(
        TAG,
        "🔚 GESTURE END → ΔY=$totalDelta, duration=${duration}ms, " +
                "velocity=${"%.3f".format(velocity)} px/ms, direction=$direction"
      )

      val scrollEvent = ScrollEvent(
        timestamp = gestureEndTime,
        totalDelta = totalDelta,
        durationMs = duration,
        velocity = velocity,
        direction = direction
      )
      eventRepo.addScrollEvent(scrollEvent)
    } else {
      Log.i(TAG, "⚪ Gesture ignored (too small)")
    }

    lastVideoStartTime = System.currentTimeMillis()

    isScrolling = false
    cumulativeDelta = 0
    eventsCountDuringGesture = 0
  }

  // ----------------------------
  // FINE SESSIONE
  // ----------------------------
  private fun endScrollSession() {
    isSessionActive = false
    stopScreenshotRoutine()

    val sessionEnd = lastScrollTime
    val sessionStart = sessionStartTime

    Log.i(TAG, "🛑 Scroll SESSION END")

    val scrollEvents = eventRepo.getScrollEvents()
    val interactionEvents = eventRepo.getInteractionEvents()

    val metrics = MetricsAggregator.aggregate(
      scrollEvents = scrollEvents,
      interactions = interactionEvents,
      sessionStart = sessionStart,
      sessionEnd = sessionEnd,
      videoWatchTimes = eventRepo.getWatchTimes(),
      contentTypes = eventRepo.getContentTypeEvents()
    )

    Log.i(TAG, "📊 FINAL SESSION METRICS:\n$metrics")
    labelingScheduler.onSessionFinished()

    if (labelingScheduler.shouldAskLabel()) {
      showFeedbackOverlay(metrics)
      labelingScheduler.onLabelAsked()
    }

    eventRepo.clear()
    sessionEndRunnable = null
  }


  private fun startSessionEndWatcher() {
    if (sessionEndRunnable != null) return

    sessionEndRunnable = object : Runnable {
      override fun run() {
        val idle = System.currentTimeMillis() - lastScrollTime

        if (isSessionActive && idle > SESSION_IDLE_TIMEOUT_MS) {
          Log.i(TAG, "💤 Idle > 20s → ending session")
          endScrollSession()
        }

        handler.postDelayed(this, 1000)
      }
    }

    handler.postDelayed(sessionEndRunnable!!, 1000)
  }

  override fun onInterrupt() {}

  // ----------------------------
  // SCREENSHOT ROUTINE
  // ----------------------------
  @RequiresApi(Build.VERSION_CODES.R)
  private fun startScreenshotRoutine() {
    screenshotJob?.cancel()

    Log.i(TAG, "📸 Screenshot routine START")

    screenshotJob = CoroutineScope(Dispatchers.Main).launch {
      while (isSessionActive) {
        delay(30000)
        captureScreenshot()
      }
    }
  }

  private fun stopScreenshotRoutine() {
    Log.i(TAG, "📵 Screenshot routine STOP")
    screenshotJob?.cancel()
  }

  // ----------------------------
  // SCREENSHOT
  // ----------------------------
  @RequiresApi(Build.VERSION_CODES.R)
  private fun captureScreenshot() {
    val executor = ContextCompat.getMainExecutor(this)

    takeScreenshot(
      Display.DEFAULT_DISPLAY,
      executor,
      object : TakeScreenshotCallback {
        override fun onSuccess(result: ScreenshotResult) {
          Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)?.let {
            Log.i(TAG, "📸 Screenshot captured successfully")
            processScreenshot(it)
          }
        }

        override fun onFailure(errorCode: Int) {
          Log.e(TAG, "❌ Screenshot failed: code=$errorCode")
        }
      }
    )
  }

  // ----------------------------
  // SERVER CONTENT CLASSIFICATION
  // ----------------------------
  private fun cropCenterForVideo(bmp: Bitmap): Bitmap {
    val w = bmp.width
    val h = bmp.height

    val cropW = (w * 0.90).toInt()
    val cropH = (h * 0.70).toInt()
    val left = (w - cropW) / 2
    val top = ((h - cropH) / 2.5).toInt()

    return Bitmap.createBitmap(bmp, left, top, cropW, cropH)
  }

  private fun classifyViaServer(bitmap: Bitmap): String {
    return try {
      val cropped = cropCenterForVideo(bitmap)

      val stream = ByteArrayOutputStream()
      cropped.compress(Bitmap.CompressFormat.JPEG, 80, stream)
      val jpegBytes = stream.toByteArray()

      val client = okhttp3.OkHttpClient()

      val requestBody = okhttp3.MultipartBody.Builder()
        .setType(okhttp3.MultipartBody.FORM)
        .addFormDataPart(
          "file", "frame.jpg",
          okhttp3.RequestBody.create("image/jpeg".toMediaTypeOrNull(), jpegBytes)
        )
        .build()

      val request = okhttp3.Request.Builder()
        .url("http://192.168.1.138:8080/classify")
        .post(requestBody)
        .build()

      val response = client.newCall(request).execute()
      val result = response.body?.string()

      Log.i(TAG, "🌐 SERVER RESULT: $result")

      result ?: "{}"

    } catch (e: Exception) {
      Log.e(TAG, "❌ ServerClassifier error: ${e.message}")
      "{}"
    }
  }

  @RequiresApi(Build.VERSION_CODES.R)
  private fun processScreenshot(bitmap: Bitmap) {
    CoroutineScope(Dispatchers.IO).launch {
      try {
        Log.i(TAG, "🔍 Classifying screenshot via server…")

        val contentType = classifyViaServer(bitmap)

        Log.i(TAG, "🏷 Content type detected: $contentType")

        eventRepo.addContentTypeEvent(
          ContentTypeEvent(System.currentTimeMillis(), contentType)
        )

      } catch (e: Exception) {
        Log.e(TAG, "❌ Screenshot processing error: ${e.message}")
      }
    }
  }

  private fun showFeedbackOverlay(metrics: SessionMetrics) {
    if (!android.provider.Settings.canDrawOverlays(this)) {
      Log.w(TAG, "Overlay permission not granted, cannot show feedback UI")
      return
    }

    val intent = Intent(this, FeedbackOverlayService::class.java).apply {
      putExtra("sessionMetrics", metrics)
    }

    startService(intent)
  }

  private fun checkAndRunDailyThresholdUpdate() {
    val repo = SessionRepository(this)

    val todayStart = System.currentTimeMillis().let {
      it - (it % (24 * 60 * 60 * 1000))
    }
    val prefs = getSharedPreferences("daily_update", MODE_PRIVATE)

    val lastUpdate = prefs.getLong("last_update", 0)

    // Se l'ultimo update NON è oggi → trigger update
    if (lastUpdate < todayStart) {
      val yesterdaySessions = repo.loadYesterdaySessions()

      if (yesterdaySessions.isNotEmpty()) {
        Log.i(TAG, "📨 Inviando sessioni di ieri al server per aggiornamento soglie…")

        CoroutineScope(Dispatchers.IO).launch {
          val result = updateThresholdsViaServer(yesterdaySessions.toString())
          thresholdRepository.saveThresholds(result)
        }

        prefs.edit() { putLong("last_update", System.currentTimeMillis()) }
      } else {
        Log.i(TAG, "ℹ️ Nessuna sessione ieri → nessun update richiesto")
      }
    }
  }
}
