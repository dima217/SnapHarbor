package com.example.snapharbor.events.handler

import com.example.snapharbor.events.model.AppEvent

fun interface EventHandler<T> {
    suspend fun handle(input: T): AppEvent
}