package com.example.snapharbor.sql.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "upload_queue",
    indices = [
        Index(value = ["sha256"], unique = true)
    ]
)
data class UploadQueueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "file_uri")
    val fileUri: String?,

    @ColumnInfo(name = "file_name")
    val fileName: String,

    @ColumnInfo(name = "sha256")
    val sha256: String,

    @ColumnInfo(name = "status")
    val status: UploadStatus = UploadStatus.PENDING,

    @ColumnInfo(name = "attempts")
    val attempts: Int = 0,

    @ColumnInfo(name = "last_error")
    val lastError: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "next_attempt_at")
    val nextAttemptAt: Long = 0
)
