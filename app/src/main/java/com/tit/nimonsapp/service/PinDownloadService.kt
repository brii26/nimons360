package com.tit.nimonsapp.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.customizepin.PinDownloadTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class PinDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient()

    companion object {
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "nimons_pin_download_channel"
        const val EXTRA_PIN_ID = "pin_id"
        const val EXTRA_PIN_URL = "pin_url"

        fun start(
            context: Context,
            pinId: String,
            pinUrl: String,
        ) {
            val intent =
                Intent(context, PinDownloadService::class.java).apply {
                    putExtra(EXTRA_PIN_ID, pinId)
                    putExtra(EXTRA_PIN_URL, pinUrl)
                }
            androidx.core.content.ContextCompat
                .startForegroundService(context, intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification("", false), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val pinId =
            intent?.getStringExtra(EXTRA_PIN_ID) ?: run {
                stopSelf()
                return START_NOT_STICKY
            }
        val pinUrl =
            intent.getStringExtra(EXTRA_PIN_URL) ?: run {
                stopSelf()
                return START_NOT_STICKY
            }

        scope.launch {
            updateNotification(pinId, inProgress = true)
            runCatching {
                val request = Request.Builder().url(pinUrl).build()
                httpClient.newCall(request).execute().use { it.body?.bytes() }
            }.onSuccess {
                PinDownloadTracker.markDownloaded(this@PinDownloadService, pinId)
            }
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(
        pinId: String,
        inProgress: Boolean,
    ) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(pinId, inProgress))
    }

    private fun buildNotification(
        pinId: String,
        inProgress: Boolean,
    ) = NotificationCompat
        .Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_star)
        .setContentTitle(if (inProgress) "Downloading $pinId pin…" else "Preparing pin")
        .setProgress(100, if (inProgress) 0 else 100, inProgress)
        .setOngoing(inProgress)
        .setSilent(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .build()

    private fun createChannel() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Pin Download", NotificationManager.IMPORTANCE_LOW),
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
