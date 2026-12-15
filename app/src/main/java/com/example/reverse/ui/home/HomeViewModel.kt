package com.example.reverse.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.reverse.data.repository.HomeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.reverse.logic.PrivacyRiskLevel

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HomeRepository(application)

    private val _uiState = MutableLiveData(HomeUiState())
    val uiState: LiveData<HomeUiState> = _uiState

    // обновляет состояние экрана
    private fun updateState(update: HomeUiState.() -> HomeUiState) {
        val currentState = _uiState.value ?: HomeUiState()
        _uiState.value = currentState.update()
    }

    // пересчитывает оценку приватности устройства
    fun refreshPrivacyScore() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.refreshPrivacyScore()
            }

            val riskLevel = PrivacyRiskLevel.fromScore(result.score)
            val riskDescription = when (riskLevel) {
                "Низкий риск" ->
                    "Хороший результат. Большинство приложений не имеют избыточных опасных разрешений."
                "Средний риск" ->
                    "Некоторые приложения имеют доступ к конфиденциальным данным. Проверь их разрешения."
                else ->
                    "Многие приложения имеют доступ к конфиденциальным данным. Рекомендуется проверить разрешения."
            }

            updateState {
                copy(
                    privacyScore = result.score,
                    installedApps = result.installedApps,
                    grantedPermissions = result.grantedPermissions,
                    riskLevel = riskLevel,
                    riskDescription = riskDescription
                )
            }
        }
    }

    // возвращает текущую оценку приватности
    fun getCurrentScore(): Int {
        return _uiState.value?.privacyScore ?: 100
    }

    // обновляет сведения о последней активности
    fun refreshLatestActivity() {
        viewModelScope.launch {
            val latestActivity = withContext(Dispatchers.IO) {
                repository.getLatestActivity()
            }

            updateState {
                copy(latestActivity = latestActivity)
            }
        }
    }

    // обновляет список избранного
    fun refreshFavorites() {
        viewModelScope.launch {
            val favorites = withContext(Dispatchers.IO) {
                repository.getFavorites()
            }

            updateState {
                copy(favoriteApps = favorites)
            }
        }
    }

    // изменяет состояние избранного приложения
    fun toggleFavorite(app: String) {
        viewModelScope.launch {
            val favorites = withContext(Dispatchers.IO) {
                repository.toggleFavorite(app)
            }

            updateState {
                copy(favoriteApps = favorites)
            }
        }
    }

    // сохраняет запись истории
    fun saveHistory(type: String, app: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveHistory(type, app)
            }

            refreshLatestActivity()
        }
    }

    // формирует текстовую информацию об оценке приватности
    fun getPrivacyScoreInformation(): String {
        val state = _uiState.value ?: HomeUiState()

        return """
            Твой Privacy Score

            Общая оценка: ${state.privacyScore}/100

            Уровень риска: ${state.riskLevel}

            Установлено приложений: ${state.installedApps}

            Предоставлено опасных разрешений: ${state.grantedPermissions}

            Оценка рассчитывается на основе разрешений,
            запрашиваемых установленными приложениями,
            и предоставленного им доступа.

            Рекомендации:

            • Ограничивай ненужный доступ к камере.
            • Проверяй разрешения микрофона.
            • Контролируй доступ к геолокации.
            • Проверяй доступ к контактам и фотографиям.

            Показатель является расчётной оценкой
            и не отражает фактическую передачу данных.
        """.trimIndent()
    }
}