package com.example.snapharbor.sql.repository

import com.example.snapharbor.sql.dao.EventDao
import com.example.snapharbor.sql.entities.EventEntity

class EventRepository(
    private val eventDao: EventDao
) {

    suspend fun insert(event: EventEntity): Long {
        return eventDao.insert(event)
    }

    suspend fun getAll(): List<EventEntity> {
        return eventDao.getAll()
    }

    suspend fun getById(id: Long): EventEntity? {
        return eventDao.getById(id)
    }

    suspend fun update(event: EventEntity) {
        eventDao.update(event)
    }

    suspend fun deleteById(id: Long) {
        eventDao.deleteById(id)
    }

    suspend fun search(query: String): List<EventEntity> {
        return eventDao.search(query)
    }
}