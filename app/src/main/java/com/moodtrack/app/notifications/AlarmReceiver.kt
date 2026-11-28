package com.moodtrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.moodtrack.app.data.PreferencesManager

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PreferencesManager(context)
        if (!prefs.remindersEnabled) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MoodTrack:ReminderWakeLock"
        )
        wakeLock?.acquire(10_000L)
        try {
            val isStreakRisk = intent.action == NotificationScheduler.ACTION_STREAK_RISK_ALARM ||
                intent.getBooleanExtra(NotificationScheduler.EXTRA_IS_STREAK_RISK, false)
            val isWeeklyBackup = intent.action == NotificationScheduler.ACTION_WEEKLY_BACKUP_ALARM ||
                intent.getBooleanExtra(NotificationScheduler.EXTRA_IS_WEEKLY_BACKUP, false)

            when {
                isStreakRisk -> {
                    if (prefs.streakAlertsEnabled && prefs.lastEntryMillis > 0L) {
                        val elapsed = System.currentTimeMillis() - prefs.lastEntryMillis
                        if (elapsed >= NotificationScheduler.STREAK_RISK_DELAY_MS - 60_000L) {
                            MoodNotificationWorker.showStreakRiskNotification(context)
                        }
                    }
                }
                isWeeklyBackup -> {
                    if (prefs.weeklyBackupAlertsEnabled && !prefs.autoBackupEnabled) {
                        MoodNotificationWorker.showWeeklyBackupNotification(context)
                        NotificationScheduler.scheduleWeeklyBackupReminder(context, forceNextWeek = true)
                    }
                }
                else -> {
                    MoodNotificationWorker.showDailyMoodNotification(context)

                    val hour = intent.getIntExtra(NotificationScheduler.EXTRA_HOUR, -1)
                    val minute = intent.getIntExtra(NotificationScheduler.EXTRA_MINUTE, -1)
                    if (hour in 0..23 && minute in 0..59) {
                        NotificationScheduler.scheduleDailyReminder(
                            context = context,
                            hourOfDay = hour,
                            minute = minute,
                            forceNextDay = true
                        )
                    }
                }
            }
        } finally {
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
        }
    }
}
