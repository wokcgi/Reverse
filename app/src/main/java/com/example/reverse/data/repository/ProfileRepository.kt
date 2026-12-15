package com.example.reverse.data.repository

import android.content.Context
import com.example.reverse.HistoryResponse
import com.example.reverse.HistoryStorage
import com.example.reverse.ReminderScheduler
import com.example.reverse.RetrofitClient
import com.example.reverse.ThemeManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class ProfileData(
    val name: String,
    val email: String,
    val checksCount: Int,
    val appsCount: Int
)

class ProfileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val auth = FirebaseAuth.getInstance()

    private val reminderPreferencesName = "reverse_reminder_settings"
    private val reminderKey = "weekly_reminder_enabled"

    // загружает данные профиля
    fun loadProfile(
        onSuccess: (ProfileData) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null) {
            onError("Пользователь не авторизован")
            return
        }

        val name = user.displayName ?: "Пользователь"
        val email = user.email ?: ""

        val localHistory = HistoryStorage.getHistory(appContext)
        val localPackages = mutableSetOf<String>()

        for (i in 0 until localHistory.length()) {
            val record = localHistory.optJSONObject(i) ?: continue
            val packageName = record.optString("packageName")

            if (packageName.isNotBlank()) {
                localPackages.add(packageName)
            }
        }

        val localChecksCount = localHistory.length()
        val localAppsCount = localPackages.size

        if (!user.isEmailVerified) {
            onSuccess(
                ProfileData(
                    name = name,
                    email = email,
                    checksCount = localChecksCount,
                    appsCount = localAppsCount
                )
            )
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                val token = tokenResult.token

                if (token == null) {
                    onSuccess(
                        ProfileData(
                            name,
                            email,
                            localChecksCount,
                            localAppsCount
                        )
                    )
                    return@addOnSuccessListener
                }

                RetrofitClient.api.getChecks("Bearer $token")
                    .enqueue(object : Callback<HistoryResponse> {

                        // обрабатывает успешный ответ сервера
                        override fun onResponse(
                            call: Call<HistoryResponse>,
                            response: Response<HistoryResponse>
                        ) {
                            if (response.isSuccessful) {

                                val checks = response.body()?.checks
                                    ?: emptyList()

                                val allPackages = localPackages.toMutableSet()

                                for (check in checks) {
                                    if (check.package_name.isNotBlank()) {
                                        allPackages.add(check.package_name)
                                    }
                                }

                                onSuccess(
                                    ProfileData(
                                        name = name,
                                        email = email,
                                        checksCount = maxOf(
                                            localChecksCount,
                                            checks.size
                                        ),
                                        appsCount = allPackages.size
                                    )
                                )

                            } else {
                                onSuccess(
                                    ProfileData(
                                        name,
                                        email,
                                        localChecksCount,
                                        localAppsCount
                                    )
                                )
                            }
                        }

                        // обрабатывает ошибку сетевого запроса
                        override fun onFailure(
                            call: Call<HistoryResponse>,
                            t: Throwable
                        ) {
                            onSuccess(
                                ProfileData(
                                    name,
                                    email,
                                    localChecksCount,
                                    localAppsCount
                                )
                            )
                        }
                    })
            }
            .addOnFailureListener {
                onSuccess(
                    ProfileData(
                        name,
                        email,
                        localChecksCount,
                        localAppsCount
                    )
                )
            }
    }

    // сохраняет имя пользователя
    fun saveProfileName(
        name: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null) {
            onResult(false, "Пользователь не авторизован")
            return
        }

        val updates = UserProfileChangeRequest.Builder()
            .setDisplayName(name)
            .build()

        user.updateProfile(updates)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {
                    onResult(true, "Ваши данные успешно обновлены.")
                } else {
                    onResult(
                        false,
                        task.exception?.localizedMessage
                            ?: "Не удалось сохранить изменения"
                    )
                }
            }
    }

    // проверяет настройку еженедельного напоминания
    fun isWeeklyReminderEnabled(): Boolean {
        return appContext.getSharedPreferences(
            reminderPreferencesName,
            Context.MODE_PRIVATE
        ).getBoolean(reminderKey, false)
    }

    // сохраняет состояние еженедельного напоминания
    fun setWeeklyReminderEnabled(enabled: Boolean) {

        if (enabled) {
            ReminderScheduler.schedule(appContext)
        } else {
            ReminderScheduler.cancel(appContext)
        }

        appContext.getSharedPreferences(
            reminderPreferencesName,
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean(reminderKey, enabled)
            .apply()
    }

    // возвращает текущую тему оформления
    fun getCurrentTheme(): String {
        return ThemeManager.getCurrentTheme(appContext)
    }

    // сохраняет выбранную тему оформления
    fun saveTheme(theme: String) {
        ThemeManager.saveTheme(appContext, theme)
    }

    // выполняет вспомогательную операцию logout
    fun logout() {
        appContext.getSharedPreferences(
            "reverse_profile",
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean("guest_mode", false)
            .apply()

        auth.signOut()
    }
}