package com.example.file_intelligence.extractor

enum class FileFormat(
    val mimeType: String
) {
    JPEG("image/jpeg"),
    PNG("image/png"),
    GIF("image/gif"),
    WEBP("image/webp"),
    PDF("application/pdf"),
    ZIP("application/zip"),
    RAR("application/vnd.rar"),
    SEVEN_Z("application/x-7z-compressed"),
    MP3("audio/mpeg"),
    WAV("audio/wav"),
    UNKNOWN("application/octet-stream")
}
