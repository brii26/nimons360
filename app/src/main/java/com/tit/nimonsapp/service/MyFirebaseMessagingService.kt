package com.tit.nimonsapp.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tit.nimonsapp.MainActivity
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.SubscribeNotificationRequestDto
import com.tit.nimonsapp.data.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyFirebaseMessagingService : FirebaseMessagingService() {
    private val sessionRepository by lazy { SessionRepository(this) }

    override fun onCreate() {
        super.onCreate()
        Api.initialize(this)
    }

    companion object {
        private const val CHANNEL_ID = "nimons_messages_channel"
        private const val CHANNEL_NAME = "Messages"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        sessionRepository.saveFcmToken(token)
        if (!sessionRepository.isNotificationsEnabled()) return
        val authToken = sessionRepository.getBearerToken() ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                Api.notification.subscribeNotification(
                    authorization = authToken,
                    request = SubscribeNotificationRequestDto(fcmToken = token),
                )
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        if (!sessionRepository.isNotificationsEnabled()) return

        val title =
            message.notification?.title
                ?: message.data["title"]
                ?: getString(R.string.app_name)
        val body =
            message.notification?.body
                ?: message.data["body"]
                ?: message.data["message"]
                ?: return

        showNotification(title, body)
    }

    private fun showNotification(
        title: String,
        body: String,
    ) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val channel =
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Family messages and greetings"
            }
        manager.createNotificationChannel(channel)

        val intent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
