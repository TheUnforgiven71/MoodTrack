package com.moodtrack.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.moodtrack.app.BuildConfig
import com.moodtrack.app.MoodTrackApp
import com.moodtrack.app.notifications.AutoBackupWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    const val AUTO_BACKUP_RETENTION_DAYS = 3L

    private const val AUTO_BACKUP_JSON_PREFIX = "moodtrack_auto_backup_"
    private const val AUTO_BACKUP_CSV_PREFIX = "moodtrack_auto_history_"

    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val WORK_NAME_PERIODIC = "moodtrack_auto_backup_daily"
    private const val OVERDUE_INTERVAL_MS = 24L * 60L * 60L * 1000L

    private val DATED_AUTO_BACKUP_REGEX = Regex(
        """^moodtrack_auto_(?:backup|history)_(\d{4}-\d{2}-\d{2})(?: \(\d+\))?\.(?:json|csv)$"""
    )
    private val LEGACY_AUTO_BACKUP_REGEX = Regex(
        """^moodtrack_auto_(?:backup\.json|history\.csv)(?: \(\d+\))?$"""
    )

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

    fun autoBackupJsonFileName(date: LocalDate = LocalDate.now()): String =
        "$AUTO_BACKUP_JSON_PREFIX${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.json"

    fun autoBackupCsvFileName(date: LocalDate = LocalDate.now()): String =
        "$AUTO_BACKUP_CSV_PREFIX${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.csv"

    internal fun parseAutoBackupDate(fileName: String): LocalDate? {
        val dateStr = DATED_AUTO_BACKUP_REGEX.matchEntire(fileName)?.groupValues?.getOrNull(1) ?: return null
        return runCatching { LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    }

    internal fun shouldDeleteAutoBackup(
        fileName: String,
        modifiedDate: LocalDate?,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        val cutoffDate = today.minusDays(AUTO_BACKUP_RETENTION_DAYS - 1L)
        val backupDate = parseAutoBackupDate(fileName)
        if (backupDate != null) {
            return backupDate.isBefore(cutoffDate)
        }
        if (LEGACY_AUTO_BACKUP_REGEX.matches(fileName)) {
            return modifiedDate == null || modifiedDate.isBefore(cutoffDate)
        }
        return false
    }

    fun buildBackupJson(
        versionName: String,
        entries: List<MoodEntry>,
        moods: List<CustomMoodItem>,
        places: List<CustomTagItem>,
        people: List<CustomTagItem>,
        activities: List<CustomTagItem>,
        reminderTimes: List<String>,
        themeMode: String? = null,
        languageMode: String? = null,
        accentPalette: String? = null,
        customAccentArgb: Int? = null,
        hapticsEnabled: Boolean? = null,
        remindersEnabled: Boolean? = null,
        streakAlertsEnabled: Boolean? = null,
        weeklyBackupAlertsEnabled: Boolean? = null,
        autoBackupEnabled: Boolean? = null,
        streakGoalDays: Int? = null
    ): String {
        val payload = MoodBackupPayload(
            version = versionName,
            exportDate = Instant.now().toString(),
            entries = entries,
            moods = moods,
            places = places,
            people = people,
            activities = activities,
            reminderTimes = reminderTimes,
            themeMode = themeMode,
            languageMode = languageMode,
            accentPalette = accentPalette,
            customAccentArgb = customAccentArgb,
            hapticsEnabled = hapticsEnabled,
            remindersEnabled = remindersEnabled,
            streakAlertsEnabled = streakAlertsEnabled,
            weeklyBackupAlertsEnabled = weeklyBackupAlertsEnabled,
            autoBackupEnabled = autoBackupEnabled,
            streakGoalDays = streakGoalDays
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

    internal fun parseCsvRecords(content: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < content.length && content[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < content.length && content[i + 1] == '\n') {
                        i++
                    }
                    if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
                        currentRow.add(currentField.toString().trim())
                        records.add(currentRow.toList())
                        currentRow.clear()
                        currentField.setLength(0)
                    }
                }
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            records.add(currentRow.toList())
        }
        return records
    }

    fun parseCsvBackupPayload(content: String): MoodBackupPayload? {
        val records = parseCsvRecords(content)
        if (records.size <= 1) return null
        val dataRows = records.drop(1)
        val csvEntries = dataRows.mapIndexedNotNull { idx, parts ->
            if (parts.size < 3) return@mapIndexedNotNull null
            MoodEntry(
                id = parts.getOrNull(0)?.toLongOrNull() ?: (System.currentTimeMillis() + idx),
                date = parts.getOrNull(1)?.takeIf { d -> d.isNotBlank() } ?: Instant.now().toString(),
                score = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 10) ?: 7,
                place = parts.getOrNull(3) ?: "",
                people = parts.getOrNull(4) ?: "",
                activity = parts.getOrNull(5) ?: "",
                note = parts.getOrNull(6) ?: ""
            )
        }
        return if (csvEntries.isEmpty() && dataRows.isNotEmpty()) {
            null
        } else {
            MoodBackupPayload(entries = csvEntries)
        }
    }

    @Suppress("DEPRECATION")
    private fun publicDownloadsSubfolder(): File = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        AUTO_BACKUP_SUBFOLDER
    )

    suspend fun prepareManualBackupInitialUri(context: Context): Uri? = withContext(Dispatchers.IO) {
        val downloadsRelative = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val folderReady = ensureDownloadsSubfolderExists(context)
            val docId = if (folderReady) {
                "primary:$downloadsRelative"
            } else {
                "primary:${Environment.DIRECTORY_DOWNLOADS}"
            }
            DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId)
        } else {
            val publicSubfolder = publicDownloadsSubfolder()
            if (!publicSubfolder.exists()) {
                runCatching { publicSubfolder.mkdirs() }
            }
            val docId = if (publicSubfolder.isDirectory) {
                "primary:$downloadsRelative"
            } else {
                "primary:${Environment.DIRECTORY_DOWNLOADS}"
            }
            DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId)
        }
    }

    suspend fun existingManualBackupInitialUri(context: Context): Uri? = withContext(Dispatchers.IO) {
        val downloadsRelative = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER"
        val publicSubfolder = publicDownloadsSubfolder()
        val hasSubfolder = publicSubfolder.isDirectory ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasMediaStoreSubfolderEntries(context))
        val docId = if (hasSubfolder) {
            "primary:$downloadsRelative"
        } else {
            "primary:${Environment.DIRECTORY_DOWNLOADS}"
        }
        DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId)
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
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_PERIODIC)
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
                reminderTimes = prefs.reminderTimes,
                themeMode = prefs.themeMode,
                languageMode = prefs.languageMode,
                accentPalette = prefs.accentPalette,
                customAccentArgb = prefs.customAccentArgb,
                hapticsEnabled = prefs.hapticsEnabled,
                remindersEnabled = prefs.remindersEnabled,
                streakAlertsEnabled = prefs.streakAlertsEnabled,
                weeklyBackupAlertsEnabled = prefs.weeklyBackupAlertsEnabled,
                autoBackupEnabled = prefs.autoBackupEnabled,
                streakGoalDays = prefs.streakGoalDays
            )
            val csvContent = buildHistoryCsv(localizedEntries)
            val today = LocalDate.now()

            val ok = runCatching {
                writeBackupFile(
                    context = context,
                    fileName = autoBackupJsonFileName(today),
                    mimeType = "application/json",
                    content = jsonContent
                )
                writeBackupFile(
                    context = context,
                    fileName = autoBackupCsvFileName(today),
                    mimeType = "text/csv",
                    content = csvContent
                )
            }.isSuccess

            if (ok) {
                runCatching { pruneOldAutoBackups(context, today) }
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
            val folder = legacyAutoBackupDir(context)
            if (!folder.exists()) {
                folder.mkdirs()
            }
            File(folder, fileName).writeText(content, Charsets.UTF_8)
        }
    }

    private fun pruneOldAutoBackups(context: Context, today: LocalDate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pruneMediaStoreAutoBackups(context, today)
        } else {
            val folder = legacyAutoBackupDir(context)
            if (!folder.exists()) return
            val zone = ZoneId.systemDefault()
            folder.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                val modDate = if (file.lastModified() > 0L) {
                    Instant.ofEpochMilli(file.lastModified()).atZone(zone).toLocalDate()
                } else {
                    null
                }
                if (shouldDeleteAutoBackup(file.name, modDate, today)) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    private fun legacyAutoBackupDir(context: Context): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        return File(baseDir, AUTO_BACKUP_SUBFOLDER)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun pruneMediaStoreAutoBackups(context: Context, today: LocalDate) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val targetRelativePath = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER/"
        val zone = ZoneId.systemDefault()

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val selection =
            "(${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?) AND " +
                "(${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)"
        val selectionArgs = arrayOf(
            targetRelativePath,
            targetRelativePath.trimEnd('/'),
            "${AUTO_BACKUP_JSON_PREFIX.trimEnd('_')}%",
            "${AUTO_BACKUP_CSV_PREFIX.trimEnd('_')}%"
        )

        val urisToDelete = mutableListOf<Uri>()
        resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val name = cursor.getString(nameIdx) ?: continue
                val modSeconds = cursor.getLong(modIdx)
                val modDate = if (modSeconds > 0L) {
                    Instant.ofEpochSecond(modSeconds).atZone(zone).toLocalDate()
                } else {
                    null
                }
                if (shouldDeleteAutoBackup(name, modDate, today)) {
                    urisToDelete.add(ContentUris.withAppendedId(collection, id))
                }
            }
        }

        urisToDelete.forEach { uri ->
            runCatching { resolver.delete(uri, null, null) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun hasMediaStoreSubfolderEntries(context: Context): Boolean {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val targetRelativePath = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER/"
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection =
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
        val selectionArgs = arrayOf(targetRelativePath, targetRelativePath.trimEnd('/'))

        return resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            cursor.moveToFirst()
        } == true
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun ensureDownloadsSubfolderExists(context: Context): Boolean {
        val publicSubfolder = publicDownloadsSubfolder()
        if (publicSubfolder.isDirectory || hasMediaStoreSubfolderEntries(context)) {
            return true
        }
        if (runCatching { publicSubfolder.mkdirs() }.getOrDefault(false) && publicSubfolder.isDirectory) {
            return true
        }

        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val targetRelativePath = "${Environment.DIRECTORY_DOWNLOADS}/$AUTO_BACKUP_SUBFOLDER/"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, ".moodtrack_dir_init")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, targetRelativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val probeUri = runCatching { resolver.insert(collection, values) }.getOrNull() ?: return false
        runCatching { resolver.delete(probeUri, null, null) }
        return publicSubfolder.isDirectory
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
