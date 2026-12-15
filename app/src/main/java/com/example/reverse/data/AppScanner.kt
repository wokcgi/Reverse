package com.example.reverse.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

class AppScanner(private val context: Context) {

    // получает список установленных приложений и их разрешений
    fun scan(): List<InstalledApp> {

        val packageManager = context.packageManager

        val packages = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getInstalledApplications(
                PackageManager.ApplicationInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledApplications(0)
        }

        val result = mutableListOf<InstalledApp>()

        for (app in packages) {

            val isSystemApp = (app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (app.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            if (isSystemApp) continue

            try {

                val name = packageManager.getApplicationLabel(app).toString()
                val icon = packageManager.getApplicationIcon(app)

                val packageInfo = if (Build.VERSION.SDK_INT >= 33) {
                    packageManager.getPackageInfo(
                        app.packageName,
                        PackageManager.PackageInfoFlags.of(
                            PackageManager.GET_PERMISSIONS.toLong()
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(
                        app.packageName,
                        PackageManager.GET_PERMISSIONS
                    )
                }

                val version = packageInfo.versionName ?: "Неизвестна"
                val permissionCount = packageInfo.requestedPermissions?.size ?: 0

                result.add(
                    InstalledApp(
                        name = name,
                        packageName = app.packageName,
                        version = version,
                        icon = icon,
                        permissionCount = permissionCount
                    )
                )

            } catch (e: Exception) {
                // пропуск приложений, информацию о которых получить не удалось
            }
        }

        return result.sortedBy { it.name.lowercase() }
    }
}