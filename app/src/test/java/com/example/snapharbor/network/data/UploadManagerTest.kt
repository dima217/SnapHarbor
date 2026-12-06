package com.example.snapharbor.network.data

import com.example.snapharbor.config.QueueLimitProvider
import com.example.snapharbor.fileSentEvent
import com.example.snapharbor.fakes.InMemoryUploadQueueDao
import com.example.snapharbor.queueEntity
import com.example.snapharbor.sql.entities.UploadStatus
import com.example.snapharbor.sql.repository.UploadQueueRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadManagerTest {

    @Test
    fun queuesWhenServerUnavailable() = runTest {
        val env = Env(available = false)

        val decision = env.manager.upload(fileSentEvent())

        assertEquals(UploadDecision.Queued, decision)
        assertEquals(1, env.dao.snapshot().size)
        assertEquals(1, env.scheduler.starts)
        assertTrue(env.uploader.uploaded.isEmpty())
    }

    @Test
    fun uploadsImmediatelyWhenServerAvailable() = runTest {
        val env = Env(available = true)

        val decision = env.manager.upload(fileSentEvent())

        assertEquals(UploadDecision.Uploaded, decision)
        assertTrue(env.dao.snapshot().isEmpty())
        assertEquals(listOf("content://media/shot.png"), env.uploader.uploaded)
        assertEquals(0, env.scheduler.starts)
    }

    @Test
    fun enqueuesWhenDirectUploadFails() = runTest {
        val env = Env(available = true)
        env.uploader.shouldSucceed = false

        val decision = env.manager.upload(fileSentEvent())

        assertEquals(UploadDecision.Queued, decision)
        assertEquals(UploadStatus.PENDING, env.dao.snapshot().single().status)
        assertEquals(1, env.scheduler.starts)
    }

    @Test
    fun dropsWhenQueueLimitReached() = runTest {
        val env = Env(available = false, limit = 2)
        env.repository.enqueue(queueEntity(sha256 = "one"))
        env.repository.enqueue(queueEntity(sha256 = "two"))

        val decision = env.manager.upload(fileSentEvent(sha256 = "three"))

        assertEquals(UploadDecision.Dropped(2, 2), decision)
        assertEquals(2, env.dao.snapshot().size)
        assertEquals(0, env.scheduler.starts)
    }

    @Test
    fun doesNotCountCompletedTowardLimit() = runTest {
        val env = Env(available = false, limit = 1)
        env.repository.enqueue(queueEntity(sha256 = "done", status = UploadStatus.COMPLETED))

        val decision = env.manager.upload(fileSentEvent(sha256 = "new"))

        assertEquals(UploadDecision.Queued, decision)
        assertEquals(2, env.dao.snapshot().size)
    }

    @Test
    fun queueUploadDrainsPendingItems() = runTest {
        val env = Env(available = true)
        env.repository.enqueue(queueEntity(sha256 = "a", createdAt = 1))
        env.repository.enqueue(queueEntity(sha256 = "b", createdAt = 2))

        val drained = env.manager.queueUpload()

        assertTrue(drained)
        assertTrue(env.dao.snapshot().all { it.status == UploadStatus.COMPLETED })
        assertEquals(2, env.uploader.uploaded.size)
    }

    @Test
    fun queueUploadStopsAndRetriesWhenUploadFails() = runTest {
        val env = Env(available = true)
        env.uploader.shouldSucceed = false
        env.repository.enqueue(queueEntity(id = 1, sha256 = "a"))

        val drained = env.manager.queueUpload()

        assertFalse(drained)
        val item = env.dao.snapshot().single()
        assertEquals(UploadStatus.PENDING, item.status)
        assertEquals(1, item.attempts)
        assertTrue(item.nextAttemptAt > 0)
    }

    @Test
    fun queueUploadReturnsFalseWhenServerUnavailable() = runTest {
        val env = Env(available = false)
        env.repository.enqueue(queueEntity(sha256 = "a"))

        assertFalse(env.manager.queueUpload())
        assertEquals(UploadStatus.PENDING, env.dao.snapshot().single().status)
    }

    @Test
    fun skipsItemWithoutUriAndContinues() = runTest {
        val env = Env(available = true)
        env.repository.enqueue(
            queueEntity(sha256 = "broken").copy(fileUri = null, createdAt = 1)
        )
        env.repository.enqueue(queueEntity(sha256 = "ok", createdAt = 2))

        assertTrue(env.manager.queueUpload())
        assertEquals(
            UploadStatus.FAILED,
            env.dao.snapshot().first { it.sha256 == "broken" }.status
        )
        assertEquals(
            UploadStatus.COMPLETED,
            env.dao.snapshot().first { it.sha256 == "ok" }.status
        )
    }

    @Test
    fun skipsUploadWithoutUri() = runTest {
        val env = Env(available = true)

        val decision = env.manager.upload(fileSentEvent(fileUri = null))

        assertEquals(UploadDecision.Skipped("missing_uri"), decision)
        assertTrue(env.dao.snapshot().isEmpty())
    }

    private class RecordingUploader : FileUploader {
        var shouldSucceed = true
        val uploaded = mutableListOf<String>()

        override fun upload(fileUri: String): Boolean {
            uploaded += fileUri
            return shouldSucceed
        }
    }

    private class RecordingScheduler : WorkScheduler {
        var starts = 0
        override fun startUploadWorker() {
            starts++
        }
    }

    private class Env(
        available: Boolean,
        limit: Int = 10
    ) {
        val dao = InMemoryUploadQueueDao()
        val repository = UploadQueueRepository(dao)
        val uploader = RecordingUploader()
        val scheduler = RecordingScheduler()
        val manager = UploadManager(
            queueRepository = repository,
            availabilityChecker = { available },
            uploader = uploader,
            workScheduler = scheduler,
            queueLimitProvider = QueueLimitProvider { limit }
        )
    }
}
