package com.example.snapharbor.config

import android.content.Context

class QueueSettings(
    context: Context
) : QueueLimitProvider {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun maxQueueSize(): Int {
        return sanitize(prefs.getInt(KEY_MAX_SIZE, DEFAULT_LIMIT))
    }

    fun setMaxQueueSize(value: Int) {
        prefs.edit()
            .putInt(KEY_MAX_SIZE, sanitize(value))
            .apply()
    }

    companion object {
        const val DEFAULT_LIMIT = 10
        private const val MIN_LIMIT = 1
        private const val MAX_LIMIT = 100

        private const val PREFS_NAME = "queue_settings"
        private const val KEY_MAX_SIZE = "max_queue_size"

        fun sanitize(value: Int): Int = value.coerceIn(MIN_LIMIT, MAX_LIMIT)
    }
}

fun interface QueueLimitProvider {
    fun maxQueueSize(): Int
}
