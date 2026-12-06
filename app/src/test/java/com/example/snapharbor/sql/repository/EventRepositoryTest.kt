package com.example.snapharbor.sql.repository

import com.example.snapharbor.fakes.InMemoryEventDao
import com.example.snapharbor.sql.entities.EventEntity
import com.example.snapharbor.sql.entities.EventType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventRepositoryTest {

    @Test
    fun insertGetAndSearch() = runTest {
        val dao = InMemoryEventDao()
        val repository = EventRepository(dao)

        val id = repository.insert(
            EventEntity(
                eventType = EventType.FILE,
                payloadSmall = "shot.png",
                metadata = """{"sha256":"abc"}"""
            )
        )

        assertEquals("shot.png", repository.getById(id)?.payloadSmall)
        assertEquals(1, repository.getAll().size)
        assertEquals(1, repository.search("shot").size)
        assertEquals(1, repository.search("abc").size)
    }

    @Test
    fun deleteByIdRemovesEvent() = runTest {
        val repository = EventRepository(InMemoryEventDao())
        val id = repository.insert(
            EventEntity(eventType = EventType.FILE, payloadSmall = "x")
        )

        repository.deleteById(id)

        assertNull(repository.getById(id))
        assertTrue(repository.getAll().isEmpty())
    }
}
