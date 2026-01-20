package com.example.doomscrollingdetector.data.remote

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

object FirebaseIdentity {
  private val auth by lazy { FirebaseAuth.getInstance() }

  suspend fun ensureUid(): String {
    auth.currentUser?.let { return it.uid }
    val res = auth.signInAnonymously().await()
    return res.user?.uid ?: error("Anonymous sign-in returned null user")
  }
}