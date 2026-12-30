package com.example.snapharbor.config

import android.content.Context
import com.example.snapharbor.network.nsd.ServerInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ServerConfig {

    private var _servers = MutableStateFlow<List<ServerInfo>>(emptyList())

    val servers: StateFlow<List<ServerInfo>> =
        _servers.asStateFlow()

    private const val PREFS_NAME = "server_config"

    private const val KEY_NAME = "server_name"
    private const val KEY_SERVERS_LIST = "servers_list"
    private const val KEY_HOST = "server_host"

    const val SECRET = "YHE8yfiJHYto5Ff0P4V54Gfnok3iblUokq4KoOeuR7V9AkbPN4"

    private const val KEY_PORT = "server_port"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun refreshServers(context: Context) {
        val appContext = context.applicationContext

        withContext(Dispatchers.IO) {
            _servers.value = getServersList(appContext)
        }
    }

    fun getServersList(context: Context): List<ServerInfo> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonString = prefs.getString(KEY_SERVERS_LIST, null) ?: return emptyList()

        val list = json.decodeFromString<List<ServerInfo>>(jsonString)

        _servers.value = list

        return try {
            json.decodeFromString<List<ServerInfo>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getCurrentServer(context: Context) : ServerInfo? {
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

    fun setCurrentServer(context: Context, server: ServerInfo) {
        val serversList = getServersList(context).toMutableList();

        if (serversList.any { it.host != server.host && it.port != server.port}) {
            return
        }

        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY_NAME, server.name)
            .putString(KEY_HOST, server.host)
            .putInt(KEY_PORT, server.port)
            .apply()
    }

    fun saveToListServer(context: Context, server: ServerInfo) {
        val currentList = getServersList(context).toMutableList();

        currentList.removeAll { it.host == server.host && it.port == server.port }
        currentList.add(server);

        val jsonString =  json.encodeToString(currentList);
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit().putString(KEY_SERVERS_LIST, jsonString).apply();

        _servers.value = currentList
    }

    suspend fun removeServerFromList(context: Context, server: ServerInfo) {
        val appContext = context.applicationContext

        withContext(Dispatchers.IO) {

            val currentList = getServersList(appContext).toMutableList()

            currentList.removeAll {
                it.host == server.host && it.port == server.port
            }

            val currentServer = getCurrentServer(context)

            val prefs = context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            )

            val editor = prefs.edit()

            _servers.value = currentList;

            val jsonString = json.encodeToString(currentList)
            editor.putString(KEY_SERVERS_LIST, jsonString)

            if (currentServer?.host == server.host &&
                currentServer.port == server.port
            ) {
                clearCurrentServer(context)
            }

            editor.apply()
        }
    }

    fun clearCurrentServer(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_NAME)
            .remove(KEY_HOST)
            .remove(KEY_PORT)
            .apply()
    }

    fun writeList(context: Context, list: List<ServerInfo>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SERVERS_LIST, json.encodeToString(list))
            .apply()
        _servers.value = list
    }
}
