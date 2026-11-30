package com.example.snapharbor.events.mapper

import org.json.JSONObject
import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.sql.entities.EventEntity
import com.example.snapharbor.sql.entities.EventType

class FileSentEventMapper : EventMapper {

    override val type = EventType.FILE

    override fun map(event: AppEvent): EventEntity {
        require(event is FileSentEvent)

        val metadata = JSONObject().apply {
            put("fileName", event.fileName)
            put("mimeType", event.mimeType)
            put("sizeBytes", event.sizeBytes)
        }

        return EventEntity(
            timestamp = event.timestamp,
            eventType = event.type,
            deviceId = event.deviceId,
            payloadSmall = event.fileName,
            payloadRef = event.fileUri,
            metadata = metadata.toString()
        )
    }
}