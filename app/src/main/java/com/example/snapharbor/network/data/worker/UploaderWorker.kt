package com.example.snapharbor.network.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.snapharbor.network.data.UploadManager
import kotlinx.coroutines.CancellationException

class UploaderWorker(
    context: Context,
    params: WorkerParameters,
    private val uploadManager: UploadManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val success = uploadManager.queueUpload()

            if (success) {
                Result.success()
            } else {
                Result.retry()
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }
}