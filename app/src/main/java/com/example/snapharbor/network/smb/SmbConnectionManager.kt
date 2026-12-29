package com.example.snapharbor.network.smb

import com.example.snapharbor.jni.callbacks.SmbConnectCallback
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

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

data class SmbConnectResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val code: Int = 0
)

class SmbConnectionManager(
    private val smbContext: SmbContext
) {
    private val contextHandle = smbContext.contextHandle

    @Volatile
    var state = SmbConnectionState.DISCONNECTED
        private set

    fun connect(config: SmbConnectionConfig): Int {

        if (!smbContext.isCreated) {
            state = SmbConnectionState.ERROR
            return -1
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

        return result
    }

    suspend fun connectAsync(
        config: SmbConnectionConfig
    ): SmbConnectResult {

        if (!smbContext.isCreated) {
            state = SmbConnectionState.ERROR

            return SmbConnectResult(
                success = false,
                errorMessage = "SMB context is not created",
                code = -1
            )
        }

        if (state == SmbConnectionState.CONNECTED) {
            return SmbConnectResult(success = true, code = 0)
        }

        state = SmbConnectionState.CONNECTING

        return try {
            val result = suspendCancellableCoroutine { continuation ->

                val completed = AtomicBoolean(false)

                val callback = object : SmbConnectCallback {
                    override fun onConnectResult(
                        success: Boolean,
                        errorMessage: String?
                    ) {
                        if (!completed.compareAndSet(false, true)) {
                            return
                        }

                        if (continuation.isActive) {
                            continuation.resume(
                                SmbConnectResult(
                                    success = success,
                                    errorMessage = errorMessage,
                                    code = if (success) 0 else -1
                                )
                            )
                        }
                    }
                }

                val startResult =
                    smbContext.nativeBridge.nativeConnectShareAsync(
                        contextHandle = contextHandle,
                        server = config.server,
                        share = config.share,
                        username = config.username,
                        password = config.password,
                        callback = callback
                    )

                if (startResult < 0 &&
                    completed.compareAndSet(false, true)
                ) {
                    if (continuation.isActive) {
                        continuation.resume(
                            SmbConnectResult(
                                success = false,
                                errorMessage = "Failed to start connection",
                                code = startResult
                            )
                        )
                    }
                }
            }

            state = if (result.success) {
                SmbConnectionState.CONNECTED
            } else {
                SmbConnectionState.ERROR
            }

            result

        } catch (e: Exception) {
            state = SmbConnectionState.ERROR
            throw e
        }
    }

    private fun destroyConnection() {
        smbContext.destroy()
        state = SmbConnectionState.DISCONNECTED
    }
}
