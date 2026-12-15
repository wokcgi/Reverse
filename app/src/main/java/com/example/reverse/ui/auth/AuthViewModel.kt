package com.example.reverse.ui.auth

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.reverse.data.repository.AuthRepository
import com.example.reverse.data.repository.AuthResult
import com.example.reverse.data.repository.LoginResult
import com.example.reverse.data.repository.SyncResult

class AuthViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = AuthRepository(application)

    private val _state = MutableLiveData(AuthUiState())
    val state: LiveData<AuthUiState> = _state

    private var verificationEmail = ""
    private var verificationPassword = ""

    // проверяет состояние пользовательской сессии
    fun checkSession() {
        val currentState = _state.value ?: AuthUiState()

        _state.value = currentState.copy(
            navigateToMain = repository.getStartDestination(),
            navigateToLogin = !repository.getStartDestination()
        )
    }

    // выполняет вход пользователя
    fun login(email: String, password: String) {
        clearErrors()

        if (email.isBlank()) {
            updateState {
                copy(emailError = "Введите электронную почту")
            }
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            updateState {
                copy(emailError = "Введите корректную почту")
            }
            return
        }

        if (password.isBlank()) {
            updateState {
                copy(passwordError = "Введите пароль")
            }
            return
        }

        verificationEmail = email
        verificationPassword = password

        setLoading(true)

        repository.login(email, password) { result ->

            when (result) {
                is LoginResult.Success -> {
                    repository.syncUser(result.user) { syncResult ->

                        setLoading(false)

                        when (syncResult) {
                            SyncResult.Success -> {
                                updateState {
                                    copy(navigateToMain = true)
                                }
                            }

                            is SyncResult.Error -> {
                                showDialog(
                                    title = "Ошибка синхронизации",
                                    message = syncResult.message +
                                            "\n\nВход в приложение будет выполнен, " +
                                            "но данные пользователя пока не сохранены " +
                                            "в PostgreSQL.",
                                    type = "sync"
                                )
                            }
                        }
                    }
                }

                LoginResult.EmailNotVerified -> {
                    setLoading(false)

                    showDialog(
                        title = "Почта не подтверждена",
                        message = "Для входа в REVERSE необходимо подтвердить " +
                                "электронную почту. Откройте письмо от Firebase " +
                                "и перейдите по ссылке подтверждения.",
                        type = "verification"
                    )
                }

                is LoginResult.Error -> {
                    setLoading(false)

                    updateState {
                        copy(passwordError = result.message)
                    }
                }
            }
        }
    }

    // регистрирует нового пользователя
    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        clearErrors()

        if (name.isBlank()) {
            updateState {
                copy(nameError = "Введите имя")
            }
            return
        }

        if (email.isBlank()) {
            updateState {
                copy(emailError = "Введите электронную почту")
            }
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            updateState {
                copy(emailError = "Введите корректную почту")
            }
            return
        }

        if (password.length < 6) {
            updateState {
                copy(passwordError = "Минимум 6 символов")
            }
            return
        }

        if (password != confirmPassword) {
            updateState {
                copy(confirmPasswordError = "Пароли не совпадают")
            }
            return
        }

        setLoading(true)

        repository.register(name, email, password) { result ->

            setLoading(false)

            when (result) {
                AuthResult.Success -> {
                    showDialog(
                        title = "Письмо отправлено",
                        message = "На адрес $email отправлено письмо для " +
                                "подтверждения. Перейдите по ссылке в письме, " +
                                "чтобы подтвердить почту, а затем войдите в приложение.",
                        type = "registered"
                    )
                }

                is AuthResult.Error -> {
                    updateState {
                        copy(emailError = result.message)
                    }
                }
            }
        }
    }

    // отправляет письмо для сброса пароля
    fun resetPassword(email: String) {
        updateState {
            copy(emailError = null)
        }

        if (email.isBlank()) {
            updateState {
                copy(emailError = "Сначала введите электронную почту")
            }
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            updateState {
                copy(emailError = "Введите корректную почту")
            }
            return
        }

        setLoading(true)

        repository.resetPassword(email) { result ->

            setLoading(false)

            when (result) {
                AuthResult.Success -> {
                    showDialog(
                        title = "Восстановление пароля",
                        message = "Если аккаунт с таким адресом существует, " +
                                "на почту будет отправлена ссылка для сброса пароля.",
                        type = "info"
                    )
                }

                is AuthResult.Error -> {
                    showDialog(
                        title = "Восстановление пароля",
                        message = result.message,
                        type = "info"
                    )
                }
            }
        }
    }

    // выполняет вход без учётной записи
    fun loginAsGuest() {
        repository.guestLogin()

        updateState {
            copy(navigateToMain = true)
        }
    }

    // повторно отправляет письмо подтверждения
    fun resendVerificationEmail() {
        if (verificationEmail.isBlank() || verificationPassword.isBlank()) {
            showDialog(
                title = "Ошибка",
                message = "Повторно отправить письмо не удалось. Попробуйте войти ещё раз.",
                type = "info"
            )
            return
        }

        setLoading(true)

        repository.resendVerificationEmail(
            verificationEmail,
            verificationPassword
        ) { result ->

            setLoading(false)

            when (result) {
                AuthResult.Success -> {
                    showDialog(
                        title = "Письмо отправлено",
                        message = "Письмо с подтверждением отправлено повторно.",
                        type = "info"
                    )
                }

                is AuthResult.Error -> {
                    showDialog(
                        title = "Ошибка отправки",
                        message = result.message,
                        type = "info"
                    )
                }
            }
        }
    }

    // продолжает работу после ошибки синхронизации
    fun continueAfterSyncError() {
        updateState {
            copy(navigateToMain = true)
        }
    }

    // сбрасывает состояние диалогового окна
    fun clearDialog() {
        updateState {
            copy(
                dialogTitle = null,
                dialogMessage = null,
                dialogType = null
            )
        }
    }

    // сбрасывает событие навигации
    fun clearNavigation() {
        updateState {
            copy(
                navigateToMain = false,
                navigateToLogin = false
            )
        }
    }

    // очищает сообщения об ошибках
    fun clearErrors() {
        updateState {
            copy(
                nameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null
            )
        }
    }

    // изменяет состояние загрузки
    private fun setLoading(value: Boolean) {
        updateState {
            copy(loading = value)
        }
    }

    // формирует состояние диалогового окна
    private fun showDialog(
        title: String,
        message: String,
        type: String
    ) {
        updateState {
            copy(
                dialogTitle = title,
                dialogMessage = message,
                dialogType = type
            )
        }
    }

    // обновляет состояние экрана
    private fun updateState(
        update: AuthUiState.() -> AuthUiState
    ) {
        _state.value = (_state.value ?: AuthUiState()).update()
    }
}