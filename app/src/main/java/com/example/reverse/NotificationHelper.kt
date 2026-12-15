package com.example.reverse

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    private const val CHANNEL_ID = "reverse_reminders"
    private const val NOTIFICATION_ID = 1001

    // создаёт канал локальных уведомлений
    fun createChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Напоминания REVERSE",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Еженедельные напоминания о проверке приватности"
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    // проверяет разрешение на отправку уведомлений
    fun hasNotificationPermission(context: Context): Boolean {

        return Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
    }

    // показывает локальное напоминание
    fun showReminder(context: Context) {

        if (!hasNotificationPermission(context)) {
            return
        }

        createChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("REVERSE")
            .setContentText(
                "Пора проверить приватность! Проверь разрешения своих приложений."
            )
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Прошла неделя с последней проверки. " +
                                "Открой REVERSE и проверь разрешения приложений, " +
                                "чтобы убедиться, что твои данные под защитой."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_ID,
            notification
        )
    }
}