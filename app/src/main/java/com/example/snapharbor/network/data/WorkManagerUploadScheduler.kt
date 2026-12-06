package com.example.snapharbor.network.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.snapharbor.network.data.worker.UploaderWorker
import java.util.concurrent.TimeUnit

class WorkManagerUploadScheduler(
    context: Context
) : WorkScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun startUploadWorker() {
        val request = OneTimeWorkRequestBuilder<UploaderWorker>()
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.SECONDS
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val UNIQUE_WORK_NAME = "upload_queue"
    }
}
