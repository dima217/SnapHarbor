package com.example.snapharbor.events.mapper

import com.example.snapharbor.fileSentEvent
import com.example.snapharbor.sql.entities.EventType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSentEventMapperTest {

    private val mapper = FileSentEventMapper()

    @Test
    fun mapsFileEventFields() {
        val event = fileSentEvent(fileName = "a.png", sha256 = "deadbeef")

        val entity = mapper.map(event)

        assertEquals(EventType.FILE, mapper.type)
        assertEquals(event.timestamp, entity.timestamp)
        assertEquals(event.deviceId, entity.deviceId)
        assertEquals("a.png", entity.payloadSmall)
        assertEquals(event.fileUri, entity.payloadRef)

        val metadata = JSONObject(entity.metadata!!)
        assertEquals("a.png", metadata.getString("fileName"))
        assertEquals("deadbeef", metadata.getString("sha256"))
        assertEquals(128, metadata.getLong("sizeBytes"))
    }

    @Test
    fun registryUsesRegisteredMapper() {
        val registry = EventMapperRegistry(listOf(mapper))
        val entity = registry.map(fileSentEvent())
        assertEquals(EventType.FILE, entity.eventType)
        assertTrue(entity.metadata!!.contains("shot.png"))
    }
}
