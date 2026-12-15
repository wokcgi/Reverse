package com.example.reverse

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.databinding.ActivityAppDetailsBinding
import com.example.reverse.ui.appdetails.AppDetailsRenderer
import com.example.reverse.ui.appdetails.AppDetailsViewModel

class AppDetailsActivity : AppCompatActivity() {

    private val viewModel: AppDetailsViewModel by viewModels()

    private var _binding: ActivityAppDetailsBinding? = null
    private val binding get() = _binding!!

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityAppDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val packageName = intent.getStringExtra("packageName") ?: ""
        val mode = intent.getStringExtra("mode") ?: "privacy"

        if (packageName.isBlank()) {
            finish()
            return
        }

        val renderer = AppDetailsRenderer(
            context = this,
            binding = binding
        )

        binding.backButton.setOnClickListener {
            finish()
        }

        viewModel.uiState.observe(this) { state ->

            if (state.isLoading) {
                return@observe
            }

            val details = state.details

            if (state.error || details == null) {
                renderer.showLoadingError()
                return@observe
            }

            renderer.render(
                details = details,
                packageName = packageName,
                mode = mode,
                onPrepareRequest = { appName: String ->
                    viewModel.prepareDeletionRequest(appName)
                }
            )
        }

        viewModel.deletionStatus.observe(this) { status ->
            binding.cleanerStatus.visibility = View.VISIBLE
            binding.cleanerStatus.text = status
        }

        viewModel.requestToCopy.observe(this) { event ->

            val request = event.getContentIfNotHandled()
                ?: return@observe

            val clipboard = getSystemService(
                Context.CLIPBOARD_SERVICE
            ) as ClipboardManager

            clipboard.setPrimaryClip(
                ClipData.newPlainText(
                    "Заявление на удаление данных",
                    request
                )
            )

            binding.cleanerStatus.visibility = View.VISIBLE
            binding.cleanerStatus.text =
                "Заявление подготовлено и скопировано."
        }

        viewModel.loadApp(packageName, mode)
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}