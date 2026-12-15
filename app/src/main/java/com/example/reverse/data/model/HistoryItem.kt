package com.example.reverse.data.model

data class HistoryItem(
    val appName: String,
    val packageName: String,
    val date: String,
    val checkType: String,
    val score: Int?
)
