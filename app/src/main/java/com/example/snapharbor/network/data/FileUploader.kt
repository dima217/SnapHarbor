package com.example.snapharbor.network.data

fun interface FileUploader {
    fun upload(fileUri: String): Boolean
}
