package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.snapharbor.R
import com.example.snapharbor.activities.plugins.WindowDragger
import com.example.snapharbor.config.QueueSettings
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus
import com.example.snapharbor.sql.provider.DatabaseProvider
import com.example.snapharbor.sql.repository.UploadQueueRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QueueActivity : Activity() {
    private val queueSettings by lazy { QueueSettings(this) }
    private val queueRepository by lazy {
        UploadQueueRepository(DatabaseProvider.getDatabase(this).uploadQueueDao())
    }
    private lateinit var queueContentHost: ViewGroup

    private var windowDragger: WindowDragger? = null

    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_queue)

        queueContentHost = findViewById(R.id.queueContentHost)

        windowDragger = WindowDragger(
            this,
            findViewById(R.id.dragHandle)
        )

        window.setLayout(
            (340 * resources.displayMetrics.density).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        window.setGravity(android.view.Gravity.CENTER)

        showQueue()
    }

    private fun showQueue() {
        findViewById<View>(R.id.closeButton).setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.saveQueueLimitButton).setOnClickListener {
            saveQueueLimit()
        }

        bindQueue()
    }

    private fun saveQueueLimit() {
        val input = findViewById<EditText>(R.id.queueLimitInput)
        val parsed = input.text.toString().toIntOrNull() ?: QueueSettings.DEFAULT_LIMIT
        queueSettings.setMaxQueueSize(parsed)
        bindQueue()
    }

    @SuppressLint("SetTextI18n")
    private fun bindQueue() {
        val limit = queueSettings.maxQueueSize()
        findViewById<EditText>(R.id.queueLimitInput).setText(limit.toString())

        uiScope.launch {
            val items = withContext(Dispatchers.IO) {
                queueRepository.getVisible()
            }
            renderQueue(items, limit)
        }
    }

    private fun renderQueue(items: List<UploadQueueEntity>, limit: Int) {
        val empty = findViewById<TextView>(R.id.queueEmpty)
        val count = findViewById<TextView>(R.id.queueCount)

        queueContentHost.removeAllViews()
        val active = items.count {
            it.status == UploadStatus.PENDING || it.status == UploadStatus.UPLOADING
        }
        count.text = getString(R.string.queue_count, active, limit)

        if (items.isEmpty()) {
            empty.visibility = View.VISIBLE
            return
        }

        empty.visibility = View.GONE
        val inflater = LayoutInflater.from(this)
        items.forEach { item ->
            val row = inflater.inflate(R.layout.item_queue, queueContentHost, false)
            row.findViewById<TextView>(R.id.queueFileName).text = item.fileName
            row.findViewById<TextView>(R.id.queueItemStatus).text = queueStatusLabel(item.status)
            row.findViewById<TextView>(R.id.queueItemAttempts).text =
                getString(R.string.queue_attempts, item.attempts)
            queueContentHost.addView(row)
        }
    }

    private fun queueStatusLabel(status: UploadStatus): String {
        return when (status) {
            UploadStatus.PENDING -> getString(R.string.queue_status_pending)
            UploadStatus.UPLOADING -> getString(R.string.queue_status_uploading)
            UploadStatus.FAILED -> getString(R.string.queue_status_failed)
            UploadStatus.COMPLETED -> getString(R.string.queue_status_pending)
        }
    }

    override fun onDestroy() {
        uiScope.coroutineContext.cancel()
        super.onDestroy()
    }
}