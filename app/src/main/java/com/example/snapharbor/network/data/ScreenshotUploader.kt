package com.example.snapharbor.network.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.net.toUri
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.nsd.ServerInfo
import java.net.HttpURLConnection
import java.net.URL

class ScreenshotUploader(
    context: Context,
    server: ServerInfo
) : FileUploader {
    private val appContext = context.applicationContext

    private val uploadUrl =
        "http://${server.host}:${server.port}/upload"

    override fun upload(fileUri: String): Boolean {
        return upload(fileUri.toUri())
    }

    fun upload(uri: Uri): Boolean {
        var connection: HttpURLConnection? = null

        return try {
            val fileName = getFileName(uri)

            connection = URL(uploadUrl)
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 30_000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/octet-stream"
            )

            connection.setRequestProperty(
                "X-Filename",
                fileName
            )

            connection.setRequestProperty(
                "x-auth-token",
                ServerConfig.SECRET
            )

            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Не удалось открыть изображение: $uri")

            var totalBytes = 0L

            input.use { inputStream ->
                connection.outputStream.use { outputStream ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalBytes += bytesRead
                    }

                    Log.i(
                        "ScreenshotUploader",
                        "Передано байт: $totalBytes"
                    )
                }
            }

            val responseCode = connection.responseCode

            if (responseCode in 200..299) {
                Log.i(
                    "ScreenshotUploader",
                    "Файл отправлен: bytes $totalBytes"
                )
                true
            } else {
                val error = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }

                Log.e(
                    "ScreenshotUploader",
                    "Ошибка сервера: HTTP $responseCode. $error"
                )
                false
            }
        } catch (e: Exception) {
            Log.e(
                "ScreenshotUploader",
                "Ошибка отправки изображения",
                e
            )
            false
        } finally {
            connection?.disconnect()
        }
    }

    private fun getFileName(uri: Uri): String {
        var fileName: String? = null

        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                if (index != -1) {
                    fileName = cursor.getString(index)
                }
            }
        }

        return fileName ?: "screenshot.jpg"
    }
}
