package com.example.snapharbor.jni.callbacks

import com.example.snapharbor.network.smb.SmbFileInfo

interface SmbListFilesCallback {
    fun onListFilesResult(
        success: Boolean,
        errorMessage: String?,
        files: Array<SmbFileInfo>?,
        )
}