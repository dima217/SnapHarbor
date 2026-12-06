package com.example.snapharbor.network.data

import android.content.Context
import com.example.snapharbor.config.QueueLimitProvider
import com.example.snapharbor.config.QueueSettings
import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.network.mapper.FileQueueMapper
import com.example.snapharbor.network.nsd.ServerInfo
import com.example.snapharbor.network.server.AvailabilityChecker
import com.example.snapharbor.network.server.ServerAvailabilityChecker
import com.example.snapharbor.sql.provider.DatabaseProvider
import com.example.snapharbor.sql.repository.UploadQueueRepository
import kotlinx.coroutines.CancellationException

class UploadManager(
    private val queueRepository: UploadQueueRepository,
    private val availabilityChecker: AvailabilityChecker,
    private val uploader: FileUploader,
    private val workScheduler: WorkScheduler,
    private val queueLimitProvider: QueueLimitProvider,
    private val queueMapper: FileQueueMapper = FileQueueMapper()
) {

    suspend fun upload(fileInfo: FileSentEvent): UploadDecision {
        val uri = fileInfo.fileUri ?: return UploadDecision.Skipped("missing_uri")

        if (!availabilityChecker.isAvailable()) {
            return enqueueOrDrop(fileInfo)
        }

        val success = try {
            uploader.upload(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

        if (success) {
            return UploadDecision.Uploaded
        }

        return enqueueOrDrop(fileInfo)
    }

    suspend fun queueUpload(): Boolean {
        queueRepository.resetStuckUploading()

        if (!availabilityChecker.isAvailable()) {
            return false
        }

        while (true) {
            val pending = queueRepository.getNextPending()
                ?: return true

            if (!availabilityChecker.isAvailable()) {
                return false
            }

            queueRepository.markUploading(pending)

            val uri = pending.fileUri
            if (uri.isNullOrBlank()) {
                queueRepository.markFailed(pending, "missing_uri")
                continue
            }

            val success = try {
                uploader.upload(uri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }

            if (success) {
                queueRepository.markCompleted(pending)
            } else {
                queueRepository.markRetry(pending, "upload_failed")
                return false
            }
        }
    }

    private suspend fun enqueueOrDrop(fileInfo: FileSentEvent): UploadDecision {
        val activeCount = queueRepository.countActive()
        val limit = queueLimitProvider.maxQueueSize()

        if (activeCount >= limit) {
            return UploadDecision.Dropped(activeCount, limit)
        }

        val entity = queueMapper.map(fileInfo)
        queueRepository.enqueue(entity)
        workScheduler.startUploadWorker()
        return UploadDecision.Queued
    }

    companion object {
        fun from(context: Context, serverInfo: ServerInfo): UploadManager {
            val appContext = context.applicationContext
            return UploadManager(
                queueRepository = UploadQueueRepository(
                    DatabaseProvider.getDatabase(appContext).uploadQueueDao()
                ),
                availabilityChecker = ServerAvailabilityChecker(appContext),
                uploader = ScreenshotUploader(appContext, serverInfo),
                workScheduler = WorkManagerUploadScheduler(appContext),
                queueLimitProvider = QueueSettings(appContext)
            )
        }
    }
}

sealed class UploadDecision {
    data object Uploaded : UploadDecision()
    data object Queued : UploadDecision()
    data class Dropped(val activeCount: Int, val limit: Int) : UploadDecision()
    data class Skipped(val reason: String) : UploadDecision()
}
