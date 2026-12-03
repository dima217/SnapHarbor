package com.example.snapharbor.events

import com.example.snapharbor.events.handler.EventHandler
import com.example.snapharbor.events.mapper.EventMapperRegistry
import com.example.snapharbor.sql.repository.EventRepository

class EventLogger(
    private val repository: EventRepository,
    private val mapperRegistry: EventMapperRegistry
) {

    suspend fun <T> log(event: EventHandler<T>, input: T) {

        val eventEntity = event.handle(input)

        val entity = mapperRegistry.map(eventEntity)

        repository.insert(entity)
    }
}