package com.example.snapharbor.events.handler

import android.net.Uri
import com.example.file_intelligence.FileAnalyzer
import com.example.snapharbor.events.model.AppEvent
import com.example.snapharbor.events.model.FileSentEvent

class FileEventHandler(
    private val analyzer: FileAnalyzer
) : EventHandler<Uri> {

    override suspend fun handle(input: Uri): AppEvent {

        val result = analyzer.analyze(input)

        return FileSentEvent(
            fileName = result.metadata?.name.toString(),
            mimeType = result.metadata?.mimeType,
            extension = result.metadata?.extension,
            sha256 = result.sha256 ?: input.toString(),
            sizeBytes = result.metadata?.sizeBytes ?: 0L,
            lastModified = result.metadata?.lastModified?.toString(),
            format = result.format,
            fileUri = input.toString(),
            deviceId = null
        )
    }
}