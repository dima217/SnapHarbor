package com.example.snapharbor.fakes

import com.example.snapharbor.sql.dao.UploadQueueDao
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus

class InMemoryUploadQueueDao : UploadQueueDao {
    private val items = mutableListOf<UploadQueueEntity>()
    private var nextId = 1L

    override suspend fun insert(item: UploadQueueEntity): Long {
        if (items.any { it.sha256 == item.sha256 }) {
            return -1L
        }
        val stored = if (item.id == 0L) item.copy(id = nextId++) else item
        items.add(stored)
        return stored.id
    }

    override suspend fun getBySha256(sha256: String): UploadQueueEntity? {
        return items.firstOrNull { it.sha256 == sha256 }
    }

    override suspend fun getNextPending(now: Long, status: UploadStatus): UploadQueueEntity? {
        return items
            .filter { it.status == status && it.nextAttemptAt <= now }
            .minByOrNull { it.createdAt }
    }

    override suspend fun countByStatuses(statuses: List<UploadStatus>): Int {
        return items.count { it.status in statuses }
    }

    override suspend fun getVisible(completed: UploadStatus): List<UploadQueueEntity> {
        return items.filter { it.status != completed }.sortedBy { it.createdAt }
    }

    override suspend fun update(item: UploadQueueEntity) {
        val index = items.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            items[index] = item
        }
    }

    override suspend fun resetStuckUploading(
        pending: UploadStatus,
        uploading: UploadStatus,
        updatedAt: Long
    ): Int {
        var changed = 0
        items.replaceAll { item ->
            if (item.status == uploading) {
                changed++
                item.copy(status = pending, updatedAt = updatedAt)
            } else {
                item
            }
        }
        return changed
    }

    fun snapshot(): List<UploadQueueEntity> = items.toList()
}
