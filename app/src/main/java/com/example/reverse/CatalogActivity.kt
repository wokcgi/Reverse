package com.example.reverse

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.databinding.ActivityCatalogBinding

class CatalogActivity : AppCompatActivity() {

    private var _binding: ActivityCatalogBinding? = null
    private val binding get() = _binding!!

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityCatalogBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
    }

    // настраивает переходы между экранами
    private fun setupNavigation() {
        binding.catalogBack.setOnClickListener {
            finish()
        }

        binding.privacyCheckCard.setOnClickListener {
            openApps("privacy")
        }

        binding.permissionCheckCard.setOnClickListener {
            openApps("permissions")
        }

        binding.dataCleanerCard.setOnClickListener {
            openApps("cleaner")
        }
    }

    // открывает список приложений с выбранным режимом
    private fun openApps(mode: String) {
        val intent = Intent(this, AppsActivity::class.java)
        intent.putExtra("mode", mode)
        startActivity(intent)
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}