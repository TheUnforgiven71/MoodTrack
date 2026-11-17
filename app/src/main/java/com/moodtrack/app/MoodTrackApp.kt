package com.moodtrack.app

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.moodtrack.app.data.MoodDatabase
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.NotificationScheduler
import java.util.Locale

class MoodTrackApp : Application() {

    val database: MoodDatabase by lazy { MoodDatabase.getDatabase(this) }

    companion object {
        const val REMINDER_CHANNEL_ID = "daily_mood_reminders"

        fun applyLocalePreference(languageMode: String) {
            val locales = when (languageMode) {
                PreferencesManager.LANG_FR -> LocaleListCompat.forLanguageTags("fr")
                PreferencesManager.LANG_EN -> LocaleListCompat.forLanguageTags("en")
                else -> LocaleListCompat.getEmptyLocaleList()
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }

        fun localizedContext(context: Context): Context {
            val languageMode = PreferencesManager(context).languageMode
            val targetLocale = when (languageMode) {
                PreferencesManager.LANG_FR -> Locale.FRENCH
                PreferencesManager.LANG_EN -> Locale.ENGLISH
                else -> return context
            }
            val config = Configuration(context.resources.configuration)
            config.setLocale(targetLocale)
            config.setLayoutDirection(targetLocale)
            return context.createConfigurationContext(config)
        }

        fun createNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val localizedCtx = localizedContext(context)
                val reminderChannel = NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    localizedCtx.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = localizedCtx.getString(R.string.reminders_subtitle)
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    enableVibration(true)
                    enableLights(true)
                }

                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(reminderChannel)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val prefs = PreferencesManager(this)
        applyLocalePreference(prefs.languageMode)
        createNotificationChannels(this)

        NotificationScheduler.rescheduleAll(
            context = this,
            times = prefs.reminderTimes,
            enabled = prefs.remindersEnabled
        )
    }
}
