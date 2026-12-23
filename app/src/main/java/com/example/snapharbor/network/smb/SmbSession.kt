package com.example.snapharbor.network.smb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

object SmbSession {

    private val mutex = Mutex()
    private val closing = AtomicBoolean(false)

    private var context: SmbContext? = null
    private var manager: SmbConnectionManager? = null

    suspend fun <T> connect(
        operation: suspend (SmbConnectionManager) -> T
    ): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(!closing.get()) {
                "SMB session is closing"
            }

            val currentManager = manager
                ?: run {
                    val newContext = SmbContext()

                    check(newContext.isCreated) {
                        "Failed to create SMB context"
                    }

                    val newManager = try {
                        SmbConnectionManager(newContext)
                    } catch (e: Exception) {
                        newContext.destroy()
                        throw e
                    }

                    context = newContext
                    manager = newManager
                    newManager
                }

            operation(currentManager)
        }
    }

    suspend fun <T> execute(operation: (SmbContext) -> T
    ) : T = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(!closing.get()) {
                "SMB session is closing"
            }

            val currentContext = checkNotNull(context) {
                "Connection has not established"
            }

            operation(currentContext)
        }
    }


    suspend fun disconnect() {
        if (!closing.compareAndSet(false, true)) {
            return
        }

        try {
            withContext(NonCancellable + Dispatchers.IO) {
                mutex.withLock {
                    context?.destroy()
                    manager = null
                    context = null
                }
            }
        } finally {
            closing.set(false)
        }
    }
}