package com.example.snapharbor.jni.callbacks

interface SmbConnectCallback {
    fun onConnectResult(success: Boolean, errorMessage: String?)
}