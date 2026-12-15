package com.example.reverse.data.repository

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.reverse.AvatarResponse
import com.example.reverse.RetrofitClient
import com.google.firebase.auth.FirebaseAuth
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream

class AvatarRepository(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    // возвращает локальный файл фотографии профиля
    private fun getAvatarFile(): File {
        return File(appContext.filesDir, "avatar.jpg")
    }

    // сохраняет фотографию профиля на устройстве
    fun saveAvatarLocally(
        uri: Uri,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val photoFile = getAvatarFile()

            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(photoFile).use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                onError("Не удалось открыть фотографию")
                return
            }

            onSuccess(photoFile)

        } catch (e: Exception) {
            Log.e("REVERSE_AVATAR", "Ошибка сохранения фотографии", e)
            onError("Не удалось сохранить фотографию")
        }
    }

    // отправляет фотографию профиля на сервер
    fun uploadAvatar(
        photoFile: File,
        onError: (String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token
                    ?: return@addOnSuccessListener

                val requestBody = photoFile.asRequestBody(
                    "image/jpeg".toMediaType()
                )

                val photoPart = MultipartBody.Part.createFormData(
                    "file",
                    photoFile.name,
                    requestBody
                )

                RetrofitClient.api.uploadProfileAvatar(
                    "Bearer $token",
                    photoPart
                ).enqueue(object : Callback<AvatarResponse> {

                    // обрабатывает успешный ответ сервера
                    override fun onResponse(
                        call: Call<AvatarResponse>,
                        response: Response<AvatarResponse>
                    ) {
                        if (response.isSuccessful) {
                            Log.d(
                                "REVERSE_AVATAR",
                                "Фотография отправлена на сервер"
                            )
                        } else {
                            Log.e(
                                "REVERSE_AVATAR",
                                "Ошибка отправки: ${response.code()} ${response.errorBody()?.string()}"
                            )
                            onError("Не удалось синхронизировать фотографию")
                        }
                    }

                    // обрабатывает ошибку сетевого запроса
                    override fun onFailure(
                        call: Call<AvatarResponse>,
                        t: Throwable
                    ) {
                        Log.e("REVERSE_AVATAR", "Ошибка соединения", t)
                        onError("Не удалось подключиться к серверу")
                    }
                })
            }
            .addOnFailureListener {
                Log.e("REVERSE_AVATAR", "Не удалось получить токен", it)
                onError("Не удалось подтвердить аккаунт")
            }
    }

    // загружает фотографию профиля с сервера
    fun downloadAvatar(onComplete: () -> Unit = {}) {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token
                    ?: return@addOnSuccessListener

                RetrofitClient.api.getProfileAvatar(
                    "Bearer $token"
                ).enqueue(object : Callback<ResponseBody> {

                    // обрабатывает успешный ответ сервера
                    override fun onResponse(
                        call: Call<ResponseBody>,
                        response: Response<ResponseBody>
                    ) {
                        if (!response.isSuccessful) {
                            Log.d(
                                "REVERSE_AVATAR",
                                "Фотография ещё не загружена на сервер: ${response.code()}"
                            )
                            return
                        }

                        val body = response.body() ?: return

                        Thread {
                            try {
                                val photoFile = getAvatarFile()

                                body.byteStream().use { input ->
                                    FileOutputStream(photoFile).use { output ->
                                        input.copyTo(output)
                                    }
                                }

                                mainHandler.post {
                                    onComplete()
                                }

                            } catch (e: Exception) {
                                Log.e(
                                    "REVERSE_AVATAR",
                                    "Ошибка получения фотографии",
                                    e
                                )
                            } finally {
                                body.close()
                            }
                        }.start()
                    }

                    // обрабатывает ошибку сетевого запроса
                    override fun onFailure(
                        call: Call<ResponseBody>,
                        t: Throwable
                    ) {
                        Log.e("REVERSE_AVATAR", "Ошибка загрузки аватара", t)
                    }
                })
            }
            .addOnFailureListener {
                Log.e(
                    "REVERSE_AVATAR",
                    "Ошибка получения Firebase-токена",
                    it
                )
            }
    }

    // удаляет локальную фотографию профиля
    fun deleteAvatarLocally() {
        val photoFile = getAvatarFile()

        if (photoFile.exists()) {
            photoFile.delete()
        }
    }

    // удаляет фотографию профиля
    fun deleteAvatar(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            onError("Не удалось определить аккаунт")
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token
                    ?: run {
                        onError("Не удалось подтвердить аккаунт")
                        return@addOnSuccessListener
                    }

                RetrofitClient.api.deleteProfileAvatar(
                    "Bearer $token"
                ).enqueue(object : Callback<AvatarResponse> {

                    // обрабатывает успешный ответ сервера
                    override fun onResponse(
                        call: Call<AvatarResponse>,
                        response: Response<AvatarResponse>
                    ) {
                        if (response.isSuccessful) {
                            deleteAvatarLocally()
                            onSuccess()
                        } else {
                            Log.e(
                                "REVERSE_AVATAR",
                                "Ошибка удаления: ${response.code()}"
                            )
                            onError("Не удалось удалить фотографию с сервера")
                        }
                    }

                    // обрабатывает ошибку сетевого запроса
                    override fun onFailure(
                        call: Call<AvatarResponse>,
                        t: Throwable
                    ) {
                        Log.e("REVERSE_AVATAR", "Ошибка удаления аватара", t)
                        onError("Не удалось подключиться к серверу")
                    }
                })
            }
            .addOnFailureListener {
                Log.e("REVERSE_AVATAR", "Не удалось получить токен", it)
                onError("Не удалось подтвердить аккаунт")
            }
    }
}