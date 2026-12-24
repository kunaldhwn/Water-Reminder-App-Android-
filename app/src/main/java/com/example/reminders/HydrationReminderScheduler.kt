package com.example.reminders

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val PREFS_NAME = "hydrotap_reminder_cache"
private const val KEY_WAKE_HOUR = "wake_hour"
private const val KEY_SLEEP_HOUR = "sleep_hour"
private const val KEY_BOTTLE_SIZE = "bottle_size_ml"
private const val KEY_COMPANION_NAME = "companion_name"

private const val CHANNEL_ID = "hydrotap_hydration_reminders"
private const val UNIQUE_WORK_NAME = "hydrotap_periodic_hydration_reminder"
private const val NOTIFICATION_ID = 4108

class HydrationReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val wakeHour = prefs.getInt(KEY_WAKE_HOUR, 8)
        val sleepHour = prefs.getInt(KEY_SLEEP_HOUR, 22)
        val bottleSize = prefs.getInt(KEY_BOTTLE_SIZE, 800)
        val companionName = prefs.getString(KEY_COMPANION_NAME, "Pip") ?: "Pip"

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val withinActiveHours = if (wakeHour <= sleepHour) {
            currentHour in wakeHour until sleepHour
        } else {
            currentHour >= wakeHour || currentHour < sleepHour
        }

        if (withinActiveHours) {
            HydrationReminderScheduler.showReminderNotification(
                context = applicationContext,
                companionName = companionName,
                bottleSizeMl = bottleSize
            )
        }
        return Result.success()
    }
}

class HydrationReminderScheduler(private val context: Context) {

    fun syncSchedule(
        enabled: Boolean,
        intervalMinutes: Long,
        wakeHour: Int,
        sleepHour: Int,
        bottleSizeMl: Int,
        companionName: String
    ) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WAKE_HOUR, wakeHour.coerceIn(0, 23))
            .putInt(KEY_SLEEP_HOUR, sleepHour.coerceIn(0, 23))
            .putInt(KEY_BOTTLE_SIZE, bottleSizeMl.coerceIn(100, 3000))
            .putString(KEY_COMPANION_NAME, companionName.ifBlank { "Pip" })
            .apply()

        val workManager = WorkManager.getInstance(appContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val safeIntervalMinutes = intervalMinutes.coerceAtLeast(15L)
        val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            safeIntervalMinutes,
            TimeUnit.MINUTES
        ).build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    fun sendTestNotification(companionName: String, bottleSizeMl: Int): Boolean {
        return showReminderNotification(
            context = context.applicationContext,
            companionName = companionName,
            bottleSizeMl = bottleSizeMl
        )
    }

    companion object {
        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun showReminderNotification(
            context: Context,
            companionName: String,
            bottleSizeMl: Int
        ): Boolean {
            if (!hasNotificationPermission(context)) return false
            ensureNotificationChannel(context)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.notif_title))
                .setContentText(context.getString(R.string.notif_body, companionName, bottleSizeMl))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            return try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
