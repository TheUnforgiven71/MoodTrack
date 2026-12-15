package com.moodtrack.app.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moodtrack.app.MainActivity
import com.moodtrack.app.MoodTrackApp
import com.moodtrack.app.R

class MoodNotificationWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        showDailyMoodNotification(context)
        return Result.success()
    }

    companion object {
        const val NOTIFICATION_ID = 2001
        const val STREAK_NOTIFICATION_ID = 2002
        const val WEEKLY_BACKUP_NOTIFICATION_ID = 2003

        fun showDailyMoodNotification(context: Context) {
            showReminderNotification(
                context = context,
                notificationId = NOTIFICATION_ID,
                tapRequestCode = 1001,
                titleResId = R.string.notification_title,
                bodyResId = R.string.notification_body,
                tapAction = "com.moodtrack.app.ACTION_LOG_MOOD"
            )
        }

        fun showStreakRiskNotification(context: Context) {
            showReminderNotification(
                context = context,
                notificationId = STREAK_NOTIFICATION_ID,
                tapRequestCode = 1002,
                titleResId = R.string.streak_reminder_title,
                bodyResId = R.string.streak_reminder_body,
                tapAction = "com.moodtrack.app.ACTION_LOG_MOOD"
            )
        }

        fun showWeeklyBackupNotification(context: Context) {
            showReminderNotification(
                context = context,
                notificationId = WEEKLY_BACKUP_NOTIFICATION_ID,
                tapRequestCode = 1003,
                titleResId = R.string.weekly_backup_reminder_title,
                bodyResId = R.string.weekly_backup_reminder_body,
                tapAction = "com.moodtrack.app.ACTION_OPEN_BACKUP_SETTINGS"
            )
        }

        private fun showReminderNotification(
            context: Context,
            notificationId: Int,
            tapRequestCode: Int,
            titleResId: Int,
            bodyResId: Int,
            tapAction: String
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            MoodTrackApp.createNotificationChannels(context)
            val localizedCtx = MoodTrackApp.localizedContext(context)

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                action = tapAction
            }
            val tapPendingIntent = PendingIntent.getActivity(
                context,
                tapRequestCode,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = localizedCtx.getString(titleResId)
            val body = localizedCtx.getString(bodyResId)

            val notification = NotificationCompat.Builder(localizedCtx, MoodTrackApp.REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_mood)
                .setColor(ContextCompat.getColor(context, R.color.notification_accent))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(tapPendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(notificationId, notification)
        }
    }
}
