package com.example.snapharbor.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.file_intelligence.FileAnalyzer
import com.example.snapharbor.data.observer.LegacyScreenshotDetector
import com.example.snapharbor.R
import com.example.snapharbor.activities.MainActivity
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.events.EventLogger
import com.example.snapharbor.events.handler.FileEventHandler
import com.example.snapharbor.events.mapper.EventMapperRegistry
import com.example.snapharbor.events.mapper.FileSentEventMapper
import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.network.data.UploadManager
import com.example.snapharbor.sql.provider.DatabaseProvider
import com.example.snapharbor.sql.repository.EventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ScreenshotService : Service() {
    private var detector: LegacyScreenshotDetector? = null
    private var uploadManager: UploadManager? = null

    private lateinit var fileEventHandler: FileEventHandler
    private lateinit var eventLogger: EventLogger

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )

    companion object {
        const val CHANNEL_ID = "screenshot_relay"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "START"
        const val ACTION_STOP = "STOP"
        const val ACTION_DISCONNECT = "DISCONNECT"

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val eventRepository = EventRepository(
            DatabaseProvider
                .getDatabase(this)
                .eventDao()
        )

        val eventMapper = EventMapperRegistry(mappers = listOf(FileSentEventMapper()))

        fileEventHandler = FileEventHandler(FileAnalyzer(this))
        eventLogger = EventLogger(eventRepository, eventMapper)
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

            ACTION_DISCONNECT -> {
                stopMonitoring()
                ServerConfig.clearCurrentServer(this)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val openUi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(openUi)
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
            val server = ServerConfig.getCurrentServer(this)

            if (server == null) {
                Log.e("ScreenshotRelay", "Компьютер не выбран")
                stopSelf()
                return START_NOT_STICKY
            }

            val manager = UploadManager.from(this, server)
            uploadManager = manager

            detector = LegacyScreenshotDetector(this) { uri ->
                serviceScope.launch {
                    try {
                        val appEvent = fileEventHandler.handle(uri)
                        try {
                            eventLogger.persist(appEvent)
                            Log.i("ScreenshotRelay", "Лог успешно записан")
                        } catch (e: Exception) {
                            Log.i("ScreenshotRelay", "Ошибка записи лога", e)
                        }

                        if (appEvent is FileSentEvent) {
                            manager.upload(appEvent)
                        }
                    } catch (e: Exception) {
                        Log.i("ScreenshotRelay", "Ошибка обработки файла", e)
                    }
                }

                Log.i("ScreenshotRelay", "Обнаружен скриншот: $uri")
            }

            detector?.start()
        }

        isRunning = detector != null
        if (!isRunning) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    private fun stopMonitoring() {
        detector?.stop()
        detector = null
        uploadManager = null
        isRunning = false

        ServiceCompat.stopForeground(
            this,
            ServiceCompat.STOP_FOREGROUND_REMOVE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_title),
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
