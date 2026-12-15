package com.example.reverse.data

import android.content.pm.PackageManager
import android.content.pm.PermissionInfo

object PermissionChecker {

    // проверяет, относится ли разрешение к опасным
    fun isDangerousPermission(
        packageManager: PackageManager,
        permission: String
    ): Boolean {
        return try {
            val info = packageManager.getPermissionInfo(permission, 0)

            (info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE) ==
                    PermissionInfo.PROTECTION_DANGEROUS

        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}