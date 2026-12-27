package com.example.notifications

import android.util.Log
import com.example.auth.extractNormalizedUserId
import com.example.data.ScholarlyRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SchoolMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) return

        serviceScope.launch {
            try {
                FirebaseMessaging.getInstance().subscribeToTopic(NotificationHelper.STAFF_FCM_TOPIC)
            } catch (e: Exception) {
                Log.w(TAG, "Topic subscribe on token refresh skipped: ${e.message}")
            }

            val currentUser = Firebase.auth.currentUser ?: return@launch
            val normalizedUserId = extractNormalizedUserId(currentUser.email.orEmpty())
            if (normalizedUserId.isEmpty()) return@launch

            try {
                val repo = ScholarlyRepository(applicationContext)
                repo.registerFcmToken(normalizedUserId, cleanToken)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to persist refreshed FCM token: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "Govt Urdu HSS"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "New Notice Board alert posted."
        val noticeId = remoteMessage.data["noticeId"].orEmpty()
        val key = remoteMessage.messageId ?: "${title}_${System.currentTimeMillis()}"

        NotificationHelper.showLocalNotification(
            context = applicationContext,
            notificationKey = key,
            title = title,
            body = body,
            noticeId = noticeId,
        )
    }

    companion object {
        private const val TAG = "SchoolMessagingService"
    }
}
