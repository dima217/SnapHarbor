package com.example.snapharbor.jni

import com.example.snapharbor.jni.callbacks.SmbConnectCallback
import com.example.snapharbor.jni.callbacks.SmbListFilesCallback
import com.example.snapharbor.network.smb.SmbFileInfo

class NativeBridge {

    companion object {
        init {
            System.loadLibrary("snapharbor_native")
        }
    }

    external fun nativeVersion(): String

    external fun nativeCreateContext(): Long

    external fun nativeDestroyContext(contextHandle: Long)

    external fun nativeSetVersion(contextHandle: Long): Boolean

    external fun nativeConnectShare(contextHandle: Long,
                                    server: String,
                                    share: String,
                                    username: String,
                                    password: String) : Int

    external fun nativeConnectShareAsync(
        contextHandle: Long,
        server: String,
        share: String,
        username: String,
        password: String,
        callback: SmbConnectCallback
    ): Int

    external fun nativeStartEventLoop(contextHandle: Long) : Boolean

    external fun nativeStopEventLoop(contextHandle: Long)


    external fun nativeListFiles(
        contextHandle: Long,
        path: String,
        callback: SmbListFilesCallback
    ): Int

    external fun nativeCreateDirectory(
        contextHandle: Long,
        path: String
    ): Int

    external fun nativeDeleteFile(
        contextHandle: Long,
        path: String
    ): Int

    external fun nativeDeleteDirectory(
        contextHandle: Long,
        path: String
    ): Int
}