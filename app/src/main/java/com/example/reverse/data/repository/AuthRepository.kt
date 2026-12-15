package com.example.reverse.data.repository

import android.content.Context
import com.example.reverse.RetrofitClient
import com.example.reverse.SyncResponse
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

sealed class LoginResult {
    data class Success(val user: FirebaseUser) : LoginResult()
    object EmailNotVerified : LoginResult()
    data class Error(val message: String) : LoginResult()
}

sealed class AuthResult {
    object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class SyncResult {
    object Success : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class AuthRepository(context: Context) {

    private val auth = FirebaseAuth.getInstance()

    private val preferences = context.applicationContext
        .getSharedPreferences("reverse_profile", Context.MODE_PRIVATE)

    // определяет начальный экран по состоянию авторизации
    fun getStartDestination(): Boolean {
        val isGuest = preferences.getBoolean("guest_mode", false)
        val currentUser = auth.currentUser

        return isGuest || (currentUser != null && currentUser.isEmailVerified)
    }

    // выполняет вход пользователя
    fun login(
        email: String,
        password: String,
        callback: (LoginResult) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {
                    callback(
                        LoginResult.Error(
                            getRussianAuthError(task.exception)
                        )
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    auth.signOut()
                    callback(
                        LoginResult.Error("Не удалось получить данные аккаунта.")
                    )
                    return@addOnCompleteListener
                }

                user.reload().addOnCompleteListener { reloadTask ->

                    if (!reloadTask.isSuccessful) {
                        auth.signOut()
                        callback(
                            LoginResult.Error(
                                "Не удалось проверить подтверждение почты."
                            )
                        )
                        return@addOnCompleteListener
                    }

                    val updatedUser = auth.currentUser

                    if (updatedUser != null && updatedUser.isEmailVerified) {
                        preferences.edit()
                            .putBoolean("guest_mode", false)
                            .apply()

                        callback(LoginResult.Success(updatedUser))
                    } else {
                        auth.signOut()
                        callback(LoginResult.EmailNotVerified)
                    }
                }
            }
    }

    // регистрирует нового пользователя
    fun register(
        name: String,
        email: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {
                    callback(
                        AuthResult.Error(
                            getRussianAuthError(task.exception)
                        )
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    auth.signOut()
                    callback(
                        AuthResult.Error("Не удалось создать аккаунт.")
                    )
                    return@addOnCompleteListener
                }

                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()

                user.updateProfile(profileUpdates)
                    .addOnCompleteListener { profileTask ->

                        if (!profileTask.isSuccessful) {
                            auth.signOut()
                            callback(
                                AuthResult.Error(
                                    profileTask.exception?.localizedMessage
                                        ?: "Не удалось сохранить имя пользователя."
                                )
                            )
                            return@addOnCompleteListener
                        }

                        user.sendEmailVerification()
                            .addOnCompleteListener { emailTask ->

                                auth.signOut()

                                if (emailTask.isSuccessful) {
                                    callback(AuthResult.Success)
                                } else {
                                    callback(
                                        AuthResult.Error(
                                            getRussianAuthError(emailTask.exception)
                                        )
                                    )
                                }
                            }
                    }
            }
    }

    // отправляет письмо для сброса пароля
    fun resetPassword(
        email: String,
        callback: (AuthResult) -> Unit
    ) {
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {
                    callback(AuthResult.Success)
                } else {
                    callback(
                        AuthResult.Error(
                            getRussianAuthError(task.exception)
                        )
                    )
                }
            }
    }

    // повторно отправляет письмо подтверждения
    fun resendVerificationEmail(
        email: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {
                    callback(
                        AuthResult.Error(
                            getRussianAuthError(task.exception)
                        )
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    auth.signOut()
                    callback(
                        AuthResult.Error("Не удалось получить данные аккаунта.")
                    )
                    return@addOnCompleteListener
                }

                user.reload().addOnCompleteListener { reloadTask ->

                    if (!reloadTask.isSuccessful) {
                        auth.signOut()
                        callback(
                            AuthResult.Error(
                                "Не удалось проверить состояние аккаунта."
                            )
                        )
                        return@addOnCompleteListener
                    }

                    val updatedUser = auth.currentUser

                    if (updatedUser == null) {
                        auth.signOut()
                        callback(
                            AuthResult.Error("Не удалось получить данные аккаунта.")
                        )
                        return@addOnCompleteListener
                    }

                    if (updatedUser.isEmailVerified) {
                        auth.signOut()
                        callback(
                            AuthResult.Error(
                                "Эта почта уже подтверждена. Попробуйте войти ещё раз."
                            )
                        )
                        return@addOnCompleteListener
                    }

                    updatedUser.sendEmailVerification()
                        .addOnCompleteListener { emailTask ->

                            auth.signOut()

                            if (emailTask.isSuccessful) {
                                callback(AuthResult.Success)
                            } else {
                                callback(
                                    AuthResult.Error(
                                        getRussianAuthError(emailTask.exception)
                                    )
                                )
                            }
                        }
                }
            }
    }

    // выполняет вход в гостевом режиме
    fun guestLogin() {
        auth.signOut()

        preferences.edit()
            .putBoolean("guest_mode", true)
            .apply()
    }

    // синхронизирует данные пользователя с сервером
    fun syncUser(
        user: FirebaseUser,
        callback: (SyncResult) -> Unit
    ) {
        user.getIdToken(true)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token

                if (token.isNullOrEmpty()) {
                    callback(
                        SyncResult.Error("Не удалось получить токен Firebase.")
                    )
                    return@addOnSuccessListener
                }

                RetrofitClient.api.syncUser("Bearer $token")
                    .enqueue(object : Callback<SyncResponse> {

                        // обрабатывает успешный ответ сервера
                        override fun onResponse(
                            call: Call<SyncResponse>,
                            response: Response<SyncResponse>
                        ) {
                            if (response.isSuccessful &&
                                response.body()?.status == "OK"
                            ) {
                                callback(SyncResult.Success)
                            } else {
                                callback(
                                    SyncResult.Error(
                                        "Сервер не смог сохранить данные пользователя. " +
                                                "Попробуйте проверить подключение."
                                    )
                                )
                            }
                        }

                        // обрабатывает ошибку сетевого запроса
                        override fun onFailure(
                            call: Call<SyncResponse>,
                            error: Throwable
                        ) {
                            callback(
                                SyncResult.Error(
                                    "Ошибка подключения к серверу: " +
                                            (error.localizedMessage
                                                ?: error.javaClass.simpleName)
                                )
                            )
                        }
                    })
            }
            .addOnFailureListener {
                callback(
                    SyncResult.Error("Не удалось получить токен Firebase.")
                )
            }
    }

    // завершает текущую сессию пользователя
    fun signOut() {
        auth.signOut()
    }

    // преобразует ошибку авторизации в понятное сообщение
    private fun getRussianAuthError(exception: Exception?): String {
        if (exception == null) {
            return "Не удалось выполнить операцию. Попробуйте ещё раз."
        }

        if (exception is FirebaseNetworkException) {
            return "Нет подключения к интернету. Проверьте соединение."
        }

        if (exception is FirebaseTooManyRequestsException) {
            return "Слишком много попыток. Попробуйте позже."
        }

        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_WRONG_PASSWORD" ->
                    "Неверная почта или пароль."

                "ERROR_USER_NOT_FOUND" ->
                    "Аккаунт с такой почтой не найден."

                "ERROR_USER_DISABLED" ->
                    "Этот аккаунт заблокирован."

                "ERROR_INVALID_EMAIL" ->
                    "Указан некорректный адрес электронной почты."

                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "Аккаунт с такой почтой уже существует."

                "ERROR_WEAK_PASSWORD" ->
                    "Пароль слишком простой. Используйте не менее 6 символов."

                "ERROR_TOO_MANY_REQUESTS" ->
                    "Слишком много попыток. Попробуйте позже."

                else ->
                    "Не удалось выполнить операцию. Проверьте введённые данные."
            }
        }

        return "Произошла ошибка. Попробуйте ещё раз."
    }
}