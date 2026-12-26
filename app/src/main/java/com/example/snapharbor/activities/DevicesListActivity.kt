package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import com.example.snapharbor.R
import com.example.snapharbor.activities.plugins.WindowDragger
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.databinding.ActivityServerListBinding
import com.example.snapharbor.network.nsd.ServerInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DevicesListActivity : Activity() {
    private lateinit var listContentHost: ViewGroup

    private lateinit var context: Context

    private var windowDragger: WindowDragger? = null

    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var binding: ActivityServerListBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityServerListBinding.inflate(layoutInflater)

        setContentView(binding.root)

        listContentHost = binding.computerListHost

        windowDragger = WindowDragger(
            this,
            findViewById(binding.dragHandle.id)
        )

        window.setLayout(
            (340 * resources.displayMetrics.density).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        window.setGravity(android.view.Gravity.CENTER)

        context = applicationContext

        uiScope.launch {
            val servers = withContext(Dispatchers.IO) {
                ServerConfig.getServersList(applicationContext)
            }

            renderList(servers)
        }

        uiScope.launch {
            ServerConfig.servers.collect { servers ->
                renderList(servers)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun renderList(servers: List<ServerInfo>) {
        listContentHost.removeAllViews()

        findViewById<View>(R.id.closeButton).setOnClickListener {
            finish()
        }

        binding.computerListEmpty.visibility =
            if (servers.isEmpty()) View.VISIBLE else View.GONE

        servers.forEach { server ->

            val item = layoutInflater.inflate(
                R.layout.item_server,
                listContentHost,
                false
            )

            item.findViewById<TextView>(R.id.serverName).text =
                server.name

            item.findViewById<TextView>(R.id.serverAddress).text =
                "${server.host}:${server.port}"

            item.findViewById<TextView>(R.id.serverSmbAuth).apply {
                setOnClickListener {
                    openSmbAuthActivity(server)
                }
            }

            item.findViewById<ImageButton>(R.id.serverRemoveButton).apply {
                setOnClickListener {
                    uiScope.launch {
                        ServerConfig.removeServerFromList(context, server)
                    }
                }
            }

            listContentHost.addView(item)
        }
    }

    private fun openSmbAuthActivity(device: ServerInfo) {
        startActivity(
            Intent(this, SmbAuthActivity::class.java).apply {
                putExtra(SmbAuthActivity.DEVICE_HOST, device.host)
            }
        )
    }

    override fun onDestroy() {
        uiScope.coroutineContext.cancel()
        super.onDestroy()
    }
}