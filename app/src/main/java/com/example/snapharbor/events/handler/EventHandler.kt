package com.example.snapharbor.events.handler

import com.example.snapharbor.events.model.AppEvent

interface EventHandler<T> {
    suspend fun handle(input: T): AppEvent
}