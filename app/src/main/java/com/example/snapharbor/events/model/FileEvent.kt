package com.example.snapharbor.events.model
import com.example.file_intelligence.extractor.FileFormat
import com.example.snapharbor.sql.entities.EventType

data class FileSentEvent(
    val fileName: String,
    val mimeType: String?,
    val extension: String?,
    val sha256: String?,
    val sizeBytes: Long,
    val lastModified: String?,
    val format: FileFormat?,
    val fileUri: String?,
    override val deviceId: String?,
    override val timestamp: Long = System.currentTimeMillis()
) : AppEvent {
    override val type = EventType.FILE
}