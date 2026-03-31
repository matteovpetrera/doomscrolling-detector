package com.doomscrollingdetector.app.data.remote

import android.content.ContentValues.TAG
import android.content.Context
import android.os.Build
import android.util.Log
import com.doomscrollingdetector.app.data.model.DoomSessionSummary
import com.doomscrollingdetector.app.data.model.LabeledSession
import com.doomscrollingdetector.app.data.model.UnlabeledSession
import com.doomscrollingdetector.app.domain.AppPhaseManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreUploader(
  private val ctx: Context,
  private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  suspend fun uploadDayPackage(
    dayId: String, // es "20260120"
    unlabeledSessions: List<UnlabeledSession>,
    labeledSessions: List<LabeledSession>,
    thresholdsJson: String?, // come la stai salvando tu
    appPhase: AppPhaseManager.Phase
  ) {
    val uid = FirebaseIdentity.ensureUid()

    // 1) meta (upsert)
    upsertMeta(appPhase)

    // 2) thresholds del giorno
    upsertDailyThresholds(dayId, thresholdsJson)

    // 3) sessions (chunked batch)
    uploadSessionsChunked(uid, dayId, unlabeledSessions, labeledSessions)
  }

  suspend fun upsertMeta(phase: AppPhaseManager.Phase) {
    val uid = FirebaseIdentity.ensureUid()

    val ref = db.collection("users")
      .document(uid)
      .collection("meta")
      .document("profile")

    val payload = mapOf(
      "uid" to uid,
      "updatedAt" to System.currentTimeMillis(),
      "deviceManufacturer" to Build.MANUFACTURER,
      "deviceModel" to Build.MODEL,
      "sdkInt" to Build.VERSION.SDK_INT,
      "phase" to phase.name
    )

    ref.set(payload).await()
  }

  suspend fun upsertDailyThresholds(dayId: String, thresholdsJson: String?) {
    val uid = FirebaseIdentity.ensureUid()

    val ref = db.collection("users")
      .document(uid)
      .collection("days")
      .document(dayId)
      .collection("thresholds")
      .document("current")

    val payload = mapOf(
      "dayId" to dayId,
      "updatedAt" to System.currentTimeMillis(),
      "thresholdsJson" to thresholdsJson
    )

    ref.set(payload).await()
  }

  suspend fun uploadUnlabeledSession(dayId: String, s: UnlabeledSession) {
    val uid = FirebaseIdentity.ensureUid()

    val ref = db.collection("users")
      .document(uid)
      .collection("days")
      .document(dayId)
      .collection("sessions")
      .document(s.sessionId) // ID deterministico => no duplicati

    val payload = mapOf(
      "sessionId" to s.sessionId,
      "timestamp" to s.timestamp,
      "dayId" to dayId,
      "labelType" to "UNLABELED",
      "metrics" to s.metrics.toFirestoreMap()
    )

    ref.set(payload).await()
    Log.i(TAG, "SESSION SAVED ON FIRESTORE")
  }

  suspend fun uploadLabeledSession(dayId: String, s: LabeledSession) {
    val uid = FirebaseIdentity.ensureUid()

    val ref = db.collection("users")
      .document(uid)
      .collection("days")
      .document(dayId)
      .collection("sessions")
      .document(s.sessionId)

    val payload = mapOf(
      "sessionId" to s.sessionId,
      "timestamp" to s.timestamp,
      "dayId" to dayId,
      "labelType" to "LABELED",
      "userLabelDoom" to s.userLabelDoom,
      "userEstimatedMinutes" to s.userEstimatedMinutes,
      "metrics" to s.metrics.toFirestoreMap()
    )

    ref.set(payload).await()
    Log.i(TAG, "SESSION SAVED ON FIRESTORE")
  }
  suspend fun uploadDoomSession(dayId: String, s: DoomSessionSummary) {
    val uid = FirebaseIdentity.ensureUid()

    val ref = db.collection("users")
      .document(uid)
      .collection("days")
      .document(dayId)
      .collection("sessions_doom")
      .document(s.sessionId)

    val payload = mapOf(
      "sessionId" to s.sessionId,
      "timestamp" to s.timestamp,
      "triggeredSignals" to s.triggeredSignals,
      "watchTimes" to s.watchTimes,
      "metrics" to s.metrics.toFirestoreMap()
    )

    ref.set(payload).await()
  }
  private suspend fun uploadSessionsChunked(
    uid: String,
    dayId: String,
    unlabeled: List<UnlabeledSession>,
    labeled: List<LabeledSession>
  ) {
    // trasformiamo tutto in “documenti da scrivere”
    data class Doc(val id: String, val data: Map<String, Any>)

    val docs = mutableListOf<Doc>()

    for (s in unlabeled) {
      docs += Doc(
        id = s.sessionId,
        data = mapOf(
          "sessionId" to s.sessionId,
          "timestamp" to s.timestamp,
          "dayId" to dayId,
          "labelType" to "UNLABELED",
          "metrics" to s.metrics.toFirestoreMap()
        )
      )
    }

    for (s in labeled) {
      docs += Doc(
        id = s.sessionId,
        data = mapOf(
          "sessionId" to s.sessionId,
          "timestamp" to s.timestamp,
          "dayId" to dayId,
          "labelType" to "LABELED",
          "userLabelDoom" to s.userLabelDoom,
          "userEstimatedMinutes" to s.userEstimatedMinutes,
          "metrics" to s.metrics.toFirestoreMap()
        )
      )
    }

    // batch max 500 operazioni
    val chunks = docs.chunked(450) // margine di sicurezza
    for (chunk in chunks) {
      val batch = db.batch()
      for (d in chunk) {
        val ref = db.collection("users")
          .document(uid)
          .collection("days")
          .document(dayId)
          .collection("sessions")
          .document(d.id)

        batch.set(ref, d.data)
      }
      batch.commit().await()
    }
  }
}
