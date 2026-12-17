
package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.snapharbor.NativeBridge
import com.example.snapharbor.R
import com.example.snapharbor.ScreenshotService
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.databinding.PanelHomeBinding
import com.example.snapharbor.network.controllers.ServerDiscoveryController
import com.example.snapharbor.network.nsd.ServerInfo
import com.example.snapharbor.network.server.ServerAvailabilityChecker
import com.example.snapharbor.ui.SwipeDismissLayout
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var swipeDismiss: SwipeDismissLayout
    private lateinit var panel: View
    private lateinit var contentHost: ViewGroup

    private var homeBinding: PanelHomeBinding? = null
    private var computersView: View? = null

    private var serverDiscoveryController: ServerDiscoveryController? = null
    private var availabilityJob: Job? = null

    private val uiScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val availabilityChecker by lazy {
        ServerAvailabilityChecker(this)
    }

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

        setContentView(R.layout.activity_overlay)
        applyFullWidthWindow()

        swipeDismiss = findViewById(R.id.swipeDismiss)
        panel = findViewById(R.id.panel)
        contentHost = findViewById(R.id.contentHost)

        swipeDismiss.dismissTarget = panel
        swipeDismiss.onDismiss = {
            closeWidget()
        }

        findViewById<ImageButton>(R.id.closeButton).setOnClickListener {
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

        showHome()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyFullWidthWindow()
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
        computersView = null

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
        }
    }

    // ---------------------------------------------------------
    // HOME
    // ---------------------------------------------------------

    private fun showHome() {
        stopServerDiscovery()

        val binding = homeBinding ?: PanelHomeBinding.inflate(
            layoutInflater,
            contentHost,
            false
        ).also { binding ->

            binding.chooseComputerButton.setOnClickListener {
                showComputers()
            }

            binding.disconnectButton.setOnClickListener {
                disconnectDevice()
            }

            binding.toggleMonitoringButton.setOnClickListener {
                if (ScreenshotService.isRunning) {
                    stopMonitoring()
                } else {
                    startMonitoring()
                }
            }

            binding.openQueueButton.setOnClickListener {
                openQueue()
            }

            homeBinding = binding
        }

        contentHost.removeAllViews()
        contentHost.addView(binding.root)

        bindHome()
        startAvailabilityWatch()
    }

    private fun openQueue() {
        startActivity(
            Intent(this, QueueActivity::class.java)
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
        val binding = homeBinding ?: return

        if (binding.root.parent == null) return

        val server = ServerConfig.getServer(this)

        if (server == null) {
            binding.connectionLostCard.visibility = View.GONE
            return
        }

        val available = withContext(Dispatchers.IO) {
            availabilityChecker.isAvailable()
        }

        binding.connectionLostCard.visibility =
            if (available) View.GONE else View.VISIBLE
    }

    // ---------------------------------------------------------
    // HOME UI
    // ---------------------------------------------------------

    @SuppressLint("SetTextI18n")
    private fun bindHome(runningOverride: Boolean? = null) {
        val binding = homeBinding ?: return

        val server = ServerConfig.getServer(this)
        val running = runningOverride ?: ScreenshotService.isRunning

        with(binding) {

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
        val view = computersView ?: layoutInflater.inflate(
            R.layout.panel_computers,
            contentHost,
            false
        ).also {

            computersView = it

            it.findViewById<MaterialButton>(
                R.id.backButton
            ).setOnClickListener {
                showHome()
            }
        }

        contentHost.removeAllViews()
        contentHost.addView(view)

        setupServerDiscovery(view)
    }

    private fun setupServerDiscovery(view: View) {
        if (serverDiscoveryController != null) {
            serverDiscoveryController?.startServerDiscovery()
            return
        }

        serverDiscoveryController = ServerDiscoveryController(
            activity = this,

            statusText = view.findViewById(
                R.id.discoveryStatus
            ),

            serversContainer = view.findViewById(
                R.id.serversContainer
            ),

            refreshButton = view.findViewById(
                R.id.refreshButton
            )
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

        ServerConfig.clearServer(this)

        bindHome(runningOverride = false)
    }

    // ---------------------------------------------------------
    // MONITORING
    // ---------------------------------------------------------

    private fun startMonitoring() {
        val server = ServerConfig.getServer(this)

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
