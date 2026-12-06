package com.example.snapharbor

import com.example.file_intelligence.extractor.FileFormat
import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus

fun fileSentEvent(
    fileName: String = "shot.png",
    sha256: String = "abc123",
    fileUri: String? = "content://media/shot.png"
) = FileSentEvent(
    fileName = fileName,
    mimeType = "image/png",
    extension = "png",
    sha256 = sha256,
    sizeBytes = 128,
    lastModified = "0",
    format = FileFormat.PNG,
    fileUri = fileUri,
    deviceId = "device-1"
)

fun queueEntity(
    id: Long = 0,
    sha256: String = "abc123",
    status: UploadStatus = UploadStatus.PENDING,
    attempts: Int = 0,
    nextAttemptAt: Long = 0,
    createdAt: Long = 1
) = UploadQueueEntity(
    id = id,
    fileUri = "content://media/$sha256",
    fileName = "$sha256.png",
    sha256 = sha256,
    status = status,
    attempts = attempts,
    lastError = null,
    createdAt = createdAt,
    updatedAt = createdAt,
    nextAttemptAt = nextAttemptAt
)
