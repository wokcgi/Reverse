package com.example.reverse.data.repository

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.reverse.HistoryStorage
import com.example.reverse.data.PermissionChecker
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeRepository(context: Context) {

    private val appContext = context.applicationContext

    private val packageManager = appContext.packageManager

    private val prefs = appContext.getSharedPreferences(
        "reverse_data",
        Context.MODE_PRIVATE
    )

    data class DevicePrivacyResult(
        val score: Int,
        val installedApps: Int,
        val grantedPermissions: Int,
        val fingerprint: String
    )

    // пересчитывает оценку приватности устройства
    fun refreshPrivacyScore(): DevicePrivacyResult {

        val result = scanInstalledApps()

        prefs.edit()
            .putString("device_privacy_fingerprint", result.fingerprint)
            .putInt("device_privacy_score", result.score)
            .putInt("device_installed_apps", result.installedApps)
            .putInt("device_granted_permissions", result.grantedPermissions)
            .apply()

        return result
    }

    // возвращает список установленных приложений
    private fun getInstalledApps(): List<PackageInfo> {

        return if (Build.VERSION.SDK_INT >= 33) {

            packageManager.getInstalledPackages(
                PackageManager.PackageInfoFlags.of(
                    PackageManager.GET_PERMISSIONS.toLong()
                )
            )

        } else {

            @Suppress("DEPRECATION")
            packageManager.getInstalledPackages(
                PackageManager.GET_PERMISSIONS
            )
        }
    }

    // возвращает вес риска для разрешения
    private fun getPermissionWeight(permission: String): Int {

        return when {
            permission.contains("LOCATION") -> 10
            permission.contains("CAMERA") -> 8
            permission.contains("RECORD_AUDIO") -> 10
            permission.contains("CONTACTS") -> 8
            permission.contains("SMS") -> 12
            permission.contains("CALL_LOG") -> 12
            permission.contains("PHONE") -> 8
            permission.contains("CALENDAR") -> 5
            permission.contains("BODY_SENSORS") -> 5
            permission.contains("READ_MEDIA") -> 6
            permission.contains("READ_EXTERNAL_STORAGE") -> 6
            permission.contains("WRITE_EXTERNAL_STORAGE") -> 6
            permission.contains("BLUETOOTH") -> 4
            permission.contains("ACTIVITY_RECOGNITION") -> 5
            else -> 4
        }
    }

    // анализирует разрешения установленных приложений
    private fun scanInstalledApps(): DevicePrivacyResult {

        val installedApps = getInstalledApps()

        var totalScore = 0
        var grantedPermissions = 0

        val fingerprintData = mutableListOf<String>()

        for (app in installedApps) {

            val packageName = app.packageName

            fingerprintData.add("APP:$packageName")

            val permissions = app.requestedPermissions
            val flags = app.requestedPermissionsFlags

            var appPenalty = 0

            if (permissions != null) {

                for (i in permissions.indices) {

                    val permission = permissions[i]

                    if (!PermissionChecker.isDangerousPermission(
                            packageManager,
                            permission
                        )
                    ) {
                        continue
                    }

                    val isGranted = flags != null &&
                            i < flags.size &&
                            (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0

                    fingerprintData.add(
                        "$packageName:$permission:$isGranted"
                    )

                    if (isGranted) {
                        grantedPermissions++
                        appPenalty += getPermissionWeight(permission)
                    }
                }
            }

            val appScore = (100 - appPenalty).coerceAtLeast(0)

            totalScore += appScore
        }

        val score = if (installedApps.isEmpty()) {
            100
        } else {
            totalScore / installedApps.size
        }

        val fingerprintText = fingerprintData
            .sorted()
            .joinToString("|")

        val fingerprint = MessageDigest
            .getInstance("SHA-256")
            .digest(fingerprintText.toByteArray())
            .joinToString("") {
                "%02x".format(it)
            }

        return DevicePrivacyResult(
            score = score,
            installedApps = installedApps.size,
            grantedPermissions = grantedPermissions,
            fingerprint = fingerprint
        )
    }

    // возвращает сведения о последней проверке
    fun getLatestActivity(): String {

        val history = HistoryStorage.getHistory(appContext)

        if (history.length() == 0) {
            return "Пока нет сохранённых проверок"
        }

        val latestRecord = history.optJSONObject(0)
            ?: return "Пока нет сохранённых проверок"

        val appName = latestRecord.optString(
            "appName",
            "Неизвестное приложение"
        )

        val score = latestRecord.optInt("score", -1)
        val timestamp = latestRecord.optLong("date", 0L)

        val dateText = if (timestamp > 0) {
            SimpleDateFormat(
                "dd.MM.yyyy, HH:mm",
                Locale.getDefault()
            ).format(Date(timestamp))
        } else {
            ""
        }

        val result = StringBuilder()

        result.append(appName)

        if (dateText.isNotEmpty()) {
            result.append("\n")
            result.append(dateText)
        }

        if (score >= 0) {
            result.append("\n")
            result.append("Privacy Score: $score/100")
        }

        return result.toString()
    }

    // сохраняет запись истории
    fun saveHistory(type: String, app: String) {

        val appScores = mapOf(
            "Spotify" to 92,
            "Instagram" to 74,
            "Telegram" to 88,
            "TikTok" to 61,
            "YouTube" to 85
        )

        val score = appScores[app] ?: 0

        HistoryStorage.save(
            appContext,
            "main_$app",
            "$app — $type",
            score
        )
    }

    // получает список избранных приложений
    fun getFavorites(): Set<String> {

        return prefs.getStringSet(
            "favorites",
            emptySet()
        )?.toSet() ?: emptySet()
    }

    // изменяет состояние избранного приложения
    fun toggleFavorite(app: String): Set<String> {

        val favorites = prefs.getStringSet(
            "favorites",
            emptySet()
        )?.toMutableSet() ?: mutableSetOf()

        if (favorites.contains(app)) {
            favorites.remove(app)
        } else {
            favorites.add(app)
        }

        prefs.edit()
            .putStringSet("favorites", favorites.toSet())
            .apply()

        return favorites
    }
}