package com.example.reverse

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels
import com.example.reverse.databinding.ActivityMainBinding
import com.example.reverse.ui.home.HomeUiState
import com.example.reverse.ui.home.HomeViewModel

class MainActivity : AppCompatActivity() {

    private val viewModel: HomeViewModel by viewModels()

    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.uiState.observe(this) { state ->
            updatePrivacyScoreUI(state)

            binding.latestActivityText.text = state.latestActivity
            binding.deviceInstalledAppsCount.text =
                state.installedApps.toString()
            binding.deviceGrantedPermissionsCount.text =
                state.grantedPermissions.toString()
        }

        viewModel.refreshFavorites()

        setupScroll()
        setupCards()
        setupNavigation()
    }

    // обновляет данные при возвращении на экран
    override fun onResume() {
        super.onResume()

        viewModel.refreshPrivacyScore()
        viewModel.refreshLatestActivity()
    }

    // настраивает прокрутку главного экрана
    private fun setupScroll() {
        val scrollView = binding.scrollView

        scrollView.isVerticalScrollBarEnabled = true
        scrollView.isFillViewport = false
        scrollView.isSmoothScrollingEnabled = true
    }

    // настраивает действия карточек главного экрана
    private fun setupCards() {

        binding.profileButton.setOnClickListener {
            showAuthor()
        }

        binding.seeAllButton.setOnClickListener {
            showHistory()
        }

        binding.openCatalogButton.setOnClickListener {
            showCatalog()
        }
    }

    // настраивает переходы между экранами
    private fun setupNavigation() {

        binding.navHome.setOnClickListener {
            binding.scrollView.smoothScrollTo(0, 0)
        }

        binding.navCatalog.setOnClickListener {
            showCatalog()
        }

        binding.navHistory.setOnClickListener {
            showHistory()
        }

        binding.navProfile.setOnClickListener {
            showProfile()
        }
    }

    // обновляет отображение оценки приватности
    private fun updatePrivacyScoreUI(state: HomeUiState) {

        val score = state.privacyScore

        binding.privacyScoreValue.text = score.toString()

        val color = when {
            score >= 80 -> Color.rgb(76, 175, 80)
            score >= 60 -> Color.rgb(255, 193, 7)
            else -> Color.rgb(244, 67, 54)
        }

        binding.privacyScoreLevel.text = state.riskLevel
        binding.privacyScoreLevel.setTextColor(color)

        binding.privacyScoreIndicator.backgroundTintList =
            ColorStateList.valueOf(color)

        binding.privacyScoreDescription.text = state.riskDescription
    }

    // открывает каталог
    private fun showCatalog() {
        startActivity(Intent(this, CatalogActivity::class.java))
    }

    // открывает историю проверок
    private fun showHistory() {
        startActivity(Intent(this, HistoryActivity::class.java))
    }

    // открывает профиль
    private fun showProfile() {
        startActivity(Intent(this, ProfileActivity::class.java))
    }

    // открывает экран с информацией об авторе
    private fun showAuthor() {
        startActivity(Intent(this, AuthorActivity::class.java))
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}