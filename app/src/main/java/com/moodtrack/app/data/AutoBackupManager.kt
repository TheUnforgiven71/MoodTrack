package com.moodtrack.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.moodtrack.app.BuildConfig
import com.moodtrack.app.MoodTrackApp
import com.moodtrack.app.notifications.AutoBackupWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AutoBackupStatus {
    SUCCESS,
    SKIPPED_DISABLED,
    SKIPPED_NO_ENTRIES,
    SKIPPED_UNCHANGED,
    ERROR
}

object AutoBackupManager {

    const val AUTO_BACKUP_SUBFOLDER = "MoodTrack"
    const val AUTO_BACKUP_JSON_FILE = "moodtrack_auto_backup.json"
    const val AUTO_BACKUP_CSV_FILE = "moodtrack_auto_history.csv"

    private const val WORK_NAME_PERIODIC = "moodtrack_auto_backup_daily"
    private const val WORK_NAME_IMMEDIATE = "moodtrack_auto_backup_immediate"
    private const val OVERDUE_INTERVAL_MS = 24L * 60L * 60L * 1000L

    val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun destinationDisplayPath(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "Downloads/$AUTO_BACKUP_SUBFOLDER"
        } else {
            "App Documents/$AUTO_BACKUP_SUBFOLDER"
        }
    }

    fun buildBackupJson(
        versionName: String,
        entries: List<MoodEntry>,
        moods: List<CustomMoodItem>,
        places: List<CustomTagItem>,
        people: List<CustomTagItem>,
        activities: List<CustomTagItem>,
        reminderTimes: List<String>
    ): String {
        val payload = MoodBackupPayload(
            version = versionName,
            exportDate = Instant.now().toString(),
            entries = entries,
            moods = moods,
            places = places,
            people = people,
            activities = activities,
            reminderTimes = reminderTimes
        )
        return backupJson.encodeToString(payload)
    }

    fun buildHistoryCsv(entries: List<MoodEntry>): String {
        fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""
        val header = "id,date,score,place,people,activity,note\n"
        val rows = entries.joinToString("\n") { e ->
            listOf(
                e.id.toString(),
                csvEscape(e.date),
                e.score.toString(),
                csvEscape(e.place),
                csvEscape(e.people),
                csvEscape(e.activity),
                csvEscape(e.note)
            ).joinToString(",")
        }
        return header + rows
    }

    fun scheduleDailyCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelDailyCheck(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(WORK_NAME_PERIODIC)
        wm.cancelUniqueWork(WORK_NAME_IMMEDIATE)
    }

    fun triggerImmediateCheck(context: Context, force: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>()
            .setInputData(workDataOf(AutoBackupWorker.KEY_FORCE to force))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME_IMMEDIATE,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun syncSchedule(context: Context) {
        val prefs = PreferencesManager(context)
        if (prefs.autoBackupEnabled) {
            scheduleDailyCheck(context)
        } else {
            cancelDailyCheck(context)
        }
    }

    fun isBackupOverdue(prefs: PreferencesManager): Boolean {
        if (!prefs.autoBackupEnabled) return false
        if (prefs.lastAutoBackupMillis <= 0L) return true
        val elapsed = System.currentTimeMillis() - prefs.lastAutoBackupMillis
        return prefs.lastDataModifiedMillis > prefs.lastAutoBackupMillis && elapsed >= OVERDUE_INTERVAL_MS
    }

    suspend fun runBackup(context: Context, force: Boolean = false): AutoBackupStatus =
        withContext(Dispatchers.IO) {
            val prefs = PreferencesManager(context)
            if (!force && !prefs.autoBackupEnabled) {
                return@withContext AutoBackupStatus.SKIPPED_DISABLED
            }

            val app = context.applicationContext as? MoodTrackApp
            val dao = app?.database?.moodDao() ?: MoodDatabase.getDatabase(context).moodDao()
            val rawEntries = dao.getAllEntriesOnce()
            if (rawEntries.isEmpty()) {
                return@withContext AutoBackupStatus.SKIPPED_NO_ENTRIES
            }

            if (!force &&
                prefs.lastAutoBackupMillis > 0L &&
                prefs.lastDataModifiedMillis <= prefs.lastAutoBackupMillis
            ) {
                return@withContext AutoBackupStatus.SKIPPED_UNCHANGED
            }

            val isFrench = when (prefs.languageMode) {
                PreferencesManager.LANG_FR -> true
                PreferencesManager.LANG_EN -> false
                else -> Locale.getDefault().language.startsWith("fr")
            }

            val localizedEntries = rawEntries.map { MoodTrackDefaults.localizeEntry(it, isFrench) }
            val jsonContent = buildBackupJson(
                versionName = BuildConfig.VERSION_NAME,
                entries = localizedEntries,
                moods = prefs.getMoods(isFrench),
                places = prefs.getPlaces(isFrench),
                people = prefs.getPeople(isFrench),
                activities = prefs.getActivities(isFrench),
                reminderTimes = prefs.reminderTimes
            )
            val csvContent = buildHistoryCsv(localizedEntries)

            val ok = runCatching {
                writeBackupFile(
                    context = context,
                    fileName = AUTO_BACKUP_JSON_FILE,
                    mimeType = "application/json",
                    content = jsonContent
                )
                writeBackupFile(
                    context = context,
                    fileName = AUTO_BACKUP_CSV_FILE,
                    mimeType = "text/csv",
                    content = csvContent
                )
            }.isSuccess

            if (ok) {
                prefs.lastAutoBackupMillis = System.currentTimeMillis()
                AutoBackupStatus.SUCCESS
            } else {
                AutoBackupStatus.ERROR
            }
        }

    private fun writeBackupFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeViaMediaStoreDownloads(context, fileName, mimeType, content)
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
            val folder = File(baseDir, AUTO_BACKUP_SUBFOLDER)
            if (!folder.exists()) {
                folder.mkdirs()
            }
            File(folder, fileName).writeText(content, Charsets.UTF_8)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeViaMediaStoreDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val targetRelativePath = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER/"
        val bytes = content.toByteArray(Charsets.UTF_8)

        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection =
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND (${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?)"
        val selectionArgs = arrayOf(fileName, targetRelativePath, targetRelativePath.trimEnd('/'))

        val existingUri = resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                ContentUris.withAppendedId(collection, id)
            } else {
                null
            }
        }

        if (existingUri != null) {
            val updated = runCatching {
                resolver.openOutputStream(existingUri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Cannot open existing MediaStore stream")
            }.isSuccess
            if (updated) return
            runCatching { resolver.delete(existingUri, null, null) }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, targetRelativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: error("Unable to create MediaStore download entry for $fileName")

        try {
            resolver.openOutputStream(itemUri, "w")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Unable to open output stream for $itemUri")

            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(itemUri, null, null) }
            throw t
        }
    }
}
