package com.example.snapharbor

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.os.Build
import android.util.Log

class LegacyScreenshotDetector(
    private val context: Context,
    private val onScreenshotDetected: (Uri) -> Unit
) {

    private val collection =
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    private val thread =
        HandlerThread("ScreenshotObserver").apply {
            start()
        }

    private val handler = Handler(thread.looper)

    private val seenIds = mutableSetOf<Long>()

    private val observer = object : ContentObserver(handler) {

        override fun onChange(
            selfChange: Boolean,
            uri: Uri?
        ) {
            super.onChange(selfChange, uri)

            handler.removeCallbacks(scanRunnable)
            handler.postDelayed(scanRunnable, 300)
        }
    }

    private val scanRunnable = Runnable {
        scanRecentImages()
    }

    fun start() {
        context.contentResolver.registerContentObserver(
            collection,
            true,
            observer
        )

        // Проверяем недавние записи при запуске.
        handler.post(scanRunnable)

        Log.i("ScreenshotDetector", "Observer started")
    }

    fun stop() {
        context.contentResolver.unregisterContentObserver(observer)

        handler.removeCallbacksAndMessages(null)
        thread.quitSafely()

        Log.i("ScreenshotDetector", "Observer stopped")
    }

    private fun scanRecentImages() {

        val nowSeconds = System.currentTimeMillis() / 1000

        val projection = mutableListOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )

        if (Build.VERSION.SDK_INT >= 29) {
            projection.add(
                MediaStore.Images.Media.RELATIVE_PATH
            )
        } else {
            projection.add(
                MediaStore.Images.Media.DATA
            )
        }

        val cursor = context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            "${MediaStore.Images.Media.DATE_ADDED} >= ?",
            arrayOf((nowSeconds - 5).toString()),
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )

        cursor?.use { c ->

            val idIndex = c.getColumnIndexOrThrow(
                MediaStore.Images.Media._ID
            )

            val nameIndex = c.getColumnIndexOrThrow(
                MediaStore.Images.Media.DISPLAY_NAME
            )

            val dateIndex = c.getColumnIndexOrThrow(
                MediaStore.Images.Media.DATE_ADDED
            )

            val pathColumn =
                if (Build.VERSION.SDK_INT >= 29) {
                    MediaStore.Images.Media.RELATIVE_PATH
                } else {
                    MediaStore.Images.Media.DATA
                }

            val pathIndex = c.getColumnIndex(pathColumn)

            while (c.moveToNext()) {

                val id = c.getLong(idIndex)

                if (id in seenIds) continue

                val name = c.getString(nameIndex) ?: ""
                val date = c.getLong(dateIndex)

                val path =
                    if (pathIndex >= 0) {
                        c.getString(pathIndex) ?: ""
                    } else {
                        ""
                    }

                val age = nowSeconds - date

                if (age !in 0..5) continue

                val searchable =
                    "$name $path".lowercase()

                val isScreenshot =
                    listOf(
                        "screenshot",
                        "screen_shot",
                        "screencap",
                        "screen_capture",
                        "/screenshots/"
                    ).any { searchable.contains(it) }

                if (!isScreenshot) continue

                seenIds.add(id)

                val imageUri = ContentUris.withAppendedId(
                    collection,
                    id
                )

                Log.i(
                    "ScreenshotDetector",
                    "Detected: $imageUri"
                )

                onScreenshotDetected(imageUri)
            }
        }
    }
}
