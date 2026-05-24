package com.tit.nimonsapp.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tit.nimonsapp.data.repository.SessionRepository

class MyFirebaseMessagingService : FirebaseMessagingService() {
    private val sessionRepository by lazy { SessionRepository(this) }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        sessionRepository.saveFcmToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
    }
}
