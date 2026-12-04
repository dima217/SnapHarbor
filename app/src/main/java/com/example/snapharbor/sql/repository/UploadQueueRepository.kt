package com.example.snapharbor.sql.repository

import com.example.snapharbor.sql.dao.UploadQueueDao
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus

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
    ) {
        uploadQueueDao.update(
            item.copy(
                status = UploadStatus.PENDING,
                attempts = item.attempts + 1,
                lastError = error,
                updatedAt = System.currentTimeMillis()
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
}
