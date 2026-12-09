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
import java.util.Locale

object NotificationScheduler {

    private const val REMINDER_TAG = "moodtrack_daily_reminder"
    private const val STREAK_ALARM_REQUEST_CODE = 9001
    private const val WEEKLY_BACKUP_ALARM_REQUEST_CODE = 9002
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_IS_STREAK_RISK = "extra_is_streak_risk"
    const val EXTRA_IS_WEEKLY_BACKUP = "extra_is_weekly_backup"
    const val ACTION_REMINDER_ALARM = "com.moodtrack.app.REMINDER_ALARM"
    const val ACTION_STREAK_RISK_ALARM = "com.moodtrack.app.STREAK_RISK_ALARM"
    const val ACTION_WEEKLY_BACKUP_ALARM = "com.moodtrack.app.WEEKLY_BACKUP_ALARM"
    const val STREAK_RISK_DELAY_MS = 18L * 60L * 60L * 1000L

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleAlarmExactOrInexact(
        context: Context,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelPendingAlarm(context: Context, pendingIntent: PendingIntent?) {
        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildReminderPendingIntent(
        context: Context,
        hourOfDay: Int,
        minute: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_REMINDER_ALARM
            data = Uri.parse("moodtrack://reminder/$hourOfDay/$minute")
            putExtra(EXTRA_HOUR, hourOfDay)
            putExtra(EXTRA_MINUTE, minute)
        }
        val requestCode = hourOfDay * 60 + minute
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun buildStreakPendingIntent(
        context: Context,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_STREAK_RISK_ALARM
            data = Uri.parse("moodtrack://streak-risk")
            putExtra(EXTRA_IS_STREAK_RISK, true)
        }
        return PendingIntent.getBroadcast(context, STREAK_ALARM_REQUEST_CODE, intent, flags)
    }

    private fun buildWeeklyBackupPendingIntent(
        context: Context,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_WEEKLY_BACKUP_ALARM
            data = Uri.parse("moodtrack://weekly-backup")
            putExtra(EXTRA_IS_WEEKLY_BACKUP, true)
        }
        return PendingIntent.getBroadcast(context, WEEKLY_BACKUP_ALARM_REQUEST_CODE, intent, flags)
    }

    fun scheduleDailyReminder(
        context: Context,
        hourOfDay: Int,
        minute: Int,
        forceNextDay: Boolean = false
    ) {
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

        scheduleAlarmExactOrInexact(context, target.timeInMillis, pendingIntent)
    }

    fun scheduleStreakRiskReminder(context: Context, lastEntryMillis: Long) {
        cancelStreakRiskReminder(context)

        val prefs = PreferencesManager(context)
        if (!prefs.remindersEnabled || !prefs.streakAlertsEnabled || lastEntryMillis <= 0L) {
            return
        }

        val triggerAtMillis = lastEntryMillis + STREAK_RISK_DELAY_MS
        if (triggerAtMillis <= System.currentTimeMillis()) {
            return
        }

        val pendingIntent = buildStreakPendingIntent(
            context = context,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        scheduleAlarmExactOrInexact(context, triggerAtMillis, pendingIntent)
    }

    fun cancelStreakRiskReminder(context: Context) {
        cancelPendingAlarm(
            context = context,
            pendingIntent = buildStreakPendingIntent(
                context = context,
                flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }

    fun scheduleWeeklyBackupReminder(context: Context, forceNextWeek: Boolean = false) {
        cancelWeeklyBackupReminder(context)

        val prefs = PreferencesManager(context)
        if (!prefs.remindersEnabled || !prefs.weeklyBackupAlertsEnabled || prefs.autoBackupEnabled) {
            return
        }

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextWeek || !after(now)) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        val pendingIntent = buildWeeklyBackupPendingIntent(
            context = context,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        scheduleAlarmExactOrInexact(context, target.timeInMillis, pendingIntent)
    }

    fun cancelWeeklyBackupReminder(context: Context) {
        cancelPendingAlarm(
            context = context,
            pendingIntent = buildWeeklyBackupPendingIntent(
                context = context,
                flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        )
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
                validTimes.add(String.format(Locale.US, "%02d:%02d", hour, minute))
            }
        }
        prefs.scheduledAlarmTimes = validTimes

        scheduleStreakRiskReminder(context, prefs.lastEntryMillis)
        scheduleWeeklyBackupReminder(context)
    }

    fun cancelAll(context: Context) {
        val prefs = PreferencesManager(context)
        val toCancel = (prefs.scheduledAlarmTimes + prefs.reminderTimes).distinct()

        toCancel.forEach { timeStr ->
            val parts = timeStr.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                cancelPendingAlarm(
                    context = context,
                    pendingIntent = buildReminderPendingIntent(
                        context = context,
                        hourOfDay = hour,
                        minute = minute,
                        flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
        }
        prefs.scheduledAlarmTimes = emptyList()
        cancelStreakRiskReminder(context)
        cancelWeeklyBackupReminder(context)

        // Clean up any legacy WorkManager tasks from v1.0.1
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_TAG)
    }
}
