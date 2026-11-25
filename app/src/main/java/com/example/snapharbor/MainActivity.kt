package com.example.snapharbor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.snapharbor.activities.ServerSelectionActivity
import com.example.snapharbor.config.ServerConfig

class MainActivity : Activity() {

    private lateinit var selectedServerText: TextView
    private lateinit var contentLayout: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createMainScreen()
    }

    override fun onResume() {
        super.onResume()
        updateSelectedServer()
    }

    private fun createMainScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 0)
        }

        // Основная область экрана
        contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val title = TextView(this).apply {
            text = "SnapHarbor"
            textSize = 28f
        }

        selectedServerText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 32, 0, 32)
        }

        val startButton = Button(this).apply {
            text = "Начать мониторинг"
            setOnClickListener {
                startMonitoring()
            }
        }

        val stopButton = Button(this).apply {
            text = "Остановить мониторинг"
            setOnClickListener {
                stopMonitoring()
            }
        }

        contentLayout.addView(title)
        contentLayout.addView(selectedServerText)
        contentLayout.addView(startButton)
        contentLayout.addView(stopButton)

        // Нижняя панель навигации
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val monitoringButton = Button(this).apply {
            text = "Мониторинг"
            setOnClickListener {
                // Мы уже на главном экране
            }
        }

        val computerButton = Button(this).apply {
            text = "Компьютер"
            setOnClickListener {
                openServerSelection()
            }
        }

        bottomBar.addView(
            monitoringButton,
            LinearLayout.LayoutParams(0, 56, 1f)
        )

        bottomBar.addView(
            computerButton,
            LinearLayout.LayoutParams(0, 56, 1f)
        )

        root.addView(
            contentLayout,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(
            bottomBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                64
            )
        )

        setContentView(root)
    }

    private fun openServerSelection() {
        val intent = Intent(
            this,
            ServerSelectionActivity::class.java
        )

        startActivity(intent)
    }

    private fun updateSelectedServer() {
        val server = ServerConfig.getServer(this)

        selectedServerText.text = if (server == null) {
            "Компьютер не выбран.\nОткрой вкладку «Компьютер», чтобы выбрать его."
        } else {
            "Выбранный компьютер:\n" +
                    "${server.name}\n" +
                    "${server.host}:${server.port}"
        }
    }

    private fun startMonitoring() {
        val server = ServerConfig.getServer(this)

        if (server == null) {
            openServerSelection()
            return
        }

        val intent = Intent(this, ScreenshotService::class.java)

        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopMonitoring() {
        val intent = Intent(this, ScreenshotService::class.java).apply {
            action = ScreenshotService.ACTION_STOP
        }

        startService(intent)
    }
}
