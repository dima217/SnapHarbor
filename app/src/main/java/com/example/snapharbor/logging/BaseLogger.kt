
package com.example.snapharbor.logging

import com.example.snapharbor.logging.types.LogEntry
import com.example.snapharbor.logging.types.LogLevel

abstract class BaseLogger {

    protected abstract fun write(logEntry: LogEntry)

    fun verbose(tag: String, message: String) {
        write(
            LogEntry(
                level = LogLevel.VERBOSE,
                tag = tag,
                message = message
            )
        )
    }

    fun debug(tag: String, message: String) {
        write(
            LogEntry(
                level = LogLevel.DEBUG,
                tag = tag,
                message = message
            )
        )
    }

    fun info(tag: String, message: String) {
        write(
            LogEntry(
                level = LogLevel.INFO,
                tag = tag,
                message = message
            )
        )
    }

    fun warn(
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        write(
            LogEntry(
                level = LogLevel.WARN,
                tag = tag,
                message = message,
                throwable = throwable
            )
        )
    }

    fun error(
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        write(
            LogEntry(
                level = LogLevel.ERROR,
                tag = tag,
                message = message,
                throwable = throwable
            )
        )
    }

    fun fatal(
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        write(
            LogEntry(
                level = LogLevel.FATAL,
                tag = tag,
                message = message,
                throwable = throwable
            )
        )
    }
}
