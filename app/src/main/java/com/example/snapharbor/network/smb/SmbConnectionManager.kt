package com.example.snapharbor.network.smb

enum class SmbConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class SmbConnectionConfig(
    val server: String,
    val share: String,
    val username: String,
    val password: String
)

class SmbConnectionManager(private val smbContext: SmbContext) {
    private val contextHandle = smbContext.contextHandle

    var state: SmbConnectionState =
        SmbConnectionState.DISCONNECTED
        private set

    fun connect(config: SmbConnectionConfig) : Int {

        if (!smbContext.isCreated) {
            state = SmbConnectionState.ERROR
            return -1;
        }

        state = SmbConnectionState.CONNECTING

        val result = smbContext.nativeBridge.nativeConnectShare(
            contextHandle = contextHandle,
            server = config.server,
            share = config.share,
            username = config.username,
            password = config.password
        )

        state = if (result == 0) {
            SmbConnectionState.CONNECTED
        } else {
            SmbConnectionState.ERROR
        }

        return result;
    }

    private fun destroyConnection() {
        smbContext.destroy()
        state = SmbConnectionState.DISCONNECTED
    }
}