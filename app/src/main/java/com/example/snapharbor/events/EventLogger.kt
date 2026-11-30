package com.example.snapharbor.events

import com.example.snapharbor.events.mapper.EventMapperRegistry
import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.sql.repository.EventRepository

class EventLogger(
    private val repository: EventRepository,
    private val mapperRegistry: EventMapperRegistry
) {

    suspend fun log(event: AppEvent) {
        val entity = mapperRegistry.map(event)
        repository.insert(entity)
    }
}