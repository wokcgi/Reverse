package com.example.reverse.logic

/**
 * Классификация риска по уже рассчитанному Privacy Score.
 * Границы соответствуют логике REVERSE: >= 80, >= 60, иначе.
 */
object PrivacyRiskLevel {
    // определяет уровень риска по оценке приватности
    fun fromScore(score: Int): String = when {
        score >= 80 -> "Низкий риск"
        score >= 60 -> "Средний риск"
        else -> "Высокий риск"
    }
}
