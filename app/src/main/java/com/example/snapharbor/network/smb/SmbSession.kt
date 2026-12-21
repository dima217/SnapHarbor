package com.example.snapharbor.network.smb

object SmbSession {
    private var context: SmbContext? = null

    val smbContext: SmbContext
        get() = checkNotNull(context) {
            "SMB session is not initialized"
        }

    fun create() {
        if (context == null) {
            context = SmbContext()
        }
    }

    fun destroy() {
        context?.destroy()
        context = null
    }
}