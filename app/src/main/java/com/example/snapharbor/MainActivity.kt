package com.example.snapharbor

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.nsd.ServerDiscovery
import com.example.snapharbor.network.nsd.ServerInfo
import com.example.snapharbor.ui.SwipeDismissLayout
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var swipeDismiss: SwipeDismissLayout
    private lateinit var panel: View
    private lateinit var contentHost: ViewGroup

    private var homeView: View? = null
    private var computersView: View? = null
    private var discovery: ServerDiscovery? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setGravity(Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
        setFinishOnTouchOutside(true)
        setContentView(R.layout.activity_overlay)
        applyFullWidthWindow()

        swipeDismiss = findViewById(R.id.swipeDismiss)
        panel = findViewById(R.id.panel)
        contentHost = findViewById(R.id.contentHost)

        swipeDismiss.dismissTarget = panel
        swipeDismiss.onDismiss = { closeWidget() }

        findViewById<ImageButton>(R.id.closeButton).setOnClickListener {
            swipeDismiss.dismiss(panel)
        }

        panel.setOnApplyWindowInsetsListener { view, insets ->
            val bottom = if (Build.VERSION.SDK_INT >= 30) {
                insets.getInsets(WindowInsets.Type.systemBars()).bottom
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetBottom
            }
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                (20 * resources.displayMetrics.density).toInt() + bottom
            )
            insets
        }

        showHome()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyFullWidthWindow()
    }

    private fun applyFullWidthWindow() {
        window.setGravity(Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
        window.setLayout(
            resources.displayMetrics.widthPixels,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onResume() {
        super.onResume()
        bindHome()
    }

    override fun onDestroy() {
        discovery?.stopDiscovery()
        super.onDestroy()
    }

    private fun closeWidget() {
        finishAndRemoveTask()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                0,
                R.anim.overlay_exit
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, R.anim.overlay_exit)
        }    }

    private fun showHome() {
        discovery?.stopDiscovery()
        val view = homeView ?: layoutInflater.inflate(R.layout.panel_home, contentHost, false).also {
            homeView = it
            it.findViewById<MaterialButton>(R.id.chooseComputerButton).setOnClickListener {
                showComputers()
            }
            it.findViewById<MaterialButton>(R.id.disconnectButton).setOnClickListener {
                disconnectDevice()
            }
            it.findViewById<MaterialButton>(R.id.toggleMonitoringButton).setOnClickListener {
                if (ScreenshotService.isRunning) {
                    stopMonitoring()
                } else {
                    startMonitoring()
                }
            }
        }
        contentHost.removeAllViews()
        contentHost.addView(view)
        bindHome()
    }

    @SuppressLint("SetTextI18n")
    private fun bindHome(runningOverride: Boolean? = null) {
        val view = homeView ?: return
        val server = ServerConfig.getServer(this)
        val running = runningOverride ?: ScreenshotService.isRunning

        val statusTitle = view.findViewById<TextView>(R.id.statusTitle)
        val statusHint = view.findViewById<TextView>(R.id.statusHint)
        val statusDot = view.findViewById<View>(R.id.statusDot)
        val deviceName = view.findViewById<TextView>(R.id.deviceName)
        val deviceAddress = view.findViewById<TextView>(R.id.deviceAddress)
        val chooseButton = view.findViewById<MaterialButton>(R.id.chooseComputerButton)
        val disconnectButton = view.findViewById<MaterialButton>(R.id.disconnectButton)
        val toggleButton = view.findViewById<MaterialButton>(R.id.toggleMonitoringButton)

        if (running) {
            statusTitle.setText(R.string.status_monitoring)
            statusHint.setText(R.string.status_running_hint)
            statusDot.setBackgroundResource(R.drawable.bg_status_dot)
            toggleButton.setText(R.string.stop_monitoring)
            toggleButton.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.panel_elevated))
            toggleButton.setTextColor(ContextCompat.getColor(this, R.color.accent_green))
            toggleButton.strokeWidth = (1.5f * resources.displayMetrics.density).toInt()
            toggleButton.strokeColor = ContextCompat.getColorStateList(this, R.color.accent_green)
        } else {
            statusTitle.setText(R.string.status_idle)
            statusHint.setText(R.string.status_idle_hint)
            statusDot.setBackgroundResource(R.drawable.bg_status_dot_idle)
            toggleButton.setText(R.string.start_monitoring)
            toggleButton.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent_green))
            toggleButton.setTextColor(ContextCompat.getColor(this, R.color.text_on_green))
            toggleButton.strokeWidth = 0
        }

        if (server == null) {
            deviceName.setText(R.string.no_computer)
            deviceAddress.setText(R.string.no_computer_hint)
            chooseButton.setText(R.string.choose_computer)
            disconnectButton.visibility = View.GONE
        } else {
            deviceName.text = server.name
            deviceAddress.text = "${server.host}:${server.port}"
            chooseButton.setText(R.string.change_computer)
            disconnectButton.visibility = View.VISIBLE
        }
    }

    private fun showComputers() {
        val view = computersView ?: layoutInflater.inflate(
            R.layout.panel_computers,
            contentHost,
            false
        ).also {
            computersView = it
            it.findViewById<MaterialButton>(R.id.backButton).setOnClickListener {
                showHome()
            }
            it.findViewById<MaterialButton>(R.id.refreshButton).setOnClickListener {
                startServerDiscovery()
            }
        }
        contentHost.removeAllViews()
        contentHost.addView(view)
        startServerDiscovery()
    }

    private fun startServerDiscovery() {
        val view = computersView ?: return
        val status = view.findViewById<TextView>(R.id.discoveryStatus)
        val container = view.findViewById<LinearLayout>(R.id.serversContainer)

        discovery?.stopDiscovery()
        discovery = ServerDiscovery(this)

        status.setText(R.string.searching)
        container.removeAllViews()

        discovery?.startDiscovery { servers ->
            runOnUiThread {
                renderServers(servers)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun renderServers(servers: List<ServerInfo>) {
        val view = computersView ?: return
        val status = view.findViewById<TextView>(R.id.discoveryStatus)
        val container = view.findViewById<LinearLayout>(R.id.serversContainer)
        container.removeAllViews()

        if (servers.isEmpty()) {
            status.setText(R.string.computers_not_found)
            return
        }

        status.text = getString(R.string.computers_found, servers.size)
        val selected = ServerConfig.getServer(this)
        val inflater = LayoutInflater.from(this)

        servers.forEach { server ->
            val item = inflater.inflate(R.layout.item_server, container, false)
            val isSelected = selected?.host == server.host && selected.port == server.port

            item.findViewById<TextView>(R.id.serverName).text = server.name
            item.findViewById<TextView>(R.id.serverAddress).text =
                "${server.host}:${server.port}"

            val badge = item.findViewById<TextView>(R.id.serverBadge)
            if (isSelected) {
                badge.visibility = View.VISIBLE
                item.setBackgroundResource(R.drawable.bg_server_item_selected)
            } else {
                badge.visibility = View.GONE
                item.setBackgroundResource(R.drawable.bg_server_item)
            }

            item.setOnClickListener {
                connectToServer(server)
            }
            container.addView(item)
        }
    }

    private fun connectToServer(server: ServerInfo) {
        val wasRunning = ScreenshotService.isRunning
        if (wasRunning) {
            stopMonitoring()
        }
        ServerConfig.saveServer(this, server)
        if (wasRunning) {
            startMonitoring()
        }
        showHome()
    }

    private fun disconnectDevice() {
        val intent = Intent(this, ScreenshotService::class.java).apply {
            action = ScreenshotService.ACTION_DISCONNECT
        }
        startService(intent)
        ServerConfig.clearServer(this)
        bindHome(runningOverride = false)
    }

    private fun startMonitoring() {
        val server = ServerConfig.getServer(this)
        if (server == null) {
            showComputers()
            return
        }

        val intent = Intent(this, ScreenshotService::class.java).apply {
            action = ScreenshotService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
        bindHome(runningOverride = true)
    }

    private fun stopMonitoring() {
        val intent = Intent(this, ScreenshotService::class.java).apply {
            action = ScreenshotService.ACTION_STOP
        }
        startService(intent)
        bindHome(runningOverride = false)
    }
}
