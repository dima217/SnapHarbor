package com.example.snapharbor.activities

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.snapharbor.activities.ui.SmbFileAdapter
import com.example.snapharbor.databinding.ActivityFileListBinding
import com.example.snapharbor.network.smb.SmbDataManager
import com.example.snapharbor.network.smb.SmbFileInfo
import com.example.snapharbor.network.smb.SmbSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmbFoldersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFileListBinding
    private lateinit var manager: SmbDataManager
    private lateinit var adapter: SmbFileAdapter

    companion object {
        const val EXTRA_INITIAL_PATH = "initial_path"
        const val EXTRA_SHARE = "share"
    }

    private var currentPath = ""
    private var share = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityFileListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        currentPath = savedInstanceState?.getString("current_path")
            ?: intent.getStringExtra(EXTRA_INITIAL_PATH)
                    ?: ""

        share = intent.getStringExtra(EXTRA_SHARE).orEmpty()

        val context = SmbSession.context

        if (context == null) {
            finish()
            return
        }

        manager = SmbDataManager(context)

        setupRecyclerView()
        setupListeners()
        setupBackNavigation()

        loadFolder()
    }

    private fun setupRecyclerView() {
        adapter = SmbFileAdapter { file ->
            onFileSelected(file)
        }

        binding.fileRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@SmbFoldersActivity)
            adapter = this@SmbFoldersActivity.adapter
        }
    }

    private fun setupListeners() {
        binding.backButton.setOnClickListener {
            navigateUp()
        }

        binding.refreshButton.setOnClickListener {
            loadFolder()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    navigateUp()
                }
            }
        )
    }

    private fun isRootPath(path: String): Boolean {
        return path.trim('/', '\\').isEmpty()
    }

    private fun onFileSelected(file: SmbFileInfo) {
        if (file.isDirectory) {
            currentPath = file.path
            loadFolder()
        } else {
            // TODO
        }
    }

    private fun navigateUp() {
        if (isRootPath(currentPath)) {
            finish()
            return
        }

        currentPath = getParentPath(currentPath)
        loadFolder()
    }

    private fun getParentPath(path: String): String {
        val normalized = path.trimEnd('/', '\\')
        val lastSlash = maxOf(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'))

        return if (lastSlash <= 0) "" else normalized.substring(0, lastSlash)
    }

    private fun loadFolder() {
        lifecycleScope.launch {
            showLoading()

            try {
                val loadResult = withContext(Dispatchers.IO) {
                    manager.loadFiles(currentPath)
                }

                val files = loadResult.files
                if (files == null) {
                    showError(loadResult.errorMessage ?: "Не удалось загрузить содержимое папки")
                    return@launch
                }

                showFiles(loadResult.files)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError(
                    e.message ?: "Не удалось загрузить содержимое папки"
                )
            } finally {
                hideLoading()
            }
        }
    }

    private fun showFiles(files: Array<SmbFileInfo>) {
        adapter.submitList(files)

        binding.currentPath.text = currentPath
        binding.fileCount.text = resources.getQuantityString(
            com.example.snapharbor.R.plurals.smb_items_count,
            files.size,
            files.size
        )

        binding.emptyState.visibility =
            if (files.isEmpty()) View.VISIBLE else View.GONE

        binding.errorText.visibility = View.GONE
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE
        binding.errorText.visibility = View.GONE

        binding.refreshButton.isEnabled = false
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
        binding.refreshButton.isEnabled = true
    }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("current_path", currentPath)
        super.onSaveInstanceState(outState)
    }
}