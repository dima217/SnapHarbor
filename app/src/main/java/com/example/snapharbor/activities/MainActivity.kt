package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.snapharbor.R
import com.example.snapharbor.jni.NativeBridge
import com.example.snapharbor.services.ScreenshotService
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.databinding.ActivityOverlayBinding
import com.example.snapharbor.databinding.PanelHomeBinding
import com.example.snapharbor.databinding.PanelComputersBinding
import com.example.snapharbor.network.controllers.ServerDiscoveryController
import com.example.snapharbor.network.nsd.ServerInfo
import com.example.snapharbor.network.server.ServerAvailabilityChecker
import com.example.snapharbor.activities.ui.animations.finishWithExitAnimation
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    // ---------------------------------------------------------
    // VIEW BINDING
    // ---------------------------------------------------------

    private lateinit var binding: ActivityOverlayBinding

    private var homeBinding: PanelHomeBinding? = null
    private var computersBinding: PanelComputersBinding? = null

    // ---------------------------------------------------------
    // NETWORK
    // ---------------------------------------------------------

    private var serverDiscoveryController: ServerDiscoveryController? = null
    private var availabilityJob: Job? = null

    private val uiScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val availabilityChecker by lazy {
        ServerAvailabilityChecker(this)
    }

    // ---------------------------------------------------------
    // ACTIVITY LIFECYCLE
    // ---------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val nativeBridge = NativeBridge()
        val version = nativeBridge.nativeVersion()

        Log.d("NativeBridge", version)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.setGravity(
            Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
        )

        setFinishOnTouchOutside(true)

        binding = ActivityOverlayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyFullWidthWindow()

        setupOverlay()

        showHome()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyFullWidthWindow()
    }

    override fun onResume() {
        super.onResume()

        bindHome()
        startAvailabilityWatch()
    }

    override fun onPause() {
        availabilityJob?.cancel()
        availabilityJob = null

        super.onPause()
    }

    override fun onDestroy() {
        stopServerDiscovery()

        availabilityJob?.cancel()
        uiScope.cancel()

        homeBinding = null
        computersBinding = null

        super.onDestroy()
    }

    // ---------------------------------------------------------
    // OVERLAY
    // ---------------------------------------------------------

    private fun setupOverlay() = with(binding) {

        swipeDismiss.dismissTarget = panel

        swipeDismiss.onDismiss = {
            closeWidget()
        }

        closeButton.setOnClickListener {
            swipeDismiss.dismiss(panel)
        }

        panel.setOnApplyWindowInsetsListener { view, insets ->

            val bottom = if (Build.VERSION.SDK_INT >= 30) {
                insets.getInsets(
                    WindowInsets.Type.systemBars()
                ).bottom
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
    }

    private fun applyFullWidthWindow() {
        window.setGravity(
            Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
        )

        window.setLayout(
            resources.displayMetrics.widthPixels,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun closeWidget() {
        finishWithExitAnimation(
            exitAnimation = R.anim.overlay_exit,
            removeTask = true
        )
    }

    // ---------------------------------------------------------
    // HOME
    // ---------------------------------------------------------

    private fun showHome() {
        stopServerDiscovery()

        val home = homeBinding ?: PanelHomeBinding.inflate(
            layoutInflater,
            binding.contentHost,
            false
        ).also { home ->

            home.chooseComputerButton.setOnClickListener {
                showComputers()
            }

            home.disconnectButton.setOnClickListener {
                disconnectDevice()
            }

            home.toggleMonitoringButton.setOnClickListener {
                if (ScreenshotService.isRunning) {
                    stopMonitoring()
                } else {
                    startMonitoring()
                }
            }

            home.openQueueButton.setOnClickListener {
                openQueue()
            }

            home.manageComputersButton.setOnClickListener {
                openDevicesList()
            }

            homeBinding = home
        }

        binding.contentHost.removeAllViews()
        binding.contentHost.addView(home.root)

        bindHome()
        startAvailabilityWatch()
    }

    private fun openQueue() {
        startActivity(
            Intent(this, QueueActivity::class.java)
        )
    }

    private fun openDevicesList() {

        serverDiscoveryController?.discoverAndUpdateExistServers();

        startActivity(
            Intent(this, DevicesListActivity::class.java)
        )
    }

    // ---------------------------------------------------------
    // SERVER AVAILABILITY
    // ---------------------------------------------------------

    private fun startAvailabilityWatch() {
        availabilityJob?.cancel()

        availabilityJob = uiScope.launch {
            while (isActive) {
                refreshConnectionBanner()
                delay(3_000)
            }
        }
    }

    private suspend fun refreshConnectionBanner() {
        val home = homeBinding ?: return

        if (home.root.parent == null) return

        val server = ServerConfig.getCurrentServer(this)

        if (server == null) {
            home.connectionLostCard.visibility = View.GONE
            return
        }

        val available = withContext(Dispatchers.IO) {
            availabilityChecker.isAvailable()
        }

        home.connectionLostCard.visibility =
            if (available) View.GONE else View.VISIBLE
    }

    // ---------------------------------------------------------
    // HOME UI
    // ---------------------------------------------------------

    @SuppressLint("SetTextI18n")
    private fun bindHome(runningOverride: Boolean? = null) {
        val home = homeBinding ?: return

        val server = ServerConfig.getCurrentServer(this)
        val running = runningOverride ?: ScreenshotService.isRunning

        with(home) {

            statusTitle.setText(
                if (running) R.string.status_monitoring
                else R.string.status_idle
            )

            statusHint.setText(
                if (running) R.string.status_running_hint
                else R.string.status_idle_hint
            )

            statusDot.setBackgroundResource(
                R.drawable.bg_status_dot_idle
            )

            toggleMonitoringButton.apply {

                setText(
                    if (running) R.string.stop_monitoring
                    else R.string.start_monitoring
                )

                backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(
                        this@MainActivity,
                        if (running) R.color.panel_elevated
                        else R.color.accent_green
                    )
                )

                setTextColor(
                    ContextCompat.getColor(
                        this@MainActivity,
                        if (running) R.color.accent_green
                        else R.color.text_on_green
                    )
                )

                if (running) {
                    strokeWidth =
                        (1.5f * resources.displayMetrics.density).toInt()

                    strokeColor = ContextCompat.getColorStateList(
                        this@MainActivity,
                        R.color.accent_green
                    )
                } else {
                    strokeWidth = 0
                }
            }

            if (server == null) {

                deviceName.setText(R.string.no_computer)
                deviceAddress.setText(R.string.no_computer_hint)

                chooseComputerButton.setText(
                    R.string.choose_computer
                )

                disconnectButton.visibility = View.GONE

            } else {

                deviceName.text = server.name
                deviceAddress.text = "${server.host}:${server.port}"

                chooseComputerButton.setText(
                    R.string.change_computer
                )

                disconnectButton.visibility = View.VISIBLE
            }
        }
    }

    // ---------------------------------------------------------
    // COMPUTER SELECTION
    // ---------------------------------------------------------

    private fun showComputers() {

        val computers = computersBinding
            ?: PanelComputersBinding.inflate(
                layoutInflater,
                binding.contentHost,
                false
            ).also { computers ->

                computersBinding = computers

                computers.backButton.setOnClickListener {
                    showHome()
                }
            }

        binding.contentHost.removeAllViews()
        binding.contentHost.addView(computers.root)

        setupServerDiscovery(computers)
    }

    private fun setupServerDiscovery(
        computers: PanelComputersBinding
    ) {
        if (serverDiscoveryController != null) {
            serverDiscoveryController?.startServerDiscovery()
            return
        }

        serverDiscoveryController = ServerDiscoveryController(
            activity = this,
            statusText = computers.discoveryStatus,
            serversContainer = computers.serversContainer,
            refreshButton = computers.refreshButton
        ) { server ->
            connectToServer(server)
        }
    }

    private fun stopServerDiscovery() {
        serverDiscoveryController?.destroy()
        serverDiscoveryController = null
    }

    private fun connectToServer(server: ServerInfo) {
        val wasRunning = ScreenshotService.isRunning

        if (wasRunning) {
            stopMonitoring()
            startMonitoring()
        }

        showHome()
    }

    // ---------------------------------------------------------
    // CONNECTION
    // ---------------------------------------------------------

    private fun disconnectDevice() {
        val intent = Intent(
            this,
            ScreenshotService::class.java
        ).apply {
            action = ScreenshotService.ACTION_DISCONNECT
        }

        startService(intent)

        ServerConfig.clearCurrentServer(this)

        bindHome(runningOverride = false)
    }

    // ---------------------------------------------------------
    // MONITORING
    // ---------------------------------------------------------

    private fun startMonitoring() {
        val server = ServerConfig.getCurrentServer(this)

        if (server == null) {
            showComputers()
            return
        }

        val intent = Intent(
            this,
            ScreenshotService::class.java
        ).apply {
            action = ScreenshotService.ACTION_START
        }

        ContextCompat.startForegroundService(this, intent)

        bindHome(runningOverride = true)
    }

    private fun stopMonitoring() {
        val intent = Intent(
            this,
            ScreenshotService::class.java
        ).apply {
            action = ScreenshotService.ACTION_STOP
        }

        startService(intent)

        bindHome(runningOverride = false)
    }
}