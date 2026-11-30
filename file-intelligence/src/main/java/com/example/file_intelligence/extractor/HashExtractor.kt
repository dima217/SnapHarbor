package com.example.file_intelligence.extractor

import android.content.ContentResolver
import android.net.Uri
import java.security.MessageDigest

class HashExtractor(
    private val contentResolver: ContentResolver
) {
    fun calculateSha256(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")

        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) {
                "Error while opening file"
            }

            val buffer = ByteArray(64 * 1024)
            while (true) {
                val bufferRead = input.read(buffer);

                if (bufferRead == -1) break

                digest.update(buffer, 0, bufferRead)
            }
        }
        return digest.digest().joinToString("") { byte ->
            "%02x".format(byte.toInt() and 0xff)
        }
    }
}