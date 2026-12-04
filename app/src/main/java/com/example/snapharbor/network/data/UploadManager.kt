package com.example.snapharbor.network.data

import android.content.Context
import androidx.core.net.toUri
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.network.data.worker.UploaderWorker
import com.example.snapharbor.network.mapper.FileQueueMapper
import com.example.snapharbor.network.nsd.ServerInfo
import com.example.snapharbor.network.server.ServerAvailabilityChecker
import com.example.snapharbor.sql.provider.DatabaseProvider
import com.example.snapharbor.sql.repository.UploadQueueRepository
import kotlinx.coroutines.CancellationException

class UploadManager(
    context: Context,
    serverInfo: ServerInfo
) {
    private val context = context.applicationContext

    private val queueRepository = UploadQueueRepository(
        DatabaseProvider.getDatabase(this.context).uploadQueueDao()
    )

    private val workManager = WorkManager.getInstance(this.context)

    private val serverAvailabilityChecker =
        ServerAvailabilityChecker(this.context)

    private val uploader = ScreenshotUploader(this.context, serverInfo)

    private val queueMapper = FileQueueMapper()

    private fun startUploadWorker() {
        val request = OneTimeWorkRequestBuilder<UploaderWorker>()
            .build()

        workManager.enqueueUniqueWork(
            "upload_queue",
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    suspend fun upload(fileInfo: FileSentEvent) {
        val uri = fileInfo.fileUri?.toUri()
            ?: return

        if (!serverAvailabilityChecker.isAvailable()) {
            enqueueFile(fileInfo)
            startUploadWorker()
            return
        }

        val success = try {
            uploader.upload(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

        if (!success) {
            enqueueFile(fileInfo)
            startUploadWorker()
        }
    }

    private suspend fun enqueueFile(fileInfo: FileSentEvent) {
        val queueEntity = queueMapper.map(fileInfo)
        queueRepository.enqueue(queueEntity)
    }


    suspend fun queueUpload(): Boolean {

        if (!serverAvailabilityChecker.isAvailable()) {
            return false
        }

        while (true) {

            val pending = queueRepository.getNextPending()
                ?: return true

            if (!serverAvailabilityChecker.isAvailable()) {
                return false
            }

            queueRepository.markUploading(pending)

            val success = try {
                uploader.upload(pending.fileUri!!.toUri())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }

            if (success) {
                queueRepository.markCompleted(pending)
            } else {
                queueRepository.markRetry(pending, "Error")
                return false
            }
        }
    }
}