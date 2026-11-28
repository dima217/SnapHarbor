package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.nsd.ServerDiscovery
import com.example.snapharbor.network.nsd.ServerInfo

class ServerSelectionActivity : Activity() {

    private lateinit var discovery: ServerDiscovery

    private lateinit var statusText: TextView
    private lateinit var serversContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        discovery = ServerDiscovery(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "Выбор компьютера"
            textSize = 24f
        }

        statusText = TextView(this).apply {
            text = "Поиск компьютеров в сети..."
            textSize = 16f
            setPadding(0, 24, 0, 16)
        }

        serversContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scrollView = ScrollView(this).apply {
            addView(serversContainer)
        }

        val refreshButton = Button(this).apply {
            text = "Обновить список"

            setOnClickListener {
                startServerDiscovery()
            }
        }

        val backButton = Button(this).apply {
            text = "Назад"

            setOnClickListener {
                finish()
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        layout.addView(refreshButton)
        layout.addView(backButton)

        setContentView(layout)

        startServerDiscovery()
    }

    private fun startServerDiscovery() {
        discovery.stopDiscovery()

        statusText.text = "Поиск компьютеров в сети..."
        serversContainer.removeAllViews()

        discovery.startDiscovery { servers ->
            runOnUiThread {
                displayServers(servers)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun displayServers(servers: List<ServerInfo>) {
        serversContainer.removeAllViews()

        if (servers.isEmpty()) {
            statusText.text = "Компьютеры пока не найдены"
            return
        }

        statusText.text = "Найдено компьютеров: ${servers.size}"

        val selectedServer = ServerConfig.getServer(this)

        servers.forEach { server ->

            val isSelected =
                selectedServer?.host == server.host &&
                        selectedServer.port == server.port

            val serverButton = Button(this).apply {
                text = buildString {
                    append(server.name)
                    append("\n")
                    append("${server.host}:${server.port}")

                    if (isSelected) {
                        append("\n✓ Выбран")
                    } else {
                        append("\nНажмите, чтобы выбрать")
                    }
                }

                gravity = Gravity.CENTER_VERTICAL

                setOnClickListener {
                    ServerConfig.saveServer(
                        this@ServerSelectionActivity,
                        server
                    )

                    finish()
                }
            }

            serversContainer.addView(
                serverButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 12
                }
            )
        }
    }

    override fun onDestroy() {
        discovery.stopDiscovery()
        super.onDestroy()
    }
}
