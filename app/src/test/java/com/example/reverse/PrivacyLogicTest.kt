package com.example.reverse

import com.example.reverse.logic.PermissionInput
import com.example.reverse.logic.PrivacyRiskLevel
import com.example.reverse.logic.PrivacyScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyLogicTest {

    @Test
    // проверяет максимальную оценку при отсутствии разрешений
    fun emptyPermissions_returnMaximumScore() {
        assertEquals(100, PrivacyScoreCalculator.calculate(emptyList()).score)
    }

    @Test
    // проверяет снижение оценки за опасное разрешение геолокации
    fun grantedDangerousLocation_permissionReducesScoreByCategoryWeight() {
        val permissions = listOf(
            PermissionInput("ACCESS_FINE_LOCATION", isGranted = true, isDangerous = true)
        )
        assertEquals(80, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет, что невыданное разрешение не снижает оценку
    fun notGrantedPermission_doesNotReduceScore() {
        val permissions = listOf(
            PermissionInput("CAMERA", isGranted = false, isDangerous = true)
        )
        assertEquals(100, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет, что обычное разрешение не снижает оценку
    fun nonDangerousPermission_doesNotReduceScore() {
        val permissions = listOf(
            PermissionInput("CAMERA", isGranted = true, isDangerous = false)
        )
        assertEquals(100, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет однократный учёт разрешений одной категории
    fun multiplePermissionsFromSameCategory_areCountedOnce() {
        val permissions = listOf(
            PermissionInput("ACCESS_FINE_LOCATION", true, true),
            PermissionInput("ACCESS_COARSE_LOCATION", true, true),
            PermissionInput("ACCESS_BACKGROUND_LOCATION", true, true)
        )
        assertEquals(80, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет суммирование рисков разных категорий
    fun differentGrantedCategories_addTheirWeights() {
        val permissions = listOf(
            PermissionInput("CAMERA", true, true),       // 15
            PermissionInput("RECORD_AUDIO", true, true)  // 15
        )
        assertEquals(70, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет ограничение минимальной оценки нулём
    fun totalRisk_cannotProduceNegativeScore() {
        val permissions = listOf(
            "ACCESS_FINE_LOCATION", "CAMERA", "RECORD_AUDIO",
            "READ_CONTACTS", "READ_SMS", "READ_CALL_LOG",
            "READ_CALENDAR", "READ_MEDIA_IMAGES", "READ_PHONE_STATE",
            "BLUETOOTH_CONNECT", "BODY_SENSORS"
        ).map { PermissionInput(it, true, true) }

        assertEquals(0, PrivacyScoreCalculator.calculate(permissions).score)
    }

    @Test
    // проверяет граничные значения уровней риска
    fun riskLevel_usesExactBoundaryValues() {
        assertEquals("Низкий риск", PrivacyRiskLevel.fromScore(80))
        assertEquals("Средний риск", PrivacyRiskLevel.fromScore(79))
        assertEquals("Средний риск", PrivacyRiskLevel.fromScore(60))
        assertEquals("Высокий риск", PrivacyRiskLevel.fromScore(59))
    }

    @Test
    // проверяет рекомендацию при отсутствии чувствительных разрешений
    fun noSensitiveGrantedPermissions_returnsDefaultRecommendation() {
        val result = PrivacyScoreCalculator.calculate(
            listOf(PermissionInput("INTERNET", true, false))
        )

        assertEquals(100, result.score)
        assertTrue(result.recommendations.single().contains("нет предоставленных доступов"))
    }
}