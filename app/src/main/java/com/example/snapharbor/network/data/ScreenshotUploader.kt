package com.example.snapharbor.network.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.nsd.ServerInfo
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class ScreenshotUploader(
    context: Context,
    private val server: ServerInfo
) {
    private val appContext = context.applicationContext

    private val executor = Executors.newSingleThreadExecutor()

    private val uploadUrl =
        "http://${server.host}:${server.port}/upload"

    fun upload(uri: Uri) : Boolean {

        executor.execute {
            var connection: HttpURLConnection? = null

            try {
                val fileName = getFileName(uri)

                val bytes = appContext.contentResolver
                    .openInputStream(uri)
                    ?.use { inputStream ->
                        inputStream.readBytes()
                    }
                    ?: throw IllegalStateException("Не удалось открыть изображение: $uri")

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

                connection.outputStream.use { output ->
                    output.write(bytes)
                }

                val responseCode = connection.responseCode

                if (responseCode in 200..299) {
                    Log.i(
                        "ScreenshotUploader",
                        "Файл отправлен: $fileName, ${bytes.size} bytes"
                    )

                } else {
                    val error = connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }

                    Log.e(
                        "ScreenshotUploader",
                        "Ошибка сервера: HTTP $responseCode. $error"
                    )
                }

            } catch (e: Exception) {
                Log.e(
                    "ScreenshotUploader",
                    "Ошибка отправки изображения",
                    e
                )
            } finally {
                connection?.disconnect()
            }
        }
        return true;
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

    fun shutdown() {
        executor.shutdown()
    }
}