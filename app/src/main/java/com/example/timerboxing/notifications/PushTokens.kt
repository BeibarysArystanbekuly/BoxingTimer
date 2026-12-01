package com.example.timerboxing.notifications

import android.util.Log
import com.example.timerboxing.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PushTokens {
    private val auth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sync = PushTokenSync(
        currentUserId = { auth.currentUser?.uid },
        fetchToken = { FirebaseMessaging.getInstance().token.await() },
        saveToken = { userId, token ->
            if (BuildConfig.DEBUG) Log.d(TAG, "FCM token: $token")
            FirebaseFirestore.getInstance().collection("users").document(userId)
                .set(mapOf("fcmToken" to token), SetOptions.merge()).await()
            Log.d(TAG, "FCM token saved")
        },
    )
    private val authListener = FirebaseAuth.AuthStateListener { sync() }

    fun start() {
        auth.addAuthStateListener(authListener)
    }

    fun sync(newToken: String? = null) {
        scope.launch {
            try {
                sync.sync(newToken)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Log.w(TAG, "Could not sync FCM token; retry by enabling notifications or signing in again", exception)
            }
        }
    }

    private companion object {
        const val TAG = "PushTokens"
    }
}
