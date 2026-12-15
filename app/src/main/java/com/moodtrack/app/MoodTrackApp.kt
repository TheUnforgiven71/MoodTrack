package com.moodtrack.app

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.moodtrack.app.data.AutoBackupManager
import com.moodtrack.app.data.MoodBackupPayload
import com.moodtrack.app.data.MoodDatabase
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale

class MoodTrackApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: MoodDatabase by lazy { MoodDatabase.getDatabase(this) }

    private val _isDatabaseReady = MutableStateFlow(false)
    val isDatabaseReady: StateFlow<Boolean> = _isDatabaseReady.asStateFlow()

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
        AutoBackupManager.syncSchedule(this)

        // Pre-warm Room SQLite database & DAO statements off the main thread
        // to eliminate cold-query stall on first interaction.
        applicationScope.launch {
            try {
                database.openHelper.writableDatabase
                var count = database.moodDao().getTotalEntriesCount()
                if (BuildConfig.DEBUG && (!prefs.hasSeededPreviewSampleV2 || count == 0)) {
                    val sampleJson = runCatching {
                        assets.open("preview_sample_50.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }.getOrNull()
                    if (!sampleJson.isNullOrBlank()) {
                        val payload = runCatching {
                            AutoBackupManager.backupJson.decodeFromString<MoodBackupPayload>(sampleJson)
                        }.getOrNull()
                        if (payload != null && payload.entries.isNotEmpty()) {
                            database.moodDao().insertAll(payload.entries)
                            prefs.markDataModified()
                            count = database.moodDao().getTotalEntriesCount()
                            prefs.hasSeededPreviewSampleV2 = true
                        }
                    }
                }
                if (count > 0 && prefs.lastEntryMillis == 0L) {
                    val latest = database.moodDao().getAllEntryDatesDesc()
                        .mapNotNull { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
                        .maxOrNull() ?: 0L
                    if (latest > 0L) {
                        prefs.lastEntryMillis = latest
                    }
                }
                if (count > 0 && AutoBackupManager.isBackupOverdue(prefs)) {
                    AutoBackupManager.runBackup(this@MoodTrackApp, force = false)
                }
            } catch (_: Exception) {
                // Keep startup resilient even if pre-warm query fails
            } finally {
                _isDatabaseReady.value = true
            }
        }
    }
}
