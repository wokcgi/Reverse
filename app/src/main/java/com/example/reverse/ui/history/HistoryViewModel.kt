package com.example.reverse.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.reverse.data.model.HistoryItem
import com.example.reverse.data.repository.HistoryRepository

data class HistoryUiState(
    val entries: List<HistoryItem> = emptyList(),
    val isLoading: Boolean = true
)

class HistoryEvent<out T>(private val content: T) {

    private var handled = false

    // возвращает событие, если оно ещё не было обработано
    fun getContentIfNotHandled(): T? {
        if (handled) return null

        handled = true
        return content
    }
}

class HistoryViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = HistoryRepository(application)

    private val _uiState = MutableLiveData(HistoryUiState())
    val uiState: LiveData<HistoryUiState> = _uiState

    private val _error = MutableLiveData<HistoryEvent<String>>()
    val error: LiveData<HistoryEvent<String>> = _error

    // загружает историю проверок
    fun loadHistory() {

        val currentState = _uiState.value ?: HistoryUiState()

        _uiState.value = currentState.copy(isLoading = true)

        repository.loadHistory(
            onSuccess = { entries ->
                _uiState.postValue(
                    HistoryUiState(
                        entries = entries,
                        isLoading = false
                    )
                )
            },
            onError = { message ->
                val state = _uiState.value ?: HistoryUiState()

                _uiState.postValue(
                    state.copy(isLoading = false)
                )

                _error.postValue(HistoryEvent(message))
            }
        )
    }

    // очищает историю проверок
    fun clearHistory() {

        val currentState = _uiState.value ?: HistoryUiState()

        _uiState.value = currentState.copy(isLoading = true)

        repository.clearHistory(
            onSuccess = {
                loadHistory()
            },
            onError = { message ->
                val state = _uiState.value ?: HistoryUiState()

                _uiState.postValue(
                    state.copy(isLoading = false)
                )

                _error.postValue(HistoryEvent(message))
            }
        )
    }

    // освобождает ресурсы и завершает операции viewmodel
    override fun onCleared() {
        repository.cancelRequests()
        super.onCleared()
    }
}