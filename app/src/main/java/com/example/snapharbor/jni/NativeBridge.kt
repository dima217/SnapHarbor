package com.example.snapharbor.jni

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
}