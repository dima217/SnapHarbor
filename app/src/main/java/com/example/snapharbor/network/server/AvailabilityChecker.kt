package com.example.snapharbor.network.server

fun interface AvailabilityChecker {
    suspend fun isAvailable(): Boolean
}
