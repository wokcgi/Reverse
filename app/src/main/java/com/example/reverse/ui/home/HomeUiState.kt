package com.example.reverse.ui.home

data class HomeUiState(
    val privacyScore: Int = 100,
    val installedApps: Int = 0,
    val grantedPermissions: Int = 0,
    val riskLevel: String = "Низкий риск",
    val riskDescription: String = "Хороший результат. Большинство приложений не имеют избыточных опасных разрешений.",
    val latestActivity: String = "Пока нет сохранённых проверок",
    val favoriteApps: Set<String> = emptySet()
)