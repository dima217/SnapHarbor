package com.example.snapharbor.events

import com.example.snapharbor.events.handler.EventHandler
import com.example.snapharbor.events.mapper.EventMapperRegistry
import com.example.snapharbor.events.mapper.FileSentEventMapper
import com.example.snapharbor.fakes.InMemoryEventDao
import com.example.snapharbor.fileSentEvent
import com.example.snapharbor.sql.repository.EventRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EventLoggerTest {

    @Test
    fun persistStoresMappedEvent() = runTest {
        val dao = InMemoryEventDao()
        val logger = EventLogger(
            EventRepository(dao),
            EventMapperRegistry(listOf(FileSentEventMapper()))
        )
        val event = fileSentEvent()

        val id = logger.persist(event)

        val stored = dao.getById(id)
        assertEquals(event.type, stored?.eventType)
        assertEquals(event.fileName, stored?.payloadSmall)
        assertEquals(event.fileUri, stored?.payloadRef)
        assertTrue(stored?.metadata?.contains(event.sha256) == true)
    }

    @Test
    fun logHandlesInputThenPersists() = runTest {
        val dao = InMemoryEventDao()
        val logger = EventLogger(
            EventRepository(dao),
            EventMapperRegistry(listOf(FileSentEventMapper()))
        )
        val event = fileSentEvent(fileName = "from-handler.png")
        val handler = EventHandler<String> { event }

        val returned = logger.log(handler, "ignored")

        assertEquals(event, returned)
        assertEquals(1, dao.getAll().size)
        assertEquals("from-handler.png", dao.getAll().single().payloadSmall)
    }

    @Test
    fun persistFailsWhenMapperMissing() = runTest {
        val logger = EventLogger(
            EventRepository(InMemoryEventDao()),
            EventMapperRegistry(emptyList())
        )
        try {
            logger.persist(fileSentEvent())
            fail("Expected missing mapper error")
        } catch (_: IllegalStateException) {
        }
    }
}
