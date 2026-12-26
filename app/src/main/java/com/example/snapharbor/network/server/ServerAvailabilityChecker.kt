package com.example.snapharbor.network.server

import android.content.Context
import com.example.snapharbor.config.ServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class ServerCheckerResult(
    val success: Boolean
)

class ServerAvailabilityChecker(private val context: Context) : AvailabilityChecker {

    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        val currentServer = ServerConfig.getCurrentServer(context) ?: return@withContext false;
        Socket().use { socket ->
            try {
                socket.connect(InetSocketAddress(currentServer.host, currentServer.port), 2000)
                return@use true;
            } catch (_: Exception) {
                return@use false
            }
        }

    }

}