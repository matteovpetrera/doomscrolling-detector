package com.example.doomscrollingdetector.services

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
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
import kotlin.math.abs
import androidx.core.content.edit
import com.example.doomscrollingdetector.data.model.UnlabeledSession
import com.example.doomscrollingdetector.domain.AppPhaseManager
import com.example.doomscrollingdetector.domain.DoomDetector
import com.example.doomscrollingdetector.domain.DoomLevel
import com.example.doomscrollingdetector.utils.classifyViaServer
import com.example.doomscrollingdetector.utils.generateThresholdsViaServer
import com.google.gson.Gson
import java.util.UUID
import com.example.doomscrollingdetector.data.model.DoomSessionSummary
import com.example.doomscrollingdetector.data.model.LabeledSession
import com.example.doomscrollingdetector.data.remote.FirestoreUploader
import com.example.doomscrollingdetector.data.repository.InsightsRepository
import com.example.doomscrollingdetector.domain.TikTokUsageEventsPoller
import com.example.doomscrollingdetector.ui.components.DoomOverlayService
import com.example.doomscrollingdetector.utils.dayIdRomeFromEpochMs
import com.example.logtest.utils.computeFallbackThresholdsFromDataset
import com.example.logtest.utils.parseAndValidateThresholdsOrThrow


class TikTokEventCaptureService : AccessibilityService() {

  private val TAG = "TikTokEventCapture"

  private val handler = Handler(Looper.getMainLooper())
  private val eventRepo = EventRepository()

  // ----------------------------
  // MANAGER DELLA FASE DELL'APP
  // ----------------------------
  private lateinit var phaseManager: AppPhaseManager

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

  // ----------------------------
  // Detection variables
  // ----------------------------
  private var realtimeJob: Job? = null
  private var lastAlertTs = 0L
  private val REALTIME_INTERVAL_MS = 30_000L
  private val ALERT_COOLDOWN_MS = 5 * 60_000L

  //SCOPE
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  // ----------------------------
  // USAGE EVENTS POLLING variables
  // ----------------------------
  private var usagePoller: TikTokUsageEventsPoller? = null
  private var sessionEndTsOverride: Long? = null
  private val tabPrefs by lazy { getSharedPreferences("tiktok_state", MODE_PRIVATE) }
  private fun getLastTab(): String =
    tabPrefs.getString("last_tab", "unknown") ?: "unknown"
  private fun setLastTab(value: String) {
    tabPrefs.edit() { putString("last_tab", value) }
  }
  private fun isHomeTab(): Boolean = getLastTab() == "home" || getLastTab() == "unknown"
  private var isTikTokForeground = false


  @RequiresApi(Build.VERSION_CODES.O)
  override fun onServiceConnected() {
    super.onServiceConnected()

    labelingScheduler = LabelingScheduler(this)
    sessionRepository = SessionRepository(this)
    thresholdRepository = ThresholdRepository(this)
    phaseManager = AppPhaseManager(this)

    usagePoller = TikTokUsageEventsPoller(
      ctx = this,
      scope = serviceScope,
      onTikTokForeground = { ts ->
        isTikTokForeground = true
        maybeStartSession(ts)   // <-- start solo se last_tab == home
      },
      onTikTokBackground = { ts ->
        isTikTokForeground = false
        if (isSessionActive) {
          sessionEndTsOverride = ts
          endScrollSession()
        }
      }
    ).also { it.start() }

    Log.i(TAG, "Service connected ✅")
    Log.i(TAG, "Current phase: ${phaseManager.currentPhase()}")
  }

  override fun onDestroy() {
    usagePoller?.stop()
    serviceScope.cancel()
    super.onDestroy()
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private fun maybeStartSession(ts: Long) {
    // start SOLO se tab = home
    if (!isHomeTab()) return
    if (isSessionActive) return

    isSessionActive = true
    sessionStartTime = ts
    lastScrollTime = ts
    sessionEndTsOverride = null

    Log.i(TAG, "🚀 SESSION START (foreground + last_tab=home)")

    val phase = phaseManager.currentPhase()
    if (phase == AppPhaseManager.Phase.DETECTION) {
      startRealtimeDetection()
      ensureInitialThresholdsComputedIfNeeded()
      checkAndRunDailyThresholdUpdate()
    }

    checkAndRunDailyFirestoreSync()
  }


  @RequiresApi(Build.VERSION_CODES.O)
  private fun onTikTokOpened(ts: Long) {
    // se già in sessione, ignora
    if (isSessionActive) return

    isSessionActive = true
    sessionStartTime = ts
    lastScrollTime = ts
    sessionEndTsOverride = null

    Log.i(TAG, "🚀 TikTok SESSION START (foreground)")

    val phase = phaseManager.currentPhase()
    if (phase == AppPhaseManager.Phase.DETECTION) {
      startRealtimeDetection()
      ensureInitialThresholdsComputedIfNeeded()
      checkAndRunDailyThresholdUpdate()
    }

    //TODO rimuovere commento per production -> in fase testing non necessario fare chiamate a LLM per non consumare credito
    //startScreenshotRoutine()

    checkAndRunDailyFirestoreSync()
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private fun onTikTokClosed(ts: Long) {
    if (!isSessionActive) return

    Log.i(TAG, "🛑 TikTok SESSION END (background)")
    sessionEndTsOverride = ts
    endScrollSession()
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
  @RequiresApi(Build.VERSION_CODES.O)
  private fun handleClickEvent(event: AccessibilityEvent, timestamp: Long) {
    val textJoined = (event.text ?: emptyList()).joinToString(" ").lowercase()
    // Se riconosco una tab, salvo in prefs
    when {
      textJoined.contains("home") -> {
        setLastTab("home")
        Log.i(TAG, "📍 last_tab=home")
        // se TikTok è foreground e NON ho sessione, posso partire subito
        Log.i(TAG, "is tiktok opened?: ${isTikTokForeground}")
        if (isTikTokForeground) maybeStartSession(timestamp)
      }
      textJoined.contains("inbox") -> {
        setLastTab("inbox")
        Log.i(TAG, "📍 last_tab=inbox")
        // se ero in sessione (home) e passo a inbox -> chiudi
        if (isSessionActive) {
          sessionEndTsOverride = timestamp
          endScrollSession()
          return
        }
      }
      // altre tab
      textJoined.contains("profile") -> {
        setLastTab("profile")
        if (isSessionActive) {
          sessionEndTsOverride = timestamp
          endScrollSession()
          return
        }
      }
    }
    if (!isSessionActive) return
    if (!isHomeTab()) return

    val viewId = try {
      event.source?.viewIdResourceName ?: "unknown"
    } catch (_: Throwable) {
      "no-source"
    }

    val diff = timestamp - lastClickTime

    if (diff in 50..DOUBLE_TAP_THRESHOLD_MS) {
      Log.i(TAG, "Detected DOUBLE TAP (LIKE)")
      eventRepo.addInteractionEvent(InteractionEvent(timestamp, InteractionType.LIKE))
    }else if (!viewId.contains("mk", ignoreCase = true) && !viewId.contains("long_press_layout", ignoreCase = true)){
      Log.i(TAG, "General Video Interaction on: $viewId")
      eventRepo.addInteractionEvent(InteractionEvent(timestamp, InteractionType.GENERAL))
    }

    lastClickTime = timestamp

  }

  // ----------------------------
  // SCROLL EVENT HANDLER
  // ----------------------------
  @RequiresApi(Build.VERSION_CODES.R)
  private fun handleScrollEvent(event: AccessibilityEvent, timestamp: Long) {

    if (!isSessionActive) return
    if (!isHomeTab()) return

    val dx = event.scrollX
    val dy = event.scrollY

    if (abs(dy) <= MIN_SCROLL_DELTA || abs(dy) <= abs(dx)) return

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
  @RequiresApi(Build.VERSION_CODES.O)
  private fun endScrollSession() {
    isSessionActive = false
    stopScreenshotRoutine()
    stopRealtimeDetection()

    val sessionEnd = sessionEndTsOverride ?: System.currentTimeMillis()
    val sessionStart = sessionStartTime

    Log.i(TAG, "🛑 Scroll SESSION END")

    val scrollEvents = eventRepo.getScrollEvents()
    val interactionEvents = eventRepo.getInteractionEvents()
    var isSessionLabeled = false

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

    //Feedback utente in fase di warmup
    val phase = phaseManager.currentPhase()
    if (phase == AppPhaseManager.Phase.WARMUP) {
      labelingScheduler.onSessionFinished()
      if (labelingScheduler.shouldAskLabel()) {
        showFeedbackOverlay(metrics)
        labelingScheduler.onLabelAsked()
        isSessionLabeled = true
      }
    }

    //salvo la session unlabeled - OGNI FASE
    if(!isSessionLabeled) {
      val sessionId = UUID.randomUUID().toString()
      val tsNow = System.currentTimeMillis()
      val unlabeled = UnlabeledSession(
        sessionId = sessionId,
        timestamp = tsNow,
        metrics = metrics
      )
      sessionRepository.saveSessionGeneric(unlabeled)

      serviceScope.launch {
        val dayId = dayIdRomeFromEpochMs(System.currentTimeMillis())
        val uploader = FirestoreUploader(this@TikTokEventCaptureService)

        //session
        uploader.uploadUnlabeledSession(dayId, unlabeled)
      }
    }

    eventRepo.clear()
    sessionEndRunnable = null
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

  private fun showDoomOverlay(metrics: SessionMetrics, triggeredSignals: List<String>) {
    if (!android.provider.Settings.canDrawOverlays(this)) {
      Log.w(TAG, "Overlay permission not granted, cannot show doom overlay UI")
      return
    }

    val minutes = ((System.currentTimeMillis() - sessionStartTime) / 60000f).toInt().coerceAtLeast(1)

    val intent = Intent(this, DoomOverlayService::class.java).apply {
      putExtra("minutesScrolled", minutes)
      putStringArrayListExtra("triggeredSignals", ArrayList(triggeredSignals))
      // se ti serve anche metrics:
      putExtra("sessionMetrics", metrics)
    }

    startService(intent)
  }


  @RequiresApi(Build.VERSION_CODES.O)
  private fun checkAndRunDailyThresholdUpdate() {
    if (phaseManager.currentPhase() != AppPhaseManager.Phase.DETECTION) return

    val todayStart = System.currentTimeMillis().let { it - (it % (24 * 60 * 60 * 1000)) }
    val prefs = getSharedPreferences("daily_update", MODE_PRIVATE)
    val lastUpdate = prefs.getLong("last_update", 0)

    if (lastUpdate < todayStart) {

      val yesterdayJson = sessionRepository.getYesterdayGenericSessionsAsJson()

      // quick check per non mandare roba vuota
      if (yesterdayJson.contains("\"sessions\":[]")) {
        Log.i(TAG, "ℹ️ Nessuna sessione ieri → nessun update richiesto")
        prefs.edit { putLong("last_update", System.currentTimeMillis()) } // evita loop
        return
      }

      Log.i(TAG, "📨 Inviando sessioni (generic) di ieri per update soglie…")

      CoroutineScope(Dispatchers.IO).launch {
        val result = updateThresholdsViaServer(yesterdayJson)
        thresholdRepository.saveThresholds(result)
        prefs.edit { putLong("last_update", System.currentTimeMillis()) }
        checkAndRunDailyFirestoreSync()
      }
    }
  }


  @RequiresApi(Build.VERSION_CODES.O)
  private fun ensureInitialThresholdsComputedIfNeeded() {
    val prefs = getSharedPreferences("thresholds_bootstrap", MODE_PRIVATE)
    val done = prefs.getBoolean("initial_done", false)
    if (done) return

    val dataset: List<LabeledSession> = sessionRepository.loadAllSessions() // labeled sessions
    if (dataset.isEmpty()) {
      Log.w(TAG, "⚠️ Warmup ended but no labeled dataset found. Skipping compute.")
      return
    }

    val bodyJson = Gson().toJson(mapOf("sessions" to dataset))

    CoroutineScope(Dispatchers.IO).launch {
      val thresholdsJsonToSave: String = try {
        // 1) Prova server (con timeout - 15s)
        val serverJson = withTimeout(15_000L) {
          generateThresholdsViaServer(bodyJson) // /thresholds/compute
        }

        // 2) Parse + validate -> Thresholds -> JSON string
        val thresholds = parseAndValidateThresholdsOrThrow(serverJson)
        Gson().toJson(thresholds)

      } catch (t: Throwable) {
        Log.w(
          TAG,
          "⚠️ Thresholds from server failed (${t.javaClass.simpleName}): ${t.message}. Using fallback averages."
        )

        // 3) Fallback locale: medie aritmetiche dai dati che avresti inviato al server
        val fallback = computeFallbackThresholdsFromDataset(dataset)
        Gson().toJson(fallback)
      }

      // 4) Salva sempre una stringa JSON valida
      thresholdRepository.saveThresholds(thresholdsJsonToSave)
      //salvo thresholds in remoto
      serviceScope.launch {
        val dayId = dayIdRomeFromEpochMs(System.currentTimeMillis())
        val uploader = FirestoreUploader(this@TikTokEventCaptureService)

        //thresholds
        uploader.upsertDailyThresholds(dayId, thresholdsJsonToSave)
      }

      prefs.edit() { putBoolean("initial_done", true) }
      Log.i(TAG, "✅ Initial thresholds computed (server or fallback) and saved")
    }
  }

  // ----------------------------
  // DETECTION
  // ----------------------------
  private fun startRealtimeDetection() {
    if (phaseManager.currentPhase() != AppPhaseManager.Phase.DETECTION) return
    if (thresholdRepository.loadThresholdsObj() == null) {
      Log.w(TAG, "⚠️ No thresholds yet → realtime detection skipped")
      return
    }

    realtimeJob?.cancel()
    realtimeJob = CoroutineScope(Dispatchers.IO).launch {
      while (isSessionActive) {
        delay(REALTIME_INTERVAL_MS)
        runRealtimeCheck()
      }
    }
  }

  private fun stopRealtimeDetection() {
    realtimeJob?.cancel()
    realtimeJob = null
  }

  @SuppressLint("MissingPermission")
  private fun runRealtimeCheck() {
    val now = System.currentTimeMillis()

    val thresholds = thresholdRepository.loadThresholdsObj() ?: return

    val metricsSoFar = MetricsAggregator.aggregate(
      scrollEvents = eventRepo.getScrollEvents(),
      interactions = eventRepo.getInteractionEvents(),
      sessionStart = sessionStartTime,
      sessionEnd = now,
      videoWatchTimes = eventRepo.getWatchTimes(),
      contentTypes = eventRepo.getContentTypeEvents()
    )

    val decision = DoomDetector.evaluateSession(metricsSoFar, thresholds)

    // gate anti-spam
    val canAlert = (now - lastAlertTs) > ALERT_COOLDOWN_MS

    if (decision.level == DoomLevel.DOOM && canAlert) {
      lastAlertTs = now
      Log.i(TAG, "🚨 REALTIME DOOM detected: ${decision.triggeredSignals}")

      // salva snapshot per Insights
      val repo = InsightsRepository(this)

      val watchTimes = eventRepo.getWatchTimes()

      repo.saveDoomSession(
        DoomSessionSummary(
          timestamp = now,
          metrics = metricsSoFar,
          triggeredSignals = decision.triggeredSignals,
          watchTimes = watchTimes,
          samplePeriodMs = REALTIME_INTERVAL_MS
        )
      )

      //NOTIFICA RISCHIO ALTO
      val notifService = NotificationsServiceProvider.get(this)
      serviceScope.launch {
        notifService.notifyRiskHigh()
      }

      // TODO: mostra overlay/notifica
      showDoomOverlay(metricsSoFar, decision.triggeredSignals)
    } else if (decision.level == DoomLevel.WARNING) {
      Log.i(TAG, "⚠️ REALTIME warning (time exceeded, no secondary triggers)")
      // opzionale: soft warning (ma NON ogni 30s)
    }
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private fun checkAndRunDailyFirestoreSync() {
    val prefs = getSharedPreferences("daily_firestore_sync", MODE_PRIVATE)

    val now = System.currentTimeMillis()
    val todayId = dayIdRomeFromEpochMs(now)

    val lastSyncedDay = prefs.getString("last_synced_day", null)
    if (lastSyncedDay == todayId) {
      // già fatto oggi
      return
    }

    // calcola dayId di ieri
    val yesterdayMs = now - 24L * 60L * 60L * 1000L
    val yesterdayId = dayIdRomeFromEpochMs(yesterdayMs)

    serviceScope.launch {
      try {
        val uploader = FirestoreUploader(this@TikTokEventCaptureService)

        // 1) carica le sessioni di ieri (da storage locale)
        val unlabeledYesterday = sessionRepository.loadYesterdayGenericSessions()
        val labeledYesterday = sessionRepository.loadYesterdaySessions()

        // 2) thresholds correnti
        val thresholdsJson = thresholdRepository.loadThresholds()

        // 3) upload pacchetto di ieri
        if(unlabeledYesterday.isNotEmpty() || labeledYesterday.isNotEmpty() || !thresholdsJson.isNullOrEmpty()){
          uploader.uploadDayPackage(
            dayId = yesterdayId,
            unlabeledSessions = unlabeledYesterday,
            labeledSessions = labeledYesterday,
            thresholdsJson = thresholdsJson,
            appPhase = phaseManager.currentPhase()
          )
          //segno il sync
          prefs.edit() { putString("last_synced_day", todayId) }
        }
      } catch (t: Throwable) {
        Log.w(TAG, "⚠️ Daily Firestore sync failed: ${t.message}")
      }
    }
  }

}
