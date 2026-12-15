package com.example.reverse.data.model

import android.graphics.drawable.Drawable

data class AppPermissionInfo(
    val permission: String,
    val name: String,
    val shortName: String,
    val isGranted: Boolean,
    val isDangerous: Boolean
)

data class AppDetailsData(
    val appName: String,
    val version: String,
    val icon: Drawable,
    val permissions: List<AppPermissionInfo>,
    val grantedCount: Int,
    val score: Int?,
    val riskText: String,
    val description: String,
    val recommendations: List<String>
)
