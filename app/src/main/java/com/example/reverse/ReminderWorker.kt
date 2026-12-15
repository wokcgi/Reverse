package com.example.reverse

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class ReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    // выполняет фоновое напоминание
    override fun doWork(): Result {

        return try {

            NotificationHelper.showReminder(applicationContext)

            Result.success()

        } catch (e: Exception) {

            Result.retry()
        }
    }
}