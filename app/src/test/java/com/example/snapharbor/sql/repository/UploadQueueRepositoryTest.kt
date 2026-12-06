package com.example.snapharbor.sql.repository

import com.example.snapharbor.fakes.InMemoryUploadQueueDao
import com.example.snapharbor.queueEntity
import com.example.snapharbor.sql.entities.UploadStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadQueueRepositoryTest {

    @Test
    fun enqueueIgnoresDuplicateSha256() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)

        val firstId = repository.enqueue(queueEntity(sha256 = "same"))
        val secondId = repository.enqueue(queueEntity(sha256 = "same", createdAt = 99))

        assertEquals(firstId, secondId)
        assertEquals(1, dao.snapshot().size)
    }

    @Test
    fun getNextPendingRespectsAttemptTime() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        repository.enqueue(queueEntity(sha256 = "later", nextAttemptAt = 100, createdAt = 1))
        repository.enqueue(queueEntity(sha256 = "now", nextAttemptAt = 0, createdAt = 2))

        val next = repository.getNextPending(now = 50)

        assertEquals("now", next?.sha256)
    }

    @Test
    fun markRetryIncrementsAttemptsAndDelays() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        val id = repository.enqueue(queueEntity(sha256 = "a"))
        val item = dao.getBySha256("a")!!

        repository.markRetry(item, "fail", now = 1_000)

        val updated = dao.getBySha256("a")!!
        assertEquals(id, updated.id)
        assertEquals(UploadStatus.PENDING, updated.status)
        assertEquals(1, updated.attempts)
        assertEquals("fail", updated.lastError)
        assertEquals(6_000, updated.nextAttemptAt)
    }

    @Test
    fun countActiveIncludesPendingAndUploadingOnly() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        repository.enqueue(queueEntity(sha256 = "p", status = UploadStatus.PENDING))
        repository.enqueue(queueEntity(sha256 = "u", status = UploadStatus.UPLOADING))
        repository.enqueue(queueEntity(sha256 = "c", status = UploadStatus.COMPLETED))
        repository.enqueue(queueEntity(sha256 = "f", status = UploadStatus.FAILED))

        assertEquals(2, repository.countActive())
        assertEquals(3, repository.getVisible().size)
    }

    @Test
    fun resetStuckUploadingReturnsItemsToPending() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        repository.enqueue(queueEntity(sha256 = "stuck", status = UploadStatus.UPLOADING))

        repository.resetStuckUploading()

        assertEquals(UploadStatus.PENDING, dao.getBySha256("stuck")?.status)
        assertEquals("stuck", repository.getNextPending()?.sha256)
    }

    @Test
    fun getNextPendingReturnsNullWhenEmpty() = runTest {
        val repository = UploadQueueRepository(InMemoryUploadQueueDao())
        assertNull(repository.getNextPending())
    }

    @Test
    fun markCompletedClearsError() = runTest {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        repository.enqueue(queueEntity(sha256 = "a"))
        val item = dao.getBySha256("a")!!.copy(lastError = "old")

        repository.markCompleted(item)

        val updated = dao.getBySha256("a")!!
        assertEquals(UploadStatus.COMPLETED, updated.status)
        assertTrue(updated.lastError == null)
    }
}
