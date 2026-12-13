package com.example.snapharbor.logging

import android.content.Context
import com.example.snapharbor.logging.data.JsonLogFormatter
import com.example.snapharbor.logging.data.LogStorage
import com.example.snapharbor.logging.types.LogEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

class FileLogger(
    private val context: Context,
    ) : BaseLogger() {

    private val jsonLogFormatter: JsonLogFormatter = JsonLogFormatter()
    private val logStorage: LogStorage = LogStorage(context)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val strChanel = Channel<String>(Channel.UNLIMITED)

    init {
        scope.launch {
            val logFile = logStorage.getCurrentLogFile()

            BufferedWriter(
                OutputStreamWriter(
                    FileOutputStream(logFile, true),
                    StandardCharsets.UTF_8
                )
            ).use { writer ->
                for (str in strChanel) {
                    writer.appendLine(str)
                    writer.flush()
                }
            }
        }
    }

    override fun write(logEntry: LogEntry) {
        val jsonEntry =
            jsonLogFormatter.convertLogEntryObjectToJSON(logEntry);
        strChanel.trySend(jsonEntry)
    }
}