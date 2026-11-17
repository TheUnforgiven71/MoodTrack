package com.moodtrack.app.notifications

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.work.WorkManager
import com.moodtrack.app.data.PreferencesManager
import java.util.Calendar

object NotificationScheduler {

    private const val REMINDER_TAG = "moodtrack_daily_reminder"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun buildReminderPendingIntent(
        context: Context,
        hourOfDay: Int,
        minute: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.moodtrack.app.REMINDER_ALARM"
            data = Uri.parse("moodtrack://reminder/$hourOfDay/$minute")
            putExtra(EXTRA_HOUR, hourOfDay)
            putExtra(EXTRA_MINUTE, minute)
        }
        val requestCode = hourOfDay * 60 + minute
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleDailyReminder(
        context: Context,
        hourOfDay: Int,
        minute: Int,
        forceNextDay: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || !after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val pendingIntent = buildReminderPendingIntent(
            context = context,
            hourOfDay = hourOfDay,
            minute = minute,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                target.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                target.timeInMillis,
                pendingIntent
            )
        }
    }

    fun rescheduleAll(context: Context, times: List<String>, enabled: Boolean) {
        cancelAll(context)
        if (!enabled) return

        val prefs = PreferencesManager(context)
        val validTimes = mutableListOf<String>()

        times.forEach { timeStr ->
            val parts = timeStr.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                scheduleDailyReminder(context, hour, minute, forceNextDay = false)
                validTimes.add(String.format(java.util.Locale.US, "%02d:%02d", hour, minute))
            }
        }
        prefs.scheduledAlarmTimes = validTimes
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = PreferencesManager(context)
        val toCancel = (prefs.scheduledAlarmTimes + prefs.reminderTimes).distinct()

        toCancel.forEach { timeStr ->
            val parts = timeStr.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                val existing = buildReminderPendingIntent(
                    context = context,
                    hourOfDay = hour,
                    minute = minute,
                    flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (existing != null) {
                    alarmManager.cancel(existing)
                    existing.cancel()
                }
            }
        }
        prefs.scheduledAlarmTimes = emptyList()

        // Clean up any legacy WorkManager tasks from v1.0.1
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_TAG)
    }
}
