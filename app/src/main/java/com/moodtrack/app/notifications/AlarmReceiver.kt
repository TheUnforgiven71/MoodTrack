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
        } finally {
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
        }
    }
}
