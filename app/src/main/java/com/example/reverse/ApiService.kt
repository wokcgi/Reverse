package com.example.reverse

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.DELETE
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.Streaming

data class SyncResponse(
    val status: String,
    val message: String,
    val email: String?
)

data class PermissionUpload(
    val permission_name: String,
    val is_granted: Boolean,
    val risk_level: String
)

data class AppCheckUpload(
    val package_name: String,
    val app_name: String,
    val privacy_score: Int?,
    val check_type: String,
    val permissions: List<PermissionUpload>
)

data class CheckSaveResponse(
    val status: String,
    val message: String,
    val check_id: Long
)

data class AvatarResponse(
    val status: String,
    val message: String
)

interface ApiService {

    @POST("auth/sync")
    // синхронизирует данные пользователя с сервером
    fun syncUser(
        @Header("Authorization") authorization: String
    ): Call<SyncResponse>

    @POST("checks")
    // отправляет результат проверки на сервер
    fun saveCheck(
        @Header("Authorization") authorization: String,
        @Body data: AppCheckUpload
    ): Call<CheckSaveResponse>

    @GET("checks")
    // получает историю проверок с сервера
    fun getChecks(
        @Header("Authorization") authorization: String
    ): Call<HistoryResponse>

    @DELETE("checks")
    // удаляет историю проверок на сервере
    fun deleteChecks(
        @Header("Authorization") authorization: String
    ): Call<DeleteHistoryResponse>

    @POST("deletion-requests")
    // отправляет запрос на удаление данных
    fun saveDeletionRequest(
        @Header("Authorization") authorization: String,
        @Body data: DeletionRequestUpload
    ): Call<DeletionRequestResponse>

    @Multipart
    @POST("profile/avatar")
    // загружает фотографию профиля на сервер
    fun uploadProfileAvatar(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): Call<AvatarResponse>

    @Streaming
    @GET("profile/avatar")
    // получает фотографию профиля с сервера
    fun getProfileAvatar(
        @Header("Authorization") authorization: String
    ): Call<ResponseBody>

    @DELETE("profile/avatar")
    // удаляет фотографию профиля с сервера
    fun deleteProfileAvatar(
        @Header("Authorization") authorization: String
    ): Call<AvatarResponse>
}

data class AppCheckHistory(
    val id: Long,
    val app_name: String,
    val package_name: String,
    val privacy_score: Int?,
    val check_type: String,
    val checked_at: String,
    val permissions_count: Int
)

data class HistoryResponse(
    val status: String,
    val checks: List<AppCheckHistory>
)

data class DeleteHistoryResponse(
    val status: String,
    val message: String
)

data class DeletionRequestUpload(
    val service_name: String,
    val request_text: String
)

data class DeletionRequestResponse(
    val status: String,
    val message: String,
    val request_id: Long
)