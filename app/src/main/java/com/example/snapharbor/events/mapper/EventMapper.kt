package com.example.snapharbor.events.mapper

import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.sql.entities.EventEntity
import com.example.snapharbor.sql.entities.EventType

interface EventMapper {

    val type: EventType

    fun map(event: AppEvent): EventEntity
}