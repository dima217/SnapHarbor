package com.example.snapharbor.network.smb

import com.example.snapharbor.jni.NativeBridge

class SmbContext {
    var nativeBridge: NativeBridge = NativeBridge()

    private var context: Long = 0
    private var _eventLoopRunning: Boolean = false

    init {
        context = nativeBridge.nativeCreateContext()

        if (context != 0L) {
            nativeBridge.nativeSetVersion(context)

            if (!nativeBridge.nativeStartEventLoop(context)) {
                nativeBridge.nativeDestroyContext(context)
                context = 0L
            } else {
                _eventLoopRunning = true
            }
        }
    }

    val contextHandle: Long
        get() = context

    val isCreated: Boolean
        get() = context != 0L

    fun destroy() {
        if (context == 0L) {
            return
        }

        if (_eventLoopRunning) {
            nativeBridge.nativeStopEventLoop(context)
            _eventLoopRunning = false
        }

        nativeBridge.nativeDestroyContext(context)
        context = 0L
    }
}