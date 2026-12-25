package com.example.snapharbor.network.smb

import com.example.snapharbor.jni.callbacks.SmbListFilesCallback
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class SmbGrepFileResult(
    val files: Array<SmbFileInfo>?,
    val errorMessage: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SmbGrepFileResult

        if (files != null) {
            if (other.files == null) return false
            if (!files.contentEquals(other.files)) return false
        } else if (other.files != null) return false
        if (errorMessage != other.errorMessage) return false

        return true
    }

    override fun hashCode(): Int {
        var result = files?.contentHashCode() ?: 0
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        return result
    }
}

class SmbDataManager(private val smbContext: SmbContext) {
    private val contextHandle = smbContext.contextHandle;

    suspend fun loadFiles(path: String) : SmbGrepFileResult {
        return try {

            val result = suspendCancellableCoroutine { continuation ->

                val completed = AtomicBoolean(false)

                val callback = object : SmbListFilesCallback {
                    override fun onListFilesResult(
                        success: Boolean,
                        errorMessage: String?,
                        files: Array<SmbFileInfo>?
                    ) {
                        if (!completed.compareAndSet(false, true)) {
                            return;
                        }

                        if (continuation.isActive) {
                            continuation.resume(SmbGrepFileResult(files, errorMessage))
                        }
                    }
                }

                val startResult = smbContext.nativeBridge.nativeListFiles(contextHandle, path, callback)

                if (startResult < 0 && completed.compareAndSet(false, true)) {
                    if (continuation.isActive) {
                        continuation.resume(SmbGrepFileResult(null, "Failed to load files"))
                    }
                }
            }
            result;
        } catch (e: Exception) {
            throw e
        }
    }
}