package com.example.file_intelligence

data class FileDescriptor(
    val name: String?,
    val extension: String?,
    val mimeType: String?,
    val size: Long?,
    val createdAt: Long?,
    val modifiedAt: Long?,
    val sha256: String?,
    val category: FileCategory,
    val metadata: Map<String, String>
)