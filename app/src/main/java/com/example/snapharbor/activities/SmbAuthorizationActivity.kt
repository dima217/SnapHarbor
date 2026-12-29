package com.example.snapharbor.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.snapharbor.databinding.ActivitySmbAuthBinding
import com.example.snapharbor.network.smb.SmbConnectResult
import com.example.snapharbor.network.smb.SmbConnectionConfig
import com.example.snapharbor.network.smb.SmbSession
import com.example.snapharbor.security.SmbCredentialsStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmbAuthActivity : AppCompatActivity() {

    companion object {
        const val DEVICE_HOST = "device_host"
    }

    private lateinit var binding: ActivitySmbAuthBinding

    private lateinit var credentialsStorage: SmbCredentialsStorage

    private var host = ""

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        host = savedInstanceState?.getString("host") ?:
            intent.getStringExtra(DEVICE_HOST) ?: ""

        binding = ActivitySmbAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        credentialsStorage = SmbCredentialsStorage(this)

        setupListeners()
        loadSavedCredentials()
    }

    private fun loadSavedCredentials() {
        activityScope.launch {
            val saved = withContext(Dispatchers.IO) {
                credentialsStorage.load()
            } ?: return@launch

            withContext(Dispatchers.Main) {
                binding.usernameInput.setText(saved.username)
                binding.passwordInput.setText(saved.password)
                binding.saveCredentialsCheckbox.isChecked = true
            }
        }
    }

    private suspend fun testConnection(
        share: String,
        username: String,
        password: String
    ) : SmbConnectResult {

        if (host == "") {
            return SmbConnectResult(false, "Nothing to connect", -1)
        }

       return SmbSession.connect { manager ->
           manager.connectAsync(
                SmbConnectionConfig(
                    server = host,
                    share = share,
                    username = username,
                    password = password
                )
           )
       }
    }

    private fun openFolderManager(share: String) {
        startActivity(
            Intent(this, SmbFoldersActivity::class.java).apply {
                putExtra(SmbFoldersActivity.EXTRA_INITIAL_PATH, "")
                putExtra(SmbFoldersActivity.EXTRA_SHARE, share)
            }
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

                    if (result.success) {
                        if (saveCredentials) {
                            withContext(Dispatchers.IO) {
                                credentialsStorage.save(
                                    username,
                                    password
                                )
                            }
                        }

                        openFolderManager(share)
                    } else {
                        showConnectionError(
                            "Connection failed: ${result.errorMessage}"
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