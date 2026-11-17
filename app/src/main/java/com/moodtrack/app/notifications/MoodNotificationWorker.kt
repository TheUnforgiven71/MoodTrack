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

        fun showDailyMoodNotification(context: Context) {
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
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                action = "com.moodtrack.app.ACTION_LOG_MOOD"
            }
            val tapPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = localizedCtx.getString(R.string.notification_title)
            val body = localizedCtx.getString(R.string.notification_body)

            val notification = NotificationCompat.Builder(localizedCtx, MoodTrackApp.REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_mood)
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

            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }
}
