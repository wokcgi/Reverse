package com.example.reverse

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.data.model.HistoryItem
import com.example.reverse.databinding.ActivityHistoryBinding
import com.example.reverse.databinding.ItemHistoryBinding
import com.example.reverse.ui.history.HistoryViewModel

class HistoryActivity : AppCompatActivity() {

    private val viewModel: HistoryViewModel by viewModels()

    private var _binding: ActivityHistoryBinding? = null
    private val binding get() = _binding!!

    private val exportRecords = mutableListOf<HistoryItem>()

    private val exportLauncher =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->

            if (!isActivityAvailable()) {
                return@registerForActivityResult
            }

            if (uri != null) {
                try {
                    val outputStream = contentResolver.openOutputStream(uri)

                    if (outputStream == null) {
                        showError("Не удалось создать файл")
                        return@registerForActivityResult
                    }

                    outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->

                        writer.write("\uFEFF")
                        writer.write(
                            "Название приложения;Пакет;Дата проверки;Тип проверки;Оценка приватности;Уровень риска\n"
                        )

                        for (record in exportRecords) {

                            val score = record.score?.toString() ?: "—"

                            val risk = if (record.score != null) {
                                getRiskText(record.score)
                            } else {
                                "Проверка разрешений"
                            }

                            val line = listOf(
                                record.appName,
                                record.packageName,
                                record.date,
                                record.checkType,
                                score,
                                risk
                            ).joinToString(";") {
                                "\"${it.replace("\"", "\"\"")}\""
                            }

                            writer.write(line)
                            writer.write("\n")
                        }
                    }

                    binding.historySubtitle.text = "История успешно экспортирована"

                } catch (e: Exception) {
                    showError("Не удалось сохранить файл: ${e.message}")
                }
            }
        }

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        observeViewModel()
    }

    // обновляет данные при возвращении на экран
    override fun onResume() {
        super.onResume()
        viewModel.loadHistory()
    }

    // настраивает переходы между экранами
    private fun setupNavigation() {

        binding.historyBack.setOnClickListener {
            finish()
        }

        binding.clearHistory.setOnClickListener {
            viewModel.clearHistory()
        }

        binding.exportHistory.setOnClickListener {
            exportHistory()
        }
    }

    // подписывается на изменения состояния viewmodel
    private fun observeViewModel() {

        viewModel.uiState.observe(this) { state ->

            if (state.isLoading) return@observe

            displayHistory(state.entries)
        }

        viewModel.error.observe(this) { event ->

            event.getContentIfNotHandled()?.let { message ->
                showError(message)
            }
        }
    }

    // отображает записи истории проверок
    private fun displayHistory(entries: List<HistoryItem>) {

        if (!isActivityAvailable()) return

        binding.historyContainer.removeAllViews()
        exportRecords.clear()
        exportRecords.addAll(entries)

        if (entries.isEmpty()) {
            showEmptyHistory()
            return
        }

        binding.historySubtitle.text = "Всего проверок: ${entries.size}"

        for (record in entries) {

            val itemBinding = ItemHistoryBinding.inflate(
                layoutInflater,
                binding.historyContainer,
                false
            )

            try {
                val appInfo = if (Build.VERSION.SDK_INT >= 33) {
                    packageManager.getApplicationInfo(
                        record.packageName,
                        android.content.pm.PackageManager.ApplicationInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getApplicationInfo(record.packageName, 0)
                }

                itemBinding.historyAppIcon.setImageDrawable(
                    packageManager.getApplicationIcon(appInfo)
                )

            } catch (e: Exception) {
                itemBinding.historyAppIcon.visibility = View.INVISIBLE
            }

            itemBinding.historyAppName.text = record.appName
            itemBinding.historyDate.text = record.date

            val score = record.score

            if (score != null) {

                itemBinding.historyRisk.text = getRiskText(score)

                itemBinding.historyRisk.setTextColor(
                    getColor(getRiskColor(score))
                )

                itemBinding.historyScore.text = "$score/100"

            } else {

                itemBinding.historyRisk.text = "Проверка разрешений"

                itemBinding.historyRisk.setTextColor(
                    getColor(R.color.purple_light)
                )

                itemBinding.historyScore.text = "—"
            }

            itemBinding.root.setOnClickListener {

                if (!isActivityAvailable()) {
                    return@setOnClickListener
                }

                val intent = Intent(
                    this,
                    AppDetailsActivity::class.java
                )

                intent.putExtra("packageName", record.packageName)
                intent.putExtra("mode", record.checkType)

                startActivity(intent)
            }

            binding.historyContainer.addView(itemBinding.root)
        }
    }

    // экспортирует историю проверок в csv
    private fun exportHistory() {

        if (exportRecords.isEmpty()) {
            showError("История проверок пуста. Экспортировать нечего.")
            return
        }

        exportLauncher.launch("reverse_history.csv")
    }

    // показывает экранное сообщение о пустой истории
    private fun showEmptyHistory() {

        if (!isActivityAvailable()) return

        binding.historyContainer.removeAllViews()

        val emptyText = TextView(this)

        emptyText.text =
            "История пока пуста.\nПроверь приложение, чтобы увидеть результат здесь."

        emptyText.textSize = 14f
        emptyText.setTextColor(getColor(R.color.text_secondary))
        emptyText.setPadding(10, 35, 10, 35)

        binding.historyContainer.addView(emptyText)

        binding.historySubtitle.text = "Пока нет сохранённых проверок"
    }

    // возвращает текстовое описание уровня риска
    private fun getRiskText(score: Int): String {
        return when {
            score >= 80 -> "Низкий риск"
            score >= 60 -> "Средний риск"
            else -> "Высокий риск"
        }
    }

    // возвращает цвет для отображения уровня риска
    private fun getRiskColor(score: Int): Int {
        return when {
            score >= 80 -> R.color.green
            score >= 60 -> R.color.purple_light
            else -> android.R.color.holo_red_light
        }
    }

    // показывает сообщение об ошибке
    private fun showError(message: String) {

        if (!isActivityAvailable()) return

        try {
            AlertDialog.Builder(this)
                .setTitle("Ошибка")
                .setMessage(message)
                .setPositiveButton("ОК", null)
                .show()

        } catch (e: WindowManager.BadTokenException) {
            // Activity уже не может показывать диалог
        }
    }

    // проверяет, можно ли безопасно обновлять экран
    private fun isActivityAvailable(): Boolean {
        return !isFinishing &&
                !isDestroyed &&
                _binding != null
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}