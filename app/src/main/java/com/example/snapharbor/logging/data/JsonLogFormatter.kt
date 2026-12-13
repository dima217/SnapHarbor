package com.example.snapharbor.logging.data

import com.example.snapharbor.logging.types.LogEntry
import com.example.snapharbor.logging.types.SerializableLogEntry
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import kotlin.reflect.full.memberProperties


class JsonLogFormatter() {

    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
    }

    fun convertObjectToFields(obj: Any): Map<String, JsonElement> {
        return obj::class.memberProperties.associate { property ->
            val value = try {
                property.getter.call(obj)
            } catch (e: Exception) {
                "<unavailable: ${e.javaClass.simpleName}>"
            }

            property.name to json.encodeToJsonElement(
                JsonElement.serializer(),
                value.toJsonElement()
            )
        }
    }

    fun convertObjectToJSON(fields: Map<String, JsonElement>): String {
        return json.encodeToString(JsonObject.serializer(), JsonObject(fields))
    }

    fun convertLogEntryObjectToJSON(entry: LogEntry): String {
        val serializableEntry = convertToSerializable(entry)
        return json.encodeToString(serializableEntry)
    }

    private fun Any?.toJsonElement(): JsonElement {
        return when (this) {
            null -> JsonNull
            is String -> JsonPrimitive(this)
            is Number -> JsonPrimitive(this)
            is Boolean -> JsonPrimitive(this)
            is Enum<*> -> JsonPrimitive(name)
            is Throwable -> JsonPrimitive(
                buildString {
                    appendLine(this@toJsonElement.toString())

                    val stringWriter = java.io.StringWriter()

                    this@toJsonElement.printStackTrace(
                        java.io.PrintWriter(stringWriter)
                    )

                    stringWriter.toString()
                }
            )
            else -> JsonPrimitive(toString())
        }
    }

    private fun convertToSerializable(entry: LogEntry): SerializableLogEntry {
        return SerializableLogEntry(
            timestamp = entry.timestamp,
            level = entry.level,
            tag = entry.tag,
            message = entry.message,
            exceptionType = entry.throwable?.javaClass?.name,
            exceptionMessage = entry.throwable?.message,
            stackTrace = entry.throwable?.stackTraceToString()
        )
    }
}