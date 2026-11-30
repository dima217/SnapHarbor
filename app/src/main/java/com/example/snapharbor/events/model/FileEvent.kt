package com.example.snapharbor.events.model
import com.example.snapharbor.sql.entities.EventType

data class FileSentEvent(
    val fileName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val fileUri: String?,
    override val deviceId: String?,
    override val timestamp: Long = System.currentTimeMillis()
) : AppEvent {
    override val type = EventType.FILE
}