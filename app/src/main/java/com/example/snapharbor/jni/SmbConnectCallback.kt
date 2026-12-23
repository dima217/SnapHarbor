package com.example.snapharbor.jni

interface SmbConnectCallback {
    fun onConnectResult(success: Boolean, errorMessage: String?)
}