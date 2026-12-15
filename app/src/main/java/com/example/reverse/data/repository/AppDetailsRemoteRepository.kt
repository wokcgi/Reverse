package com.example.reverse.data.repository

import com.example.reverse.ApiService
import com.example.reverse.AppCheckUpload
import com.example.reverse.CheckSaveResponse
import com.example.reverse.DeletionRequestResponse
import com.example.reverse.DeletionRequestUpload
import com.example.reverse.PermissionUpload
import com.example.reverse.RetrofitClient
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RemoteOperationResult(
    val success: Boolean,
    val message: String,
    val requestId: Long? = null
)

class AppDetailsRemoteRepository(
    private val api: ApiService = RetrofitClient.api,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    // отправляет результат проверки на сервер
    suspend fun saveCheck(
        packageName: String,
        appName: String,
        score: Int,
        mode: String,
        permissions: List<PermissionUpload>
    ): RemoteOperationResult {

        return try {
            val user = auth.currentUser

            if (user == null || !user.isEmailVerified) {
                return RemoteOperationResult(
                    success = false,
                    message = "Пользователь не авторизован"
                )
            }

            val token = user.getIdToken(false).awaitTask().token
                ?: return RemoteOperationResult(
                    success = false,
                    message = "Не удалось получить токен Firebase"
                )

            val checkData = AppCheckUpload(
                package_name = packageName,
                app_name = appName,
                privacy_score = if (mode == "privacy") score else null,
                check_type = mode,
                permissions = permissions
            )

            val response = api.saveCheck(
                "Bearer $token",
                checkData
            ).awaitResponse()

            if (response.isSuccessful) {
                RemoteOperationResult(
                    success = true,
                    message = "Проверка сохранена",
                    requestId = response.body()?.check_id
                )
            } else {
                RemoteOperationResult(
                    success = false,
                    message = "Ошибка сохранения: ${response.code()}"
                )
            }

        } catch (e: Exception) {
            RemoteOperationResult(
                success = false,
                message = e.message ?: "Ошибка подключения к серверу"
            )
        }
    }

    // отправляет запрос на удаление данных
    suspend fun saveDeletionRequest(
        appName: String,
        requestText: String
    ): RemoteOperationResult {

        return try {
            val user = auth.currentUser

            if (user == null || !user.isEmailVerified) {
                return RemoteOperationResult(
                    success = false,
                    message = "Требуется подтверждённый аккаунт"
                )
            }

            val token = user.getIdToken(false).awaitTask().token
                ?: return RemoteOperationResult(
                    success = false,
                    message = "Не удалось получить токен Firebase"
                )

            val requestData = DeletionRequestUpload(
                service_name = appName,
                request_text = requestText
            )

            val response = api.saveDeletionRequest(
                "Bearer $token",
                requestData
            ).awaitResponse()

            if (response.isSuccessful) {
                RemoteOperationResult(
                    success = true,
                    message = "Заявление сохранено",
                    requestId = response.body()?.request_id
                )
            } else {
                RemoteOperationResult(
                    success = false,
                    message = "Ошибка сохранения: ${response.code()}"
                )
            }

        } catch (e: Exception) {
            RemoteOperationResult(
                success = false,
                message = e.message ?: "Нет подключения к серверу"
            )
        }
    }

    // ожидает завершения сетевого запроса и возвращает ответ
    private suspend fun <T> Call<T>.awaitResponse(): Response<T> =
        suspendCancellableCoroutine { continuation ->

            enqueue(object : Callback<T> {

                // обрабатывает успешный ответ сервера
                override fun onResponse(
                    call: Call<T>,
                    response: Response<T>
                ) {
                    if (continuation.isActive) {
                        continuation.resume(response)
                    }
                }

                // обрабатывает ошибку сетевого запроса
                override fun onFailure(
                    call: Call<T>,
                    error: Throwable
                ) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
            })

            continuation.invokeOnCancellation {
                cancel()
            }
        }

    // ожидает завершения задачи firebase и возвращает результат
    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { continuation ->

            addOnSuccessListener { result ->
                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }

            addOnFailureListener { error ->
                if (continuation.isActive) {
                    continuation.resumeWithException(error)
                }
            }

            addOnCanceledListener {
                continuation.cancel()
            }
        }
}