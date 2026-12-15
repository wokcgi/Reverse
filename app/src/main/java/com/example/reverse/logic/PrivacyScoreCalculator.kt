package com.example.reverse.logic

/**
 * Минимальные данные разрешения, необходимые для расчёта.
 * Не зависит от Android SDK, PackageManager, сети или базы данных.
 */
data class PermissionInput(
    val shortName: String,
    val isGranted: Boolean,
    val isDangerous: Boolean
)

data class PrivacyScoreResult(
    val score: Int,
    val riskText: String,
    val description: String,
    val recommendations: List<String>
)

/**
 * Расчёт Privacy Score для отдельного приложения.
 *
 * Сохраняет правила AppDetailsRepository:
 * - учитываются только опасные и предоставленные разрешения;
 * - несколько разрешений одной категории учитываются один раз;
 * - веса применяются по категориям.
 */
object PrivacyScoreCalculator {

    private val riskWeights = mapOf(
        "location" to 20,
        "camera" to 15,
        "microphone" to 15,
        "contacts" to 20,
        "sms" to 25,
        "calls" to 20,
        "calendar" to 10,
        "media" to 10,
        "phone" to 10,
        "bluetooth" to 8,
        "sensors" to 10
    )

    private val riskPermissions = mapOf(
        "location" to listOf(
            "ACCESS_FINE_LOCATION",
            "ACCESS_COARSE_LOCATION",
            "ACCESS_BACKGROUND_LOCATION"
        ),
        "camera" to listOf("CAMERA"),
        "microphone" to listOf("RECORD_AUDIO"),
        "contacts" to listOf("READ_CONTACTS", "WRITE_CONTACTS"),
        "sms" to listOf("READ_SMS", "SEND_SMS", "RECEIVE_SMS"),
        "calls" to listOf("READ_CALL_LOG", "WRITE_CALL_LOG"),
        "calendar" to listOf("READ_CALENDAR", "WRITE_CALENDAR"),
        "media" to listOf(
            "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES",
            "READ_MEDIA_VIDEO",
            "READ_MEDIA_AUDIO"
        ),
        "phone" to listOf("READ_PHONE_STATE", "READ_PHONE_NUMBERS"),
        "bluetooth" to listOf("BLUETOOTH_CONNECT", "BLUETOOTH_SCAN"),
        "sensors" to listOf("BODY_SENSORS")
    )

    // рассчитывает оценку приватности по списку разрешений
    fun calculate(permissions: List<PermissionInput>): PrivacyScoreResult {
        val grantedCategories = mutableSetOf<String>()

        for (permission in permissions) {
            if (!permission.isDangerous || !permission.isGranted) continue

            for ((category, names) in riskPermissions) {
                if (permission.shortName in names) {
                    grantedCategories.add(category)
                }
            }
        }

        val totalRisk = grantedCategories.sumOf { riskWeights[it] ?: 0 }
        val score = (100 - totalRisk).coerceAtLeast(0)
        val riskText = PrivacyRiskLevel.fromScore(score)

        val description = when (riskText) {
            "Низкий риск" ->
                "Обнаружено немного предоставленных чувствительных разрешений."
            "Средний риск" ->
                "Приложение имеет доступ к некоторым категориям личных данных."
            else ->
                "Обнаружено несколько категорий предоставленных чувствительных разрешений."
        }

        val recommendations = mutableListOf<String>()

        if ("location" in grantedCategories) {
            recommendations.add(
                "Проверь доступ к геолокации. Если возможно, используй разрешение только во время работы приложения."
            )
        }
        if ("camera" in grantedCategories) {
            recommendations.add(
                "Проверь, действительно ли приложению необходим постоянный доступ к камере."
            )
        }
        if ("microphone" in grantedCategories) {
            recommendations.add(
                "Ограничь доступ к микрофону, если запись звука не является основной функцией приложения."
            )
        }
        if ("contacts" in grantedCategories) {
            recommendations.add(
                "Проверь необходимость доступа к контактам и отключи его, если он не нужен."
            )
        }
        if ("sms" in grantedCategories || "calls" in grantedCategories) {
            recommendations.add(
                "Обрати особое внимание на доступ к сообщениям и журналу вызовов."
            )
        }
        if ("media" in grantedCategories) {
            recommendations.add(
                "Проверь доступ к фотографиям, видео и другим файлам."
            )
        }
        if (recommendations.isEmpty()) {
            recommendations.add(
                "Среди проверенных опасных разрешений нет предоставленных доступов из основных чувствительных категорий."
            )
        }

        return PrivacyScoreResult(score, riskText, description, recommendations)
    }
}