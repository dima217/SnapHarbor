package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.network.smb.SmbContext
import com.example.snapharbor.network.smb.SmbConnectionConfig
import com.example.snapharbor.network.smb.SmbConnectionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmbFoldersActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var smbContext: SmbContext
    private lateinit var connectionManager: SmbConnectionManager

    private val connectionInfo = ServerConfig.getServer(this)

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        output = TextView(this).apply {
            textSize = 16f
            setPadding(32, 48, 32, 32)
            text = "Preparing SMB connection..."
        }

        setContentView(output)

        smbContext = SmbContext()
        connectionManager = SmbConnectionManager(smbContext)

        testConnection()
    }

    @SuppressLint("SetTextI18n")
    private fun testConnection() {
        activityScope.launch {
            output.text = "Connecting to SMB server..."

            if (connectionInfo == null) {
                output.text = "SMB server not found!"
                return@launch
            }

            val result = withContext(Dispatchers.IO) {
                connectionManager.connect(
                    SmbConnectionConfig(
                        server = connectionInfo.host,
                        share = "screenshots",
                        username = "Dmitry_8585",
                        password = "YOUR_WINDOWS_PASSWORD"
                    )
                )
            }

            output.text = if (result == 0) {
                "SMB CONNECTION SUCCESS!\n\nConnected to screenshots."
            } else {
                "SMB CONNECTION FAILED!\n\nError code: $result"
            }
        }
    }

    override fun onDestroy() {
        activityScope.cancel()

        super.onDestroy()

        if (::smbContext.isInitialized) {
            smbContext.destroy()
        }
    }
}
