package com.example.reverse

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    private const val PREFERENCES_NAME = "reverse_theme"
    private const val THEME_KEY = "selected_theme"

    const val DARK = "dark"
    const val LIGHT = "light"

    // применяет сохранённую тему оформления
    fun applySavedTheme(context: Context) {

        val preferences = context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        )

        val theme = preferences.getString(THEME_KEY, DARK)

        AppCompatDelegate.setDefaultNightMode(
            if (theme == LIGHT) {
                AppCompatDelegate.MODE_NIGHT_NO
            } else {
                AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    // сохраняет выбранную тему оформления
    fun saveTheme(context: Context, theme: String) {

        context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(THEME_KEY, theme)
            .apply()

        AppCompatDelegate.setDefaultNightMode(
            if (theme == LIGHT) {
                AppCompatDelegate.MODE_NIGHT_NO
            } else {
                AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    // возвращает текущую тему оформления
    fun getCurrentTheme(context: Context): String {

        return context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        ).getString(THEME_KEY, DARK) ?: DARK
    }
}