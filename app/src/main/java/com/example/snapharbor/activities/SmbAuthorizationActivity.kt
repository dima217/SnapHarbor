package com.example.snapharbor.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.snapharbor.config.ServerConfig
import com.example.snapharbor.databinding.ActivitySmbAuthBinding
import com.example.snapharbor.network.smb.SmbConnectionConfig
import com.example.snapharbor.network.smb.SmbConnectionManager
import com.example.snapharbor.network.smb.SmbSession
import com.example.snapharbor.network.smb.SmbSession.smbContext
import com.example.snapharbor.security.SmbCredentialsStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmbAuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySmbAuthBinding

    private lateinit var connectionManager: SmbConnectionManager

    private lateinit var credentialsStorage: SmbCredentialsStorage

    private val connectionInfo = ServerConfig.getServer(this)

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SmbSession.create()

        binding = ActivitySmbAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        connectionManager = SmbConnectionManager(smbContext)

        credentialsStorage = SmbCredentialsStorage(this)

        setupListeners()
    }

    @SuppressLint("SetTextI18n")
    private suspend fun testConnection(
        share: String,
        username: String,
        password: String
    ) : Int = withContext(Dispatchers.IO) {
        val server = connectionInfo
            ?: return@withContext -1

       connectionManager.connect(
            SmbConnectionConfig(
                server = server.host,
                share = share,
                username = username,
                password = password
            )
        )
    }

    private fun openFolderManager() {
        startActivity(
            Intent(this, SmbFoldersActivity::class.java)
        )
    }

    private fun setupListeners() {
        binding.closeButton.setOnClickListener {
            finish()
        }

        binding.connectButton.setOnClickListener {

            hideConnectionError()
            binding.connectionProgress.visibility = View.VISIBLE
            binding.connectButton.isEnabled = false

            val username = binding.usernameInput.text.toString().trim()
            val password = binding.passwordInput.text.toString()
            val share = binding.shareInput.text.toString().trim()
            val saveCredentials = binding.saveCredentialsCheckbox.isChecked

            activityScope.launch(Dispatchers.Main) {
                try {
                    val result = testConnection(
                        share,
                        username,
                        password
                    )

                    if (result == 0) {
                        if (saveCredentials) {
                            withContext(Dispatchers.IO) {
                                credentialsStorage.save(
                                    username,
                                    password
                                )
                            }
                        }

                        openFolderManager()
                    } else {
                        showConnectionError(
                            "Connection failed: $result"
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    showConnectionError("Ошибка подключения")
                }
                finally {
                    binding.connectionProgress.visibility = View.GONE
                    binding.connectButton.isEnabled = true
                }
            }
        }
    }

    private fun showConnectionError(message: String) {
        binding.connectionError.apply {
            text = message
            visibility = View.VISIBLE
        }
    }

    private fun hideConnectionError() {
        binding.connectionError.apply {
            text = ""
            visibility = View.GONE
        }
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }
}