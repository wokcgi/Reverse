package com.example.reverse

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object HistoryStorage {

    private const val PREFS = "reverse_history"
    private const val KEY_HISTORY = "checks"

    // сохраняет результат проверки в локальной истории
    fun save(
        context: Context,
        packageName: String,
        appName: String,
        score: Int
    ) {

        val preferences = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val history = getHistory(context)

        val record = JSONObject().apply {
            put("packageName", packageName)
            put("appName", appName)
            put("score", score)
            put("date", System.currentTimeMillis())
        }

        val updatedHistory = JSONArray()

        // добавляем новую проверку первой
        updatedHistory.put(record)

        // сохраняем все предыдущие проверки
        for (i in 0 until history.length()) {
            updatedHistory.put(history.getJSONObject(i))
        }

        preferences.edit()
            .putString(KEY_HISTORY, updatedHistory.toString())
            .apply()
    }

    // возвращает локальную историю проверок
    fun getHistory(context: Context): JSONArray {

        val preferences = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val json = preferences.getString(KEY_HISTORY, "[]")

        return try {
            JSONArray(json)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    // возвращает общее количество проверок
    fun getChecksCount(context: Context): Int {
        return getHistory(context).length()
    }

    // возвращает количество уникальных приложений
    fun getUniqueAppsCount(context: Context): Int {

        val history = getHistory(context)
        val packageNames = ArrayList<String>()

        for (i in 0 until history.length()) {

            val record = history.getJSONObject(i)
            val packageName = record.getString("packageName")

            if (!packageNames.contains(packageName)) {
                packageNames.add(packageName)
            }
        }

        return packageNames.size
    }

    // очищает локальную историю проверок
    fun clear(context: Context) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .remove(KEY_HISTORY)
            .apply()
    }
}