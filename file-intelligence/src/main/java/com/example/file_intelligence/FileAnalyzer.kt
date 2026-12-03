package com.example.file_intelligence

import android.content.Context
import android.net.Uri
import com.example.file_intelligence.extractor.FileFormat
import com.example.file_intelligence.extractor.FormatExtractor
import com.example.file_intelligence.extractor.HashExtractor
import com.example.file_intelligence.extractor.MetadataExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope

data class FileAnalysisResult(
    val metadata: FileMetadata?,
    val format: FileFormat?,
    val sha256: String?
)

class FileAnalyzer(context: Context) {

    private val appContext = context.applicationContext

    private val metadataExtractor =
        MetadataExtractor(appContext.contentResolver)

    private val hashExtractor =
        HashExtractor(appContext.contentResolver)

    private val formatExtractor =
        FormatExtractor(appContext.contentResolver)

    suspend fun analyze(uri: Uri): FileAnalysisResult = supervisorScope {

        val metadata = async(Dispatchers.IO) {
            metadataExtractor.extract(uri)
        }

        val format = async(Dispatchers.IO) {
            formatExtractor.formatResolver(uri)
        }

        val sha256 = async(Dispatchers.IO) {
            hashExtractor.calculateSha256(uri)
        }

        FileAnalysisResult(
            metadata = runCatching { metadata.await() }.getOrNull(),
            format = runCatching { format.await() }.getOrNull(),
            sha256 = runCatching { sha256.await() }.getOrNull()
        )
    }
}