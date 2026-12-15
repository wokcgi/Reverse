package com.example.reverse.data.repository

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.example.reverse.HistoryStorage
import com.example.reverse.data.model.AppDetailsData
import com.example.reverse.data.model.AppPermissionInfo
import com.example.reverse.logic.PermissionInput
import com.example.reverse.logic.PrivacyScoreCalculator
import com.example.reverse.logic.PrivacyScoreResult

class AppDetailsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    // получает сведения о приложении и рассчитывает его оценку
    fun loadAppDetails(
        packageName: String,
        mode: String
    ): AppDetailsData {

        val appInfo = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, 0)
        }

        val packageInfo = getPackageInformation(packageName)

        val appName = packageManager
            .getApplicationLabel(appInfo)
            .toString()

        val icon = packageManager.getApplicationIcon(appInfo)
        val version = packageInfo.versionName ?: "Неизвестна"

        val requestedPermissions =
            packageInfo.requestedPermissions ?: emptyArray()

        val permissions = requestedPermissions.map { permission ->

            val dangerous = isDangerousPermission(permission)

            val granted = packageManager.checkPermission(
                permission,
                packageName
            ) == PackageManager.PERMISSION_GRANTED

            AppPermissionInfo(
                permission = permission,
                name = getPermissionName(permission),
                shortName = permission.substringAfterLast("."),
                isGranted = granted,
                isDangerous = dangerous
            )
        }

        val grantedCount = permissions.count {
            it.isGranted
        }

        val scoreData = if (
            mode == "privacy" || mode == "permissions"
        ) {
            calculatePrivacyScore(permissions)
        } else {
            null
        }

        val score = scoreData?.score
        val riskText = scoreData?.riskText ?: ""
        val description = scoreData?.description ?: ""
        val recommendations = scoreData?.recommendations ?: emptyList()

        if (score != null) {
            HistoryStorage.save(
                appContext,
                packageName,
                appName,
                score
            )
        }

        return AppDetailsData(
            appName = appName,
            version = version,
            icon = icon,
            permissions = permissions,
            grantedCount = grantedCount,
            score = score,
            riskText = riskText,
            description = description,
            recommendations = recommendations
        )
    }

    // получает сведения о пакете приложения
    private fun getPackageInformation(packageName: String): PackageInfo {

        return if (Build.VERSION.SDK_INT >= 33) {

            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(
                    PackageManager.GET_PERMISSIONS.toLong()
                )
            )

        } else {

            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_PERMISSIONS
            )
        }
    }

    // проверяет, относится ли разрешение к опасным
    private fun isDangerousPermission(permission: String): Boolean {

        return try {
            val info = packageManager.getPermissionInfo(permission, 0)

            (info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE) ==
                    PermissionInfo.PROTECTION_DANGEROUS

        } catch (e: Exception) {
            false
        }
    }

    // преобразует системное имя разрешения в понятное название
    private fun getPermissionName(permission: String): String {

        return when {
            permission.contains("CAMERA") -> "Камера"
            permission.contains("RECORD_AUDIO") -> "Микрофон"
            permission.contains("LOCATION") -> "Местоположение"
            permission.contains("CONTACTS") -> "Контакты"
            permission.contains("SMS") -> "SMS-сообщения"
            permission.contains("CALENDAR") -> "Календарь"
            permission.contains("CALL_LOG") -> "Журнал вызовов"
            permission.contains("PHONE") -> "Данные телефона"

            permission.contains("READ_EXTERNAL_STORAGE") ||
                    permission.contains("WRITE_EXTERNAL_STORAGE") ||
                    permission.contains("READ_MEDIA") -> "Файлы и медиа"

            permission.contains("BLUETOOTH") -> "Bluetooth"
            permission.contains("BODY_SENSORS") -> "Датчики устройства"

            permission.contains("INTERNET") ||
                    permission.contains("NETWORK_STATE") -> "Доступ к сети"

            else -> permission.substringAfterLast(".")
        }
    }

    // рассчитывает оценку приватности по разрешениям
    private fun calculatePrivacyScore(
        permissions: List<AppPermissionInfo>
    ): PrivacyScoreResult {
        return PrivacyScoreCalculator.calculate(
            permissions.map {
                PermissionInput(
                    shortName = it.shortName,
                    isGranted = it.isGranted,
                    isDangerous = it.isDangerous
                )
            }
        )
    }

    private data class ScoreResult(
        val score: Int,
        val riskText: String,
        val description: String,
        val recommendations: List<String>
    )
}