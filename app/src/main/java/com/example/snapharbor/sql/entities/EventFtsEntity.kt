package com.example.snapharbor.sql.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Fts5
import androidx.room3.PrimaryKey

@Entity(tableName = "events_fts")
@Fts5(contentEntity = EventEntity::class, contentRowId = "id")
data class EventFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowId: Long,

    @ColumnInfo(name = "event_type")
    val eventType: EventType,

    @ColumnInfo(name = "payload_small")
    val payloadText: String?
)