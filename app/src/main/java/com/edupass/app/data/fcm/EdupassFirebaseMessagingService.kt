package com.edupass.app.data.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.edupass.app.MainActivity
import com.edupass.app.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.concurrent.atomic.AtomicInteger

/**
 * Handles Firebase Cloud Messaging events:
 * - [onNewToken]: forwards the refreshed token to [FcmTokenManager]
 * - [onMessageReceived]: displays a notification when the app is in the foreground
 *
 * Background messages (app in background / process not running) are handled
 * automatically by the FCM SDK when the message contains a `notification`
 * payload, which is what the backend sends.
 */
class EdupassFirebaseMessagingService : FirebaseMessagingService() {

    private val TAG = "EdupassFcmService"

    companion object {
        private val notificationRequestCode = AtomicInteger(1000)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "onNewToken: FCM token refreshed")
        // Forward to the token manager so it can be retained/registered
        FcmTokenManager.get(this).onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val notification = message.notification
        if (notification == null) {
            Log.d(TAG, "onMessageReceived: no notification payload, ignoring")
            return
        }

        val title = notification.title ?: "EduPass"
        val body = notification.body ?: ""

        Log.d(TAG, "onMessageReceived: displaying foreground notification")

        val channelId = getStringResource(
            R.string.edupass_notification_channel_id,
            default = "edupass_default"
        )
        ensureNotificationChannel(channelId)

        // Read FCM data payload for click action destination
        val clickAction = message.data["click_action"]
        val eventType = message.data["event_type"]
        val requestId = message.data["request_id"]

        // Tap opens the app; MainActivity inspects the intent and navigates to the target screen.
        val notifId = notificationId()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("from_notification", true)
            clickAction?.let { putExtra("click_action", it) }
            eventType?.let { putExtra("event_type", it) }
            requestId?.let { putExtra("request_id", it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NotificationManagerCompat.from(this).notify(
            notifId,
            NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .build()
        )
    }

    /**
     * Creates the default notification channel on Android 8+. On older versions
     * this is a no-op.
     */
    private fun ensureNotificationChannel(channelId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(channelId) != null) {
            return
        }

        val name = getStringResource(
            R.string.edupass_notification_channel_name,
            default = "EduPass Notifications"
        )
        val description = getStringResource(
            R.string.edupass_notification_channel_description,
            default = "EduPass push notifications for permission requests and updates"
        )

        val channel = NotificationChannel(channelId, name, NotificationManager.IMPORTANCE_HIGH).apply {
            this.description = description
            enableLights(true)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun notificationId(): Int {
        // Unique monotonically increasing ID so concurrent notifications never overwrite each other.
        return notificationRequestCode.incrementAndGet() and 0x7FFFFFFF
    }

    private fun getStringResource(resId: Int, default: String): String {
        return try {
            getString(resId)
        } catch (_: Exception) {
            default
        }
    }
}
