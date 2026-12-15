package com.example.reverse.ui.appdetails

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.reverse.PermissionUpload
import com.example.reverse.data.model.AppDetailsData
import com.example.reverse.data.model.AppPermissionInfo
import com.example.reverse.data.repository.AppDetailsRemoteRepository
import com.example.reverse.data.repository.AppDetailsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppDetailsUiState(
    val isLoading: Boolean = true,
    val details: AppDetailsData? = null,
    val error: Boolean = false
)

class Event<T>(private val content: T) {

    private var hasBeenHandled = false

    // возвращает событие, если оно ещё не было обработано
    fun getContentIfNotHandled(): T? {
        return if (hasBeenHandled) {
            null
        } else {
            hasBeenHandled = true
            content
        }
    }
}

class AppDetailsViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = AppDetailsRepository(application)
    private val remoteRepository = AppDetailsRemoteRepository()

    private val _uiState = MutableLiveData(AppDetailsUiState())
    val uiState: LiveData<AppDetailsUiState> = _uiState

    private val _deletionStatus = MutableLiveData<String>()
    val deletionStatus: LiveData<String> = _deletionStatus

    private val _requestToCopy = MutableLiveData<Event<String>>()
    val requestToCopy: LiveData<Event<String>> = _requestToCopy

    private val savedChecks = mutableSetOf<String>()

    // загружает данные выбранного приложения
    fun loadApp(packageName: String, mode: String) {
        viewModelScope.launch {
            _uiState.value = AppDetailsUiState(isLoading = true)

            try {
                val details = withContext(Dispatchers.IO) {
                    repository.loadAppDetails(packageName, mode)
                }

                _uiState.value = AppDetailsUiState(
                    isLoading = false,
                    details = details
                )

                val score = details.score

                if (score != null) {
                    saveCheckOnce(
                        packageName = packageName,
                        appName = details.appName,
                        score = score,
                        mode = mode,
                        permissions = details.permissions
                    )
                }

            } catch (e: Exception) {
                Log.e(
                    "REVERSE_APP_DETAILS",
                    "Ошибка загрузки приложения",
                    e
                )

                _uiState.value = AppDetailsUiState(
                    isLoading = false,
                    error = true
                )
            }
        }
    }

    // сохраняет результат проверки только один раз
    private fun saveCheckOnce(
        packageName: String,
        appName: String,
        score: Int,
        mode: String,
        permissions: List<AppPermissionInfo>
    ) {
        val checkKey = "$packageName-$mode"

        if (!savedChecks.add(checkKey)) {
            return
        }

        saveCheck(
            packageName = packageName,
            appName = appName,
            score = score,
            mode = mode,
            permissions = permissions
        )
    }

    // отправляет результат проверки на сервер
    fun saveCheck(
        packageName: String,
        appName: String,
        score: Int,
        mode: String,
        permissions: List<AppPermissionInfo>
    ) {
        viewModelScope.launch {
            try {
                val permissionsList = permissions.map { permission ->
                    PermissionUpload(
                        permission_name = permission.permission,
                        is_granted = permission.isGranted,
                        risk_level = if (permission.isDangerous) {
                            "high"
                        } else {
                            "normal"
                        }
                    )
                }

                val result = remoteRepository.saveCheck(
                    packageName = packageName,
                    appName = appName,
                    score = score,
                    mode = mode,
                    permissions = permissionsList
                )

                if (result.success) {
                    Log.d(
                        "REVERSE_API",
                        "Проверка сохранена. ID: ${result.requestId}"
                    )
                } else {
                    Log.e("REVERSE_API", result.message)
                }

            } catch (e: Exception) {
                Log.e(
                    "REVERSE_API",
                    "Не удалось сохранить результат проверки",
                    e
                )
            }
        }
    }

    // подготавливает текст запроса на удаление данных
    fun prepareDeletionRequest(appName: String) {
        val requestText = """
            Заявление на удаление персональных данных

            Здравствуйте!

            Прошу удалить мои персональные данные, которые были собраны и хранятся вашим сервисом при использовании приложения «$appName».

            Также прошу прекратить обработку моих персональных данных, если для неё отсутствуют законные основания.

            Прошу сообщить о результатах рассмотрения моего обращения.

            С уважением.
        """.trimIndent()

        _requestToCopy.value = Event(requestText)

        saveDeletionRequest(
            appName = appName,
            requestText = requestText
        )
    }

    // отправляет запрос на удаление данных
    private fun saveDeletionRequest(
        appName: String,
        requestText: String
    ) {
        viewModelScope.launch {
            _deletionStatus.value =
                "Заявление скопировано. Сохраняем его..."

            try {
                val result = remoteRepository.saveDeletionRequest(
                    appName = appName,
                    requestText = requestText
                )

                _deletionStatus.value = if (result.success) {
                    "Заявление подготовлено, скопировано и сохранено в истории REVERSE."
                } else {
                    when (result.message) {
                        "Требуется подтверждённый аккаунт" ->
                            "Заявление скопировано. Войди в аккаунт, чтобы сохранить его в истории."

                        else ->
                            "Заявление скопировано, но не удалось сохранить его на сервере."
                    }
                }

                if (!result.success) {
                    Log.e("REVERSE_API", result.message)
                }

            } catch (e: Exception) {
                Log.e(
                    "REVERSE_API",
                    "Ошибка сохранения заявления",
                    e
                )

                _deletionStatus.value =
                    "Заявление скопировано, но не удалось сохранить его на сервере."
            }
        }
    }
}