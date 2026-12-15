package com.example.reverse

import android.app.Application

class ReverseApplication : Application() {

    // инициализирует экран и его компоненты
    override fun onCreate() {
        super.onCreate()
        ThemeManager.applySavedTheme(this)
    }
}