package com.example.file_intelligence

data class FileMetadata(
    val name: String,
    val extension: String?,
    val mimeType: String?,
    val sizeBytes: Long?,
    val lastModified: Long?
)
