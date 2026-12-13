package com.example.snapharbor.logging.types

import kotlinx.serialization.Serializable

@Serializable
data class SerializableLogEntry(
    val timestamp: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val exceptionType: String? = null,
    val exceptionMessage: String? = null,
    val stackTrace: String? = null
)