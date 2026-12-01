package com.example.file_intelligence.extractor

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.file_intelligence.FileMetadata
import java.util.Locale

class MetadataExtractor(
    private val contentResolver: ContentResolver
) {
    fun extract(uri: Uri): FileMetadata {

        var name: String? = null;
        var size: Long? = null;

        try {
            contentResolver.query(
                uri,
                arrayOf(
                    OpenableColumns.DISPLAY_NAME,
                    OpenableColumns.SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->

                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                    )
                    val sizeIndex = cursor.getColumnIndex(
                        OpenableColumns.SIZE
                    )

                    if (nameIndex >= 0) {
                        name = cursor.getString(nameIndex);
                    }

                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }

            }
        } catch (_: Exception) {
        }

        val fileName = name
            ?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
            ?: "unknown"

        val extension = fileName
            .substringAfterLast('.', "")
            .takeIf { it.isNotBlank() }
            ?.lowercase(Locale.ROOT)

        val mimeType = contentResolver.getType(uri)

        return FileMetadata(
            name = fileName,
            extension = extension,
            mimeType = mimeType,
            sizeBytes = size,
            lastModified = null
        )
    }
}