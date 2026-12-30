package com.example.snapharbor.network.controllers

import android.annotation.SuppressLint
import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.example.snapharbor.R
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.nsd.ServerDiscovery
import com.example.snapharbor.network.nsd.ServerInfo
import com.google.android.material.button.MaterialButton

class ServerDiscoveryController(
    private val activity: Activity,
    private val statusText: TextView,
    private val serversContainer: LinearLayout,
    refreshButton: MaterialButton,
    private val onServerSelected: (ServerInfo) -> Unit = {}
) {
    private val appContext = activity.applicationContext

    private val discovery = ServerDiscovery(activity)

    private val inflater = LayoutInflater.from(activity)

    private var isDestroyed = false

    init {
        refreshButton.setOnClickListener {
            startServerDiscovery()
        }

        startServerDiscovery()
    }

    fun startServerDiscovery() {
        if (isDestroyed) return

        discovery.stopDiscovery()

        statusText.setText(R.string.searching)
        serversContainer.removeAllViews()

        discovery.startDiscovery { servers ->
            activity.runOnUiThread {
                if (!isDestroyed) {
                    displayServers(servers)
                }
            }
        }
    }

    fun discoverAndUpdateExistServers() {
        // TODO: List of listeners preferred
        discovery.stopDiscovery()

        discovery.startDiscovery { servers ->
            updateServersData(servers)
        }
    }

    private fun updateServersData(servers: List<ServerInfo>) {
        if (servers.isEmpty()) return

        val discoveredByName = servers.associateBy { it.name }

        val stored = ServerConfig.getServersList(activity)
        if (stored.isEmpty()) {
            return
        }

        var changed = false
        val updated = stored.map { saved ->
            val fresh = discoveredByName[saved.name]
            if (fresh != null && (fresh.host != saved.host || fresh.port != saved.port)) {
                changed = true
                saved.copy(host = fresh.host, port = fresh.port)
            } else {
                saved
            }
        }

        if (changed) {
            ServerConfig.writeList(appContext, updated)

            val current = ServerConfig.getCurrentServer(appContext)
            if (current != null) {
                val freshCurrent = updated.firstOrNull {
                    it.name == current.name && it.port == current.port
                }
                if (freshCurrent != null && freshCurrent.host != current.host) {
                    ServerConfig.setCurrentServer(appContext, freshCurrent)
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun displayServers(servers: List<ServerInfo>) {
        if (isDestroyed) return

        serversContainer.removeAllViews()

        if (servers.isEmpty()) {
            statusText.setText(R.string.computers_not_found)
            return
        }

        statusText.text = activity.getString(
            R.string.computers_found,
            servers.size
        )

        val selected = ServerConfig.getCurrentServer(activity)

        servers.forEach { server ->

            val item = inflater.inflate(
                R.layout.item_server,
                serversContainer,
                false
            )

            val isSelected =
                selected?.host == server.host &&
                        selected.port == server.port

            item.findViewById<TextView>(
                R.id.serverName
            ).text = server.name

            item.findViewById<TextView>(
                R.id.serverAddress
            ).text = "${server.host}:${server.port}"

            val badge = item.findViewById<TextView>(
                R.id.serverBadge
            )

            item.findViewById<TextView>(R.id.serverSmbAuth).apply {
                visibility = View.GONE
            }

            item.findViewById<ImageButton>(R.id.serverRemoveButton).apply {
                visibility = View.GONE
            }

            if (isSelected) {
                badge.visibility = View.VISIBLE
                item.setBackgroundResource(
                    R.drawable.bg_server_item_selected
                )
            } else {
                badge.visibility = View.GONE
                item.setBackgroundResource(
                    R.drawable.bg_server_item
                )
            }

            item.setOnClickListener {
                if (isDestroyed) return@setOnClickListener

                ServerConfig.saveToListServer(activity, server)
                ServerConfig.setCurrentServer(activity, server)

                onServerSelected(server)
            }

            serversContainer.addView(item)
        }
    }

    fun destroy() {
        if (isDestroyed) return

        isDestroyed = true
        discovery.stopDiscovery()
    }
}
