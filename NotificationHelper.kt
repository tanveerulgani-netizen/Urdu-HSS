package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ScholarlyRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object NotificationHelper {
    const val CHANNEL_ID = "govt_urdu_hss_notices"
    const val REMINDERS_CHANNEL_ID = "govt_urdu_hss_reminders"
    const val STAFF_FCM_TOPIC = "all_staff"
    private const val TAG = "SchoolNotifications"
    const val EXTRA_NOTICE_ID = "extra_notice_id"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(REMINDERS_CHANNEL_ID) == null) {
                val reminderChannel = NotificationChannel(
                    REMINDERS_CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(reminderChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showLocalNotification(
        context: Context,
        notificationKey: String,
        title: String,
        body: String,
        noticeId: String = "",
        channelId: String = CHANNEL_ID,
    ): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!hasNotificationPermission(appContext)) {
            Log.d(TAG, "Notification permission not granted; skipping banner for '$title'.")
            return false
        }
        val cleanTitle = title.trim().ifBlank { appContext.getString(R.string.app_name) }
        val cleanBody = body.trim().ifBlank { "New update posted on the Notice Board." }
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (noticeId.isNotBlank()) {
                putExtra(EXTRA_NOTICE_ID, noticeId)
            }
        }
        val requestCode = notificationKey.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_notification_notice)
            .setContentTitle(cleanTitle)
            .setContentText(cleanBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (channelId == REMINDERS_CHANNEL_ID) NotificationCompat.CATEGORY_REMINDER
                else NotificationCompat.CATEGORY_MESSAGE
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(requestCode, notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Unable to show notification: ${se.message}")
            false
        }
    }

    /**
     * Fetches the device FCM token, saves/refreshes it in `teacher_profiles/{lowercasedUserId}.fcmTokens`,
     * and subscribes to the `all_staff` topic where Google Play Services / FCM is available.
     */
    suspend fun registerDeviceForFcm(
        context: Context,
        repository: ScholarlyRepository,
        normalizedUserId: String,
    ): FcmRegistrationResult {
        ensureNotificationChannel(context.applicationContext)
        var tokenSaved = false
        var topicSubscribed = false
        var tokenValue = ""

        val messaging = try {
            FirebaseMessaging.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseMessaging unavailable on this device: ${e.message}")
            return FcmRegistrationResult(
                tokenSaved = false,
                topicSubscribed = false,
                errorMessage = e.localizedMessage,
            )
        }

        try {
            tokenValue = messaging.token.await().trim()
            if (tokenValue.isNotEmpty() && normalizedUserId.isNotBlank()) {
                repository.registerFcmToken(normalizedUserId, tokenValue)
                    .onSuccess { tokenSaved = true }
                    .onFailure { err -> Log.w(TAG, "FCM token save failed: ${err.message}") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch FCM token: ${e.message}")
        }

        try {
            messaging.subscribeToTopic(STAFF_FCM_TOPIC).await()
            topicSubscribed = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to subscribe to topic '$STAFF_FCM_TOPIC': ${e.message}")
        }

        return FcmRegistrationResult(
            tokenSaved = tokenSaved,
            topicSubscribed = topicSubscribed,
            tokenPreview = if (tokenValue.length > 10) "${tokenValue.take(8)}…" else tokenValue,
        )
    }
}

data class FcmRegistrationResult(
    val tokenSaved: Boolean,
    val topicSubscribed: Boolean,
    val tokenPreview: String = "",
    val errorMessage: String? = null,
)
