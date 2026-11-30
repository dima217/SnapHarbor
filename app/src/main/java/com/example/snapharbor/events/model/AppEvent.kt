package com.example.snapharbor.events.model
import com.example.snapharbor.sql.entities.EventType

interface AppEvent {
    val type: EventType
    val timestamp: Long
    val deviceId: String?
}