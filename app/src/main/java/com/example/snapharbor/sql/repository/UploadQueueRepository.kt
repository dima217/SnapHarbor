package com.example.snapharbor.sql.repository

import com.example.snapharbor.sql.dao.UploadQueueDao
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus
import kotlin.math.min

class UploadQueueRepository(
    private val uploadQueueDao: UploadQueueDao
) {

    suspend fun enqueue(item: UploadQueueEntity): Long {
        val insertedId = uploadQueueDao.insert(item)
        if (insertedId != -1L) {
            return insertedId
        }

        return uploadQueueDao.getBySha256(item.sha256)?.id ?: -1L
    }

    suspend fun getNextPending(
        now: Long = System.currentTimeMillis()
    ): UploadQueueEntity? {
        return uploadQueueDao.getNextPending(now, UploadStatus.PENDING)
    }

    suspend fun countActive(): Int {
        return uploadQueueDao.countByStatuses(
            listOf(UploadStatus.PENDING, UploadStatus.UPLOADING)
        )
    }

    suspend fun getVisible(): List<UploadQueueEntity> {
        return uploadQueueDao.getVisible(UploadStatus.COMPLETED)
    }

    suspend fun markUploading(item: UploadQueueEntity) {
        uploadQueueDao.update(
            item.copy(
                status = UploadStatus.UPLOADING,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markCompleted(item: UploadQueueEntity) {
        uploadQueueDao.update(
            item.copy(
                status = UploadStatus.COMPLETED,
                lastError = null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markFailed(item: UploadQueueEntity, error: String?) {
        uploadQueueDao.update(
            item.copy(
                status = UploadStatus.FAILED,
                lastError = error,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markRetry(
        item: UploadQueueEntity,
        error: String?,
        now: Long = System.currentTimeMillis()
    ) {
        val nextAttempts = item.attempts + 1
        uploadQueueDao.update(
            item.copy(
                status = UploadStatus.PENDING,
                attempts = nextAttempts,
                lastError = error,
                updatedAt = now,
                nextAttemptAt = now + backoffMs(nextAttempts)
            )
        )
    }

    suspend fun resetStuckUploading() {
        uploadQueueDao.resetStuckUploading(
            pending = UploadStatus.PENDING,
            uploading = UploadStatus.UPLOADING,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun backoffMs(attempts: Int): Long {
        return min(60_000L, 5_000L * attempts)
    }
}
