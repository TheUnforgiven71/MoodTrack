package com.moodtrack.app.ui.components.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract
import com.moodtrack.app.data.AutoBackupManager
import com.moodtrack.app.data.MoodBackupPayload
import com.moodtrack.app.data.MoodEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BackupDocumentCreateRequest(
    val fileName: String,
    val mimeType: String,
    val initialUri: Uri?
)

internal data class BackupDocumentOpenRequest(
    val mimeTypes: List<String>,
    val initialUri: Uri?
)

internal class CreateBackupDocumentContract :
    ActivityResultContract<BackupDocumentCreateRequest, Uri?>() {
    override fun createIntent(context: Context, input: BackupDocumentCreateRequest): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.fileName)
            input.initialUri?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return intent.takeIf { resultCode == Activity.RESULT_OK }?.data
    }
}

internal class OpenBackupDocumentContract :
    ActivityResultContract<BackupDocumentOpenRequest, Uri?>() {
    override fun createIntent(context: Context, input: BackupDocumentOpenRequest): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, input.mimeTypes.toTypedArray())
            input.initialUri?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return intent.takeIf { resultCode == Activity.RESULT_OK }?.data
    }
}

internal suspend fun writeTextToUri(
    context: Context,
    uri: Uri,
    buildContent: () -> String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val text = buildContent()
        val stream = context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open output stream")
        stream.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        }
    }.isSuccess
}

internal suspend fun readBackupPayloadFromUri(
    context: Context,
    uri: Uri
): MoodBackupPayload? = withContext(Dispatchers.IO) {
    val content = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).use { r -> r.readText() }
        }
    }.getOrNull()

    val trimmedContent = content?.trimStart().orEmpty()
    if (trimmedContent.isEmpty()) return@withContext null

    runCatching {
        when {
            trimmedContent.startsWith("{") ->
                AutoBackupManager.backupJson.decodeFromString<MoodBackupPayload>(trimmedContent)
            trimmedContent.startsWith("[") ->
                MoodBackupPayload(entries = AutoBackupManager.backupJson.decodeFromString<List<MoodEntry>>(trimmedContent))
            else -> AutoBackupManager.parseCsvBackupPayload(trimmedContent)
        }
    }.getOrNull()
}

internal fun MoodBackupPayload.hasAnyData(): Boolean =
    entries.isNotEmpty() ||
        moods.isNotEmpty() ||
        places.isNotEmpty() ||
        people.isNotEmpty() ||
        activities.isNotEmpty() ||
        reminderTimes.isNotEmpty() ||
        themeMode != null ||
        languageMode != null ||
        accentPalette != null ||
        customAccentArgb != null ||
        hapticsEnabled != null ||
        remindersEnabled != null ||
        streakAlertsEnabled != null ||
        weeklyBackupAlertsEnabled != null ||
        autoBackupEnabled != null ||
        streakGoalDays != null
