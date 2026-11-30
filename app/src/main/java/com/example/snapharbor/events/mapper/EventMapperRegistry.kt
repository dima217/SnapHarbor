package com.example.snapharbor.events.mapper

import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.sql.entities.EventEntity

class EventMapperRegistry(
    mappers: List<EventMapper>
) {

    private val mapperMap = mappers.associateBy { it.type }

    fun map(event: AppEvent): EventEntity {
        val mapper = mapperMap[event.type]
            ?: error("No mapper registered for ${event.type}")

        return mapper.map(event)
    }
}