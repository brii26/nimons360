package com.tit.nimonsapp.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.tit.nimonsapp.MainActivity
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.repository.LocationRepository
import com.tit.nimonsapp.data.repository.SessionRepository
import com.tit.nimonsapp.model.DatabaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

class LocationForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var sessionRepository: SessionRepository
    private lateinit var locationRepository: LocationRepository
    private var isRunning = false

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "nimons_location_channel"
    }

    override fun onCreate() {
        super.onCreate()

        sessionRepository = SessionRepository(this)
        locationRepository = LocationRepository(this)
        locationRepository.initialize()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        try {
            startForeground(NOTIFICATION_ID, buildNotification())
        } catch (e: SecurityException) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (isRunning) return START_STICKY

        val token = sessionRepository.getToken()
        if (token == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        isRunning = true
        locationRepository.startLocationUpdates()

        serviceScope.launch {
            locationRepository.currentLocation.collect { location ->
                if (sessionRepository.isLocationSharingEnabled() && location.latitude != 0.0 && location.longitude != 0.0) {
                    sendPresence(location)
                }
            }
        }

        serviceScope.launch {
            while (true) {
                delay(1000)
                val location = locationRepository.currentLocation.value
                if (sessionRepository.isLocationSharingEnabled() && location.latitude != 0.0 && location.longitude != 0.0) {
                    sendPresence(location)
                }
            }
        }

        serviceScope.launch {
            val db = DatabaseHelper.getInstance(applicationContext)
            while (true) {
                delay(60_000)
                val location = locationRepository.currentLocation.value
                if (sessionRepository.isLocationSharingEnabled() &&
                    location.latitude != 0.0 && location.longitude != 0.0
                ) {
                    db.insertLocationHistory(location.latitude, location.longitude, System.currentTimeMillis())
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        locationRepository.stopLocationUpdates()
        serviceScope.cancel()
    }

    private fun sendPresence(location: com.tit.nimonsapp.data.repository.DeviceLocation) {
        val payload =
            JSONObject().apply {
                put("name", sessionRepository.getCachedFullName() ?: "")
                put("latitude", location.latitude)
                put("longitude", location.longitude)
                put("rotation", location.rotation)
                put("batteryLevel", location.batteryLevel)
                put("isCharging", location.isCharging)
                put("internetStatus", if (location.internetStatus == "wifi") "wifi" else "mobile")
                put("profileImageUrl", sessionRepository.getCachedProfileImageUrl() ?: "")
                put("metadata", JSONObject())
            }
        MainActivity.webSocketRepository.sendLocationUpdate(payload)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification() =
        run {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    "Location Tracking",
                    NotificationManager.IMPORTANCE_LOW,
                )
            manager.createNotificationChannel(channel)

            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setContentTitle("Nimons360")
                .setContentText("Sharing your location...")
                .setSmallIcon(R.drawable.ic_location)
                .setOngoing(true)
                .build()
        }
}
