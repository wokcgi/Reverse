package com.example.reverse

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val WORK_NAME = "reverse_weekly_reminder"

    // планирует периодическое напоминание
    fun schedule(context: Context) {

        val workRequest =
            PeriodicWorkRequestBuilder<ReminderWorker>(
                7,
                TimeUnit.DAYS
            ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    // отменяет запланированное напоминание
    fun cancel(context: Context) {

        WorkManager.getInstance(context)
            .cancelUniqueWork(WORK_NAME)
    }

    // проверяет, включено ли напоминание
    fun isEnabled(context: Context, callback: (Boolean) -> Unit) {

        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkLiveData(WORK_NAME)
            .observeForever { workInfos ->

                val enabled = workInfos.any { workInfo ->
                    !workInfo.state.isFinished
                }

                callback(enabled)
            }
    }
}