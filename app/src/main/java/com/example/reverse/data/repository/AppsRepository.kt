package com.example.reverse.data.repository

import android.content.Context
import com.example.reverse.data.AppScanner
import com.example.reverse.data.InstalledApp

class AppsRepository(context: Context) {

    private val scanner = AppScanner(context.applicationContext)

    // возвращает список установленных приложений
    fun getInstalledApps(): List<InstalledApp> {
        return scanner.scan()
    }
}