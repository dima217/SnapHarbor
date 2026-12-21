package com.example.snapharbor.network.smb

import com.example.snapharbor.jni.NativeBridge

class SmbContext {
    var nativeBridge: NativeBridge = NativeBridge()

    private var context = nativeBridge.nativeCreateContext();

    val contextHandle: Long
        get() = context

    val isCreated: Boolean
        get() = context != 0L

    fun destroy() {
        if (context == 0L) {
            return
        }
        nativeBridge.nativeDestroyContext(context)
        context = 0L
    }
}