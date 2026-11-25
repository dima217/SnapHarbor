package com.example.snapharbor

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.data.ScreenshotUploader
import com.example.snapharbor.network.nsd.ServerDiscovery

class ScreenshotService : Service() {

    private var detector: LegacyScreenshotDetector? = null

    private var uploader: ScreenshotUploader? = null

    private val serverDiscover: ServerDiscovery? = null

    companion object {
        const val CHANNEL_ID = "screenshot_relay"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "START"
        const val ACTION_STOP = "STOP"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_STOP -> {
                stopMonitoring()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val notification = NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setContentTitle("Screenshot Relay")
            .setContentText("Мониторинг новых изображений активен")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()

        val foregroundType =
            if (Build.VERSION.SDK_INT >= 34) {
                android.content.pm.ServiceInfo
                    .FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            foregroundType
        )

        if (detector == null) {

            val server = ServerConfig.getServer(this)

            if (server == null) {
                Log.e("ScreenshotRelay", "Компьютер не выбран")
                stopSelf()
                return START_NOT_STICKY
            }

            uploader = ScreenshotUploader(this, server)

            detector = LegacyScreenshotDetector(this) { uri ->

                Log.i("ScreenshotRelay", "Обнаружен скриншот: $uri")

                uploader?.upload(uri)
            }

            detector?.start()
        }

        return START_STICKY
    }

    private fun stopMonitoring() {
        detector?.stop()
        detector = null

        ServiceCompat.stopForeground(
            this,
            ServiceCompat.STOP_FOREGROUND_REMOVE
        )
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screenshot Relay",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}