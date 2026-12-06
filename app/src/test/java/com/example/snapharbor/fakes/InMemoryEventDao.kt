package com.example.snapharbor.fakes

import com.example.snapharbor.sql.dao.EventDao
import com.example.snapharbor.sql.entities.EventEntity

class InMemoryEventDao : EventDao {
    private val items = mutableListOf<EventEntity>()
    private var nextId = 1L

    override suspend fun insert(event: EventEntity): Long {
        val stored = if (event.id == 0L) event.copy(id = nextId++) else event
        items.removeAll { it.id == stored.id }
        items.add(stored)
        return stored.id
    }

    override suspend fun insertAll(events: List<EventEntity>) {
        events.forEach { insert(it) }
    }

    override suspend fun getAll(): List<EventEntity> = items.sortedByDescending { it.id }

    override suspend fun getById(id: Long): EventEntity? = items.firstOrNull { it.id == id }

    override suspend fun update(event: EventEntity) {
        val index = items.indexOfFirst { it.id == event.id }
        if (index >= 0) {
            items[index] = event
        }
    }

    override suspend fun delete(event: EventEntity) {
        items.removeAll { it.id == event.id }
    }

    override suspend fun deleteById(id: Long) {
        items.removeAll { it.id == id }
    }

    override suspend fun search(query: String): List<EventEntity> {
        return items.filter {
            it.payloadSmall?.contains(query, ignoreCase = true) == true ||
                it.metadata?.contains(query, ignoreCase = true) == true
        }
    }
}
