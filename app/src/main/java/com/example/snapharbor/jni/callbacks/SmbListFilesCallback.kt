package com.example.snapharbor.jni.callbacks

import com.example.snapharbor.network.smb.SmbFileInfo

interface SmbListFilesCallback {
    fun onListFilesResult(
        files: Array<SmbFileInfo>?,
        errorMessage: String?
    )
}