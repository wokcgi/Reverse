package com.example.reverse

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import com.example.reverse.data.InstalledApp
import com.example.reverse.databinding.ActivityAppsBinding
import com.example.reverse.databinding.ItemApplicationBinding
import com.example.reverse.ui.apps.AppsViewModel

class AppsActivity : AppCompatActivity() {

    private val viewModel: AppsViewModel by viewModels()

    private var _binding: ActivityAppsBinding? = null
    private val binding get() = _binding!!

    private var mode = "privacy"

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityAppsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra("mode") ?: "privacy"

        setupScreen()
        setupNavigation()
        setupSearch()
        setupFilter()
        setupSort()
        observeViewModel()

        viewModel.scanApps()
    }

    // настраивает элементы текущего экрана
    private fun setupScreen() {
        when (mode) {
            "privacy" -> {
                binding.appsTitle.text = "Privacy Check"
                binding.appsSubtitle.text =
                    "Выбери приложение для проверки конфиденциальности"
            }

            "permissions" -> {
                binding.appsTitle.text = "Permission Check"
                binding.appsSubtitle.text =
                    "Посмотри, к каким функциям телефона есть доступ"
            }

            "cleaner" -> {
                binding.appsTitle.text = "Data Cleaner"
                binding.appsSubtitle.text =
                    "Выбери сервис для подготовки запроса на удаление данных"
            }

            else -> {
                binding.appsTitle.text = "Мои приложения"
                binding.appsSubtitle.text =
                    "Список приложений на устройстве"
            }
        }
    }

    // настраивает переходы между экранами
    private fun setupNavigation() {
        binding.appsBack.setOnClickListener {
            finish()
        }

        binding.scanButton.setOnClickListener {
            viewModel.scanApps()
        }
    }

    // настраивает поиск по списку
    private fun setupSearch() {
        binding.searchApps.addTextChangedListener(object : TextWatcher {

            // выполняет подготовку перед изменением текста
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            // обрабатывает изменение текста
            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                viewModel.setSearchQuery(s.toString())
            }

            // выполняется после изменения текста
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    // настраивает фильтрацию списка
    private fun setupFilter() {
        binding.filterButton.setOnClickListener {

            val popup = PopupMenu(this, binding.filterButton)

            popup.menu.add(0, 1, 0, "Все приложения")
            popup.menu.add(0, 2, 1, "С разрешениями")
            popup.menu.add(0, 3, 2, "Без разрешений")

            popup.setOnMenuItemClickListener { item ->

                val filter = when (item.itemId) {
                    2 -> "with_permissions"
                    3 -> "without_permissions"
                    else -> "all"
                }

                viewModel.setFilterMode(filter)
                true
            }

            popup.show()
        }
    }

    // настраивает сортировку списка
    private fun setupSort() {
        binding.sortButton.setOnClickListener {

            val popup = PopupMenu(this, binding.sortButton)

            popup.menu.add(0, 1, 0, "От А до Я")
            popup.menu.add(0, 2, 1, "От Я до А")
            popup.menu.add(0, 3, 2, "Количество разрешений")

            popup.setOnMenuItemClickListener { item ->

                val sort = when (item.itemId) {
                    2 -> "name_desc"
                    3 -> "permissions"
                    else -> "name_asc"
                }

                viewModel.setSortMode(sort)
                true
            }

            popup.show()
        }
    }

    // подписывается на изменения состояния viewmodel
    private fun observeViewModel() {
        viewModel.uiState.observe(this) { state ->

            if (state.isLoading) {
                binding.appsSubtitle.text =
                    "Выполняется сканирование..."
                return@observe
            }

            if (state.error) {
                binding.appsSubtitle.text =
                    "Не удалось выполнить сканирование"
                binding.appsCount.text =
                    "Найдено приложений: 0"
                showEmptyMessage()
                return@observe
            }

            updateSubtitle()
            displayApps(state.apps)
        }
    }

    // обновляет подзаголовок экрана
    private fun updateSubtitle() {
        binding.appsSubtitle.text = when (mode) {
            "privacy" ->
                "Выбери приложение для анализа конфиденциальности"

            "permissions" ->
                "Выбери приложение для проверки разрешений"

            "cleaner" ->
                "Выбери сервис для подготовки запроса"

            else ->
                "Сканирование завершено"
        }
    }

    // отображает список приложений
    private fun displayApps(apps: List<InstalledApp>) {
        binding.appsContainer.removeAllViews()

        binding.appsCount.text =
            "Найдено приложений: ${apps.size}"

        for (app in apps) {

            val itemBinding = ItemApplicationBinding.inflate(
                layoutInflater,
                binding.appsContainer,
                false
            )

            itemBinding.appIcon.setImageDrawable(app.icon)
            itemBinding.appName.text = app.name
            itemBinding.appPackage.text = app.packageName
            itemBinding.appVersion.text =
                "Версия ${app.version} • Разрешений: ${app.permissionCount}"

            itemBinding.root.setOnClickListener {
                openAppDetails(app.packageName)
            }

            binding.appsContainer.addView(itemBinding.root)
        }

        if (apps.isEmpty()) {
            showEmptyMessage()
        }
    }

    // показывает сообщение об отсутствии элементов
    private fun showEmptyMessage() {
        binding.appsContainer.removeAllViews()

        val emptyText = TextView(this)

        emptyText.text = "Приложения не найдены"
        emptyText.textSize = 14f
        emptyText.setTextColor(getColor(R.color.text_secondary))
        emptyText.setPadding(0, 30, 0, 30)

        binding.appsContainer.addView(emptyText)
    }

    // открывает подробную информацию о приложении
    private fun openAppDetails(packageName: String) {
        val intent = Intent(this, AppDetailsActivity::class.java)

        intent.putExtra("packageName", packageName)
        intent.putExtra("mode", mode)

        startActivity(intent)
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}