package com.example.reverse.data.repository

import android.content.Context
import com.example.reverse.AppCheckHistory
import com.example.reverse.DeleteHistoryResponse
import com.example.reverse.HistoryResponse
import com.example.reverse.HistoryStorage
import com.example.reverse.RetrofitClient
import com.example.reverse.data.model.HistoryItem
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val auth = FirebaseAuth.getInstance()

    private var historyCall: Call<HistoryResponse>? = null
    private var deleteCall: Call<DeleteHistoryResponse>? = null

    // загружает историю проверок
    fun loadHistory(
        onSuccess: (List<HistoryItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        historyCall?.cancel()
        historyCall = null

        val user = auth.currentUser

        if (user == null || !user.isEmailVerified) {
            onSuccess(getLocalHistory())
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token

                if (token.isNullOrBlank()) {
                    onError("Не удалось получить токен пользователя")
                    return@addOnSuccessListener
                }

                val call = RetrofitClient.api.getChecks("Bearer $token")
                historyCall = call

                call.enqueue(object : Callback<HistoryResponse> {

                    // обрабатывает успешный ответ сервера
                    override fun onResponse(
                        call: Call<HistoryResponse>,
                        response: Response<HistoryResponse>
                    ) {
                        if (historyCall !== call) return

                        historyCall = null

                        if (response.isSuccessful) {

                            val checks = response.body()?.checks

                            if (checks != null) {
                                onSuccess(getServerHistory(checks))
                            } else {
                                onError("Не удалось получить историю")
                            }

                        } else {
                            onError(
                                "Ошибка загрузки истории: ${response.code()}"
                            )
                        }
                    }

                    // обрабатывает ошибку сетевого запроса
                    override fun onFailure(
                        call: Call<HistoryResponse>,
                        t: Throwable
                    ) {
                        if (historyCall !== call) return

                        historyCall = null

                        if (!call.isCanceled) {
                            onError("Не удалось подключиться к серверу")
                        }
                    }
                })
            }
            .addOnFailureListener { error ->
                onError(
                    "Не удалось получить токен Firebase.\n\n" +
                            (error.localizedMessage
                                ?: "Проверьте подключение к интернету.")
                )
            }
    }

    // очищает историю проверок
    fun clearHistory(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null || !user.isEmailVerified) {
            HistoryStorage.clear(appContext)
            onSuccess()
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token

                if (token.isNullOrBlank()) {
                    onError("Не удалось получить токен пользователя")
                    return@addOnSuccessListener
                }

                deleteCall?.cancel()

                val call = RetrofitClient.api.deleteChecks("Bearer $token")
                deleteCall = call

                call.enqueue(object : Callback<DeleteHistoryResponse> {

                    // обрабатывает успешный ответ сервера
                    override fun onResponse(
                        call: Call<DeleteHistoryResponse>,
                        response: Response<DeleteHistoryResponse>
                    ) {
                        if (deleteCall !== call) return

                        deleteCall = null

                        if (response.isSuccessful) {
                            HistoryStorage.clear(appContext)
                            onSuccess()
                        } else {
                            onError(
                                "Не удалось очистить историю: ${response.code()}"
                            )
                        }
                    }

                    // обрабатывает ошибку сетевого запроса
                    override fun onFailure(
                        call: Call<DeleteHistoryResponse>,
                        t: Throwable
                    ) {
                        if (deleteCall !== call) return

                        deleteCall = null

                        if (!call.isCanceled) {
                            onError("Не удалось подключиться к серверу")
                        }
                    }
                })
            }
            .addOnFailureListener { error ->
                onError(
                    "Не удалось получить токен Firebase.\n\n" +
                            (error.localizedMessage
                                ?: "Проверьте подключение к интернету.")
                )
            }
    }

    // преобразует данные истории, полученные с сервера
    private fun getServerHistory(
        checks: List<AppCheckHistory>
    ): List<HistoryItem> {

        val result = mutableListOf<HistoryItem>()

        for (record in checks) {
            result.add(
                HistoryItem(
                    appName = record.app_name,
                    packageName = record.package_name,
                    date = formatServerDate(record.checked_at),
                    checkType = record.check_type,
                    score = record.privacy_score
                )
            )
        }

        return result
    }

    // получает локальную историю проверок
    private fun getLocalHistory(): List<HistoryItem> {

        val history = HistoryStorage.getHistory(appContext)
        val result = mutableListOf<HistoryItem>()

        for (i in 0 until history.length()) {

            val record = history.optJSONObject(i) ?: continue

            val packageName = record.optString("packageName")
            val appName = record.optString("appName")
            val score = record.optInt("score")
            val timestamp = record.optLong("date")

            val formattedDate = SimpleDateFormat(
                "dd.MM.yyyy, HH:mm",
                Locale.getDefault()
            ).format(Date(timestamp))

            result.add(
                HistoryItem(
                    appName = appName,
                    packageName = packageName,
                    date = formattedDate,
                    checkType = "privacy",
                    score = score
                )
            )
        }

        return result
    }

    // преобразует дату сервера в формат для интерфейса
    private fun formatServerDate(date: String): String {
        return try {

            val normalizedDate = Regex("(\\.\\d{3})\\d+")
                .replace(date) { match ->
                    match.groupValues[1]
                }

            val dateFormat = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                Locale.getDefault()
            )

            val parsedDate = dateFormat.parse(normalizedDate)

            val resultFormat = SimpleDateFormat(
                "dd.MM.yyyy, HH:mm",
                Locale.getDefault()
            )

            if (parsedDate != null) {
                resultFormat.format(parsedDate)
            } else {
                date
            }

        } catch (e: Exception) {
            date
        }
    }

    // отменяет активные сетевые запросы
    fun cancelRequests() {
        historyCall?.cancel()
        historyCall = null

        deleteCall?.cancel()
        deleteCall = null
    }
}