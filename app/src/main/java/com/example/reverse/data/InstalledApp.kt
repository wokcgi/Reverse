package com.example.reverse.data

import android.graphics.drawable.Drawable

data class InstalledApp(
    val name: String,
    val packageName: String,
    val version: String,
    val icon: Drawable,
    val permissionCount: Int = 0
)
