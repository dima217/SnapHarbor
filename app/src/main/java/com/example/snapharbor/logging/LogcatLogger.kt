
package com.example.snapharbor.logging

import android.util.Log
import com.example.snapharbor.logging.types.LogEntry
import com.example.snapharbor.logging.types.LogLevel

class LogcatLogger : BaseLogger() {

    override fun write(logEntry: LogEntry) {
        val tag = logEntry.tag
        val message = logEntry.message
        val throwable = logEntry.throwable

        when (logEntry.level) {
            LogLevel.VERBOSE ->
                Log.v(tag, message, throwable)

            LogLevel.DEBUG ->
                Log.d(tag, message, throwable)

            LogLevel.INFO ->
                Log.i(tag, message, throwable)

            LogLevel.WARN ->
                Log.w(tag, message, throwable)

            LogLevel.ERROR ->
                Log.e(tag, message, throwable)

            LogLevel.FATAL ->
                Log.wtf(tag, message, throwable)
        }
    }
}
