package com.example.snapharbor.sql.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.ColumnInfo

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "event_type")
    val eventType: EventType,

    @ColumnInfo(name = "device_id")
    val deviceId: String? = null,

    @ColumnInfo(name = "payload_small")
    val payloadSmall: String? = null,

    @ColumnInfo(name = "payload_ref")
    val payloadRef: String? = null,

    @ColumnInfo(name = "metadata")
    val metadata: String? = null
)