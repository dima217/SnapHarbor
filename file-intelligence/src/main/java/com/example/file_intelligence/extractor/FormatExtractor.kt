package com.example.file_intelligence.extractor

import android.content.ContentResolver
import android.net.Uri

class FormatExtractor(
    private val contentResolver: ContentResolver
) {
    fun formatResolver(uri: Uri): FileFormat {
        val input = contentResolver.openInputStream(uri) ?: return  FileFormat.UNKNOWN

        return input.use { stream ->
            val header = ByteArray(12);

            var totalRead = 0
            while (totalRead < header.size) {
                val read = stream.read(
                    header,
                    totalRead,
                    header.size - totalRead
                )

                if  (read == -1) break

                totalRead += read
            }
            detectFormat(header, totalRead)
        }
    }

    private fun detectFormat(
        header: ByteArray,
        bytesRead: Int
    ): FileFormat {

        fun matches(vararg signature: Int): Boolean {
            if (bytesRead < signature.size) return false

            return signature.indices.all { index ->
                (header[index].toInt() and 0xFF) == signature[index]
            }
        }

        return when {

            // JPEG
            matches(0xFF, 0xD8, 0xFF) ->
                FileFormat.JPEG

            // PNG
            matches(
                0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
            ) ->
                FileFormat.PNG

            // GIF
            matches(0x47, 0x49, 0x46, 0x38) ->
                FileFormat.GIF

            // PDF
            matches(0x25, 0x50, 0x44, 0x46) ->
                FileFormat.PDF

            // ZIP
            matches(0x50, 0x4B, 0x03, 0x04) ->
                FileFormat.ZIP

            // RAR
            matches(
                0x52, 0x61, 0x72, 0x21,
                0x1A, 0x07
            ) ->
                FileFormat.RAR

            // 7-Zip
            matches(
                0x37, 0x7A, 0xBC, 0xAF,
                0x27, 0x1C
            ) ->
                FileFormat.SEVEN_Z

            // WEBP: RIFF....WEBP
            bytesRead >= 12 &&
                    matches(0x52, 0x49, 0x46, 0x46) &&
                    header.copyOfRange(8, 12).contentEquals(
                        byteArrayOf(0x57, 0x45, 0x42, 0x50)
                    ) ->
                FileFormat.WEBP

            // WAV: RIFF....WAVE
            bytesRead >= 12 &&
                    matches(0x52, 0x49, 0x46, 0x46) &&
                    header.copyOfRange(8, 12).contentEquals(
                        byteArrayOf(0x57, 0x41, 0x56, 0x45)
                    ) ->
                FileFormat.WAV

            // MP3: ID3 metadata header
            matches(0x49, 0x44, 0x33) ->
                FileFormat.MP3

            else -> FileFormat.UNKNOWN
        }
    }
}