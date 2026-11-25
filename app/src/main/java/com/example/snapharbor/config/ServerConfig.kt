package com.example.snapharbor.config

import android.content.Context
import com.example.snapharbor.network.nsd.ServerInfo

object ServerConfig {

    private const val PREFS_NAME = "server_config"

    private const val KEY_NAME = "server_name"
    private const val KEY_HOST = "server_host"

    const val SECRET = "YHE8yfiJHYto5Ff0P4V54Gfnok3iblUokq4KoOeuR7V9AkbPN4"

    private const val KEY_PORT = "server_port"

    fun saveServer(context: Context, server: ServerInfo) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY_NAME, server.name)
            .putString(KEY_HOST, server.host)
            .putInt(KEY_PORT, server.port)
            .apply()
    }

    fun getServer(context: Context): ServerInfo? {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val host = prefs.getString(KEY_HOST, null)
            ?: return null

        val name = prefs.getString(KEY_NAME, null)
            ?: return null

        val port = prefs.getInt(KEY_PORT, -1)

        if (port <= 0) return null

        return ServerInfo(
            name = name,
            host = host,
            port = port
        )
    }

    fun clearServer(context: Context) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit().clear().apply()
    }
}
