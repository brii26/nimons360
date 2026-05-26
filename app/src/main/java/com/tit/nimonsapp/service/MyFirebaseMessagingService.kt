package com.tit.nimonsapp.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.SubscribeNotificationRequestDto
import com.tit.nimonsapp.data.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyFirebaseMessagingService : FirebaseMessagingService() {
    private val sessionRepository by lazy { SessionRepository(this) }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        sessionRepository.saveFcmToken(token)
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
    }
}