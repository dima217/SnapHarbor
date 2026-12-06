package com.example.snapharbor.events

import com.example.snapharbor.events.handler.EventHandler
import com.example.snapharbor.events.mapper.EventMapperRegistry
import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.sql.repository.EventRepository

class EventLogger(
    private val repository: EventRepository,
    private val mapperRegistry: EventMapperRegistry
) {

    suspend fun <T> log(event: EventHandler<T>, input: T): AppEvent {
        val appEvent = event.handle(input)
        persist(appEvent)
        return appEvent
    }

    suspend fun persist(appEvent: AppEvent): Long {
        return repository.insert(mapperRegistry.map(appEvent))
    }
}
