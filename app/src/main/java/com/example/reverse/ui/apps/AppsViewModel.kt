package com.example.reverse.ui.apps

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.reverse.data.InstalledApp
import com.example.reverse.data.repository.AppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppsUiState(
    val isLoading: Boolean = false,
    val apps: List<InstalledApp> = emptyList(),
    val error: Boolean = false
)

class AppsViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = AppsRepository(application)

    private val _uiState = MutableLiveData(AppsUiState())
    val uiState: LiveData<AppsUiState> = _uiState

    private var installedApps = listOf<InstalledApp>()

    private var searchQuery = ""
    private var filterMode = "all"
    private var sortMode = "name_asc"

    // запускает сканирование установленных приложений
    fun scanApps() {
        viewModelScope.launch {

            _uiState.value = AppsUiState(
                isLoading = true,
                apps = _uiState.value?.apps ?: emptyList()
            )

            try {
                installedApps = withContext(Dispatchers.IO) {
                    repository.getInstalledApps()
                }

                updateDisplayedApps()

            } catch (e: Exception) {
                Log.e(
                    "REVERSE_APPS",
                    "Ошибка сканирования приложений",
                    e
                )

                _uiState.value = AppsUiState(
                    isLoading = false,
                    error = true
                )
            }
        }
    }

    // обновляет поисковый запрос
    fun setSearchQuery(query: String) {
        searchQuery = query
        updateDisplayedApps()
    }

    // изменяет режим фильтрации приложений
    fun setFilterMode(filter: String) {
        filterMode = filter
        updateDisplayedApps()
    }

    // изменяет режим сортировки приложений
    fun setSortMode(sort: String) {
        sortMode = sort
        updateDisplayedApps()
    }

    // обновляет отображаемый список приложений
    private fun updateDisplayedApps() {

        val filteredApps = mutableListOf<InstalledApp>()

        for (app in installedApps) {

            val matchesSearch =
                app.name.contains(searchQuery, ignoreCase = true) ||
                        app.packageName.contains(
                            searchQuery,
                            ignoreCase = true
                        )

            val matchesFilter = when (filterMode) {
                "with_permissions" -> app.permissionCount > 0
                "without_permissions" -> app.permissionCount == 0
                else -> true
            }

            if (matchesSearch && matchesFilter) {
                filteredApps.add(app)
            }
        }

        when (sortMode) {
            "name_desc" -> {
                filteredApps.sortByDescending {
                    it.name.lowercase()
                }
            }

            "permissions" -> {
                filteredApps.sortByDescending {
                    it.permissionCount
                }
            }

            else -> {
                filteredApps.sortBy {
                    it.name.lowercase()
                }
            }
        }

        _uiState.value = AppsUiState(
            isLoading = false,
            apps = filteredApps
        )
    }
}