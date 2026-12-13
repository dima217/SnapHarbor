package com.example.snapharbor.logging.data

import android.content.Context
import java.io.File

class LogStorage(context: Context) {

    private val logDirectory = File(
        context.noBackupFilesDir,
        "logs"
    ).apply {
        if (!exists()) {
            mkdirs()
        }
    }

    fun getCurrentLogFile(): File {
        return File(logDirectory, "current.jsonl")
    }
}