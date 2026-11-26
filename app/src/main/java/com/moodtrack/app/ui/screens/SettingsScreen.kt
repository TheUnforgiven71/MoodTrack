package com.moodtrack.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.moodtrack.app.BuildConfig
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.data.MoodBackupPayload
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.MoodNotificationWorker
import com.moodtrack.app.notifications.NotificationScheduler
import com.moodtrack.app.ui.components.resolveTagIcon
import com.moodtrack.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    places: List<CustomTagItem>,
    people: List<CustomTagItem>,
    activities: List<CustomTagItem>,
    onUpdateMoods: (List<CustomMoodItem>) -> Unit,
    onUpdatePlaces: (List<CustomTagItem>) -> Unit,
    onUpdatePeople: (List<CustomTagItem>) -> Unit,
    onUpdateActivities: (List<CustomTagItem>) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    languageMode: String,
    onLanguageModeChange: (String) -> Unit,
    onImportBackup: (MoodBackupPayload) -> Unit,
    onResetAll: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val coroutineScope = rememberCoroutineScope()

    var remindersEnabled by remember { mutableStateOf(prefs.remindersEnabled) }
    var streakAlertsEnabled by remember { mutableStateOf(prefs.streakAlertsEnabled) }
    var weeklyBackupAlertsEnabled by remember { mutableStateOf(prefs.weeklyBackupAlertsEnabled) }
    var reminderTimes by remember { mutableStateOf(prefs.reminderTimes) }
    var selectedHour by remember { mutableIntStateOf(12) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    // Custom options inputs
    var newMoodEmoji by remember { mutableStateOf("🤩") }
    var newMoodLabel by remember { mutableStateOf("") }
    var newMoodScore by remember { mutableIntStateOf(10) }
    var scoreMenuExpanded by remember { mutableStateOf(false) }

    var newPlaceLabel by remember { mutableStateOf("") }
    var newPeopleLabel by remember { mutableStateOf("") }
    var newActivityLabel by remember { mutableStateOf("") }

    val appVersionName: String = BuildConfig.VERSION_NAME
    val exportedMsg = stringResource(R.string.toast_exported)
    val importErrorMsg = stringResource(R.string.toast_import_error)
    val reminderAddedMsg = stringResource(R.string.toast_reminder_added)
    var canExactAlarms by remember {
        mutableStateOf(NotificationScheduler.canScheduleExactAlarms(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowAllowed = NotificationScheduler.canScheduleExactAlarms(context)
                if (nowAllowed && !canExactAlarms && remindersEnabled) {
                    NotificationScheduler.rescheduleAll(context, reminderTimes, true)
                }
                canExactAlarms = nowAllowed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val jsonSerializer = remember {
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                val payload = MoodBackupPayload(
                    version = appVersionName,
                    exportDate = Instant.now().toString(),
                    entries = entries,
                    moods = moods,
                    places = places,
                    people = people,
                    activities = activities,
                    reminderTimes = reminderTimes
                )
                val jsonStr = jsonSerializer.encodeToString(payload)
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                }
                onShowMessage(exportedMsg)
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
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
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write((header + rows).toByteArray(Charsets.UTF_8))
                }
                onShowMessage(exportedMsg)
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                val content = runCatching {
                    context.contentResolver.openInputStream(it)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).use { r -> r.readText() }
                    }
                }.getOrNull()

                val trimmedContent = content?.trimStart().orEmpty()
                val imported = if (trimmedContent.isEmpty()) null else runCatching {
                    when {
                        trimmedContent.startsWith("{") ->
                            jsonSerializer.decodeFromString<MoodBackupPayload>(trimmedContent)
                        trimmedContent.startsWith("[") ->
                            MoodBackupPayload(entries = jsonSerializer.decodeFromString<List<MoodEntry>>(trimmedContent))
                        else -> {
                            val dataLines = trimmedContent.lines()
                                .drop(1)
                                .filter { line -> line.isNotBlank() }
                            val csvEntries = dataLines.mapIndexedNotNull { idx, line ->
                                val parts = parseCsvLine(line)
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
                            if (csvEntries.isEmpty() && dataLines.isNotEmpty()) null
                            else MoodBackupPayload(entries = csvEntries)
                        }
                    }
                }.getOrNull()

                val hasData = imported != null && (
                    imported.entries.isNotEmpty() ||
                        imported.moods.isNotEmpty() ||
                        imported.places.isNotEmpty() ||
                        imported.people.isNotEmpty() ||
                        imported.activities.isNotEmpty() ||
                        imported.reminderTimes.isNotEmpty()
                    )

                if (hasData && imported != null) {
                    if (imported.reminderTimes.isNotEmpty()) {
                        reminderTimes = imported.reminderTimes.distinct().sorted()
                        prefs.reminderTimes = reminderTimes
                        NotificationScheduler.rescheduleAll(context, reminderTimes, remindersEnabled)
                    }
                    onImportBackup(imported)
                } else {
                    onShowMessage(importErrorMsg)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Language & Theme Selectors
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.language_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = languageMode == PreferencesManager.LANG_SYSTEM,
                        onClick = { onLanguageModeChange(PreferencesManager.LANG_SYSTEM) },
                        label = { Text(stringResource(R.string.lang_system)) }
                    )
                    FilterChip(
                        selected = languageMode == PreferencesManager.LANG_FR,
                        onClick = { onLanguageModeChange(PreferencesManager.LANG_FR) },
                        label = { Text(stringResource(R.string.lang_fr)) }
                    )
                    FilterChip(
                        selected = languageMode == PreferencesManager.LANG_EN,
                        onClick = { onLanguageModeChange(PreferencesManager.LANG_EN) },
                        label = { Text(stringResource(R.string.lang_en)) }
                    )
                }

                Text(
                    text = stringResource(R.string.theme_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = themeMode == PreferencesManager.THEME_SYSTEM,
                        onClick = { onThemeModeChange(PreferencesManager.THEME_SYSTEM) },
                        label = { Text(stringResource(R.string.theme_system)) }
                    )
                    FilterChip(
                        selected = themeMode == PreferencesManager.THEME_LIGHT,
                        onClick = { onThemeModeChange(PreferencesManager.THEME_LIGHT) },
                        label = { Text(stringResource(R.string.theme_light)) }
                    )
                    FilterChip(
                        selected = themeMode == PreferencesManager.THEME_DARK,
                        onClick = { onThemeModeChange(PreferencesManager.THEME_DARK) },
                        label = { Text(stringResource(R.string.theme_dark)) }
                    )
                }
            }
        }

        // 2. Reminders & Notifications (AlarmManager + Custom TimePicker)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.reminders_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.daily_reminders_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.reminders_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = remindersEnabled,
                        onCheckedChange = { enabled ->
                            remindersEnabled = enabled
                            prefs.remindersEnabled = enabled
                            NotificationScheduler.rescheduleAll(context, reminderTimes, enabled)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.active_reminders),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (remindersEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reminderTimes.forEach { time ->
                        AssistChip(
                            onClick = { },
                            enabled = remindersEnabled,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(time) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val updated = reminderTimes.filterNot { it == time }
                                        reminderTimes = updated
                                        prefs.reminderTimes = updated
                                        NotificationScheduler.rescheduleAll(context, updated, remindersEnabled)
                                    },
                                    enabled = remindersEnabled,
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        enabled = remindersEnabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute))
                    }

                    Button(
                        onClick = {
                            val formatted = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
                            if (!reminderTimes.contains(formatted)) {
                                val updated = (reminderTimes + formatted).sorted()
                                reminderTimes = updated
                                prefs.reminderTimes = updated
                                NotificationScheduler.rescheduleAll(context, updated, remindersEnabled)
                                onShowMessage(reminderAddedMsg)
                            }
                        },
                        enabled = remindersEnabled,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.add_reminder))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.streak_alert_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remindersEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = stringResource(R.string.streak_alert_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = streakAlertsEnabled,
                        enabled = remindersEnabled,
                        onCheckedChange = { enabled ->
                            streakAlertsEnabled = enabled
                            prefs.streakAlertsEnabled = enabled
                            NotificationScheduler.scheduleStreakRiskReminder(context, prefs.lastEntryMillis)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.weekly_backup_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remindersEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = stringResource(R.string.weekly_backup_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = weeklyBackupAlertsEnabled,
                        enabled = remindersEnabled,
                        onCheckedChange = { enabled ->
                            weeklyBackupAlertsEnabled = enabled
                            prefs.weeklyBackupAlertsEnabled = enabled
                            if (enabled) {
                                NotificationScheduler.scheduleWeeklyBackupReminder(context)
                            } else {
                                NotificationScheduler.cancelWeeklyBackupReminder(context)
                            }
                        }
                    )
                }

                if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.exact_alarm_notice),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            }) {
                                Text(stringResource(R.string.allow_exact_alarm))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { MoodNotificationWorker.showDailyMoodNotification(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.test_notification))
                }
            }
        }

        // 3. Data Management (Backup & Restore)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.data_management),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.data_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportJsonLauncher.launch("moodtrack_complete_backup_${LocalDate.now()}.json") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.export_json))
                    }
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("moodtrack_history_backup_${LocalDate.now()}.csv") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.export_csv))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        importFileLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/csv",
                                "text/comma-separated-values",
                                "text/plain",
                                "application/octet-stream"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.import_label))
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_reset_app), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // 4. Customize Options (Moods, Places / Where, People / Who, Activities / What)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.custom_choices),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                // Custom Moods
                Text(
                    text = stringResource(R.string.custom_moods),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moods.forEachIndexed { idx, mood ->
                        AssistChip(
                            onClick = {},
                            label = { Text("${mood.emoji} ${mood.label} (${mood.score}/10)") },
                            trailingIcon = if (moods.size > 3) {
                                {
                                    IconButton(
                                        onClick = {
                                            onUpdateMoods(moods.filterIndexed { i, _ -> i != idx })
                                        },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            } else null
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMoodEmoji,
                        onValueChange = { if (it.length <= 4) newMoodEmoji = it },
                        singleLine = true,
                        modifier = Modifier.width(58.dp)
                    )
                    OutlinedTextField(
                        value = newMoodLabel,
                        onValueChange = { newMoodLabel = it },
                        placeholder = { Text(stringResource(R.string.hint_mood_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        OutlinedButton(onClick = { scoreMenuExpanded = true }) {
                            Text("$newMoodScore")
                        }
                        DropdownMenu(
                            expanded = scoreMenuExpanded,
                            onDismissRequest = { scoreMenuExpanded = false }
                        ) {
                            (10 downTo 1).forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("$s / 10") },
                                    onClick = {
                                        newMoodScore = s
                                        scoreMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = {
                        val trimmed = newMoodLabel.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdateMoods(
                                moods + CustomMoodItem(
                                    score = newMoodScore,
                                    emoji = newMoodEmoji.trim().ifEmpty { "😊" },
                                    label = trimmed
                                )
                            )
                            newMoodLabel = ""
                        }
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                // Custom Places (Where)
                CustomTagEditorSection(
                    title = stringResource(R.string.custom_places),
                    hint = stringResource(R.string.hint_place),
                    items = places,
                    inputValue = newPlaceLabel,
                    onInputChange = { newPlaceLabel = it },
                    onAdd = {
                        val trimmed = newPlaceLabel.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdatePlaces(
                                places + CustomTagItem(
                                    id = "custom_${System.currentTimeMillis()}",
                                    label = trimmed,
                                    icon = "fa-star"
                                )
                            )
                            newPlaceLabel = ""
                        }
                    },
                    onRemove = { idx ->
                        if (places.size > 1) onUpdatePlaces(places.filterIndexed { i, _ -> i != idx })
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                // Custom People (Who)
                CustomTagEditorSection(
                    title = stringResource(R.string.custom_people),
                    hint = stringResource(R.string.hint_people),
                    items = people,
                    inputValue = newPeopleLabel,
                    onInputChange = { newPeopleLabel = it },
                    onAdd = {
                        val trimmed = newPeopleLabel.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdatePeople(
                                people + CustomTagItem(
                                    id = "custom_${System.currentTimeMillis()}",
                                    label = trimmed,
                                    icon = "fa-star"
                                )
                            )
                            newPeopleLabel = ""
                        }
                    },
                    onRemove = { idx ->
                        if (people.size > 1) onUpdatePeople(people.filterIndexed { i, _ -> i != idx })
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                // Custom Activities (What)
                CustomTagEditorSection(
                    title = stringResource(R.string.custom_activities),
                    hint = stringResource(R.string.hint_activity),
                    items = activities,
                    inputValue = newActivityLabel,
                    onInputChange = { newActivityLabel = it },
                    onAdd = {
                        val trimmed = newActivityLabel.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdateActivities(
                                activities + CustomTagItem(
                                    id = "custom_${System.currentTimeMillis()}",
                                    label = trimmed,
                                    icon = "fa-star"
                                )
                            )
                            newActivityLabel = ""
                        }
                    },
                    onRemove = { idx ->
                        if (activities.size > 1) onUpdateActivities(activities.filterIndexed { i, _ -> i != idx })
                    }
                )
            }
        }

        // 5. Credits & Clean Dynamic Version right under MoodTrack
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(stringResource(R.string.app_version, appVersionName))
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.credits_author),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.font_credits_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Plus Jakarta Sans",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tokotype",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://fonts.google.com/specimen/Plus+Jakarta+Sans")
                            )
                            runCatching { context.startActivity(intent) }
                        }) {
                            Text(stringResource(R.string.font_link_label))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JetBrains Mono",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "JetBrains",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.jetbrains.com/lp/mono/")
                            )
                            runCatching { context.startActivity(intent) }
                        }) {
                            Text(stringResource(R.string.font_link_label))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.privacy_policy_btn))
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/TheUnforgiven71/MoodTrack")
                        )
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.github_link))
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.select_time_title)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.btn_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_modal_title)) },
            text = { Text(stringResource(R.string.reset_modal_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        reminderTimes = listOf("09:00", "20:00")
                        remindersEnabled = true
                        streakAlertsEnabled = true
                        weeklyBackupAlertsEnabled = true
                        prefs.lastEntryMillis = 0L
                        NotificationScheduler.rescheduleAll(context, reminderTimes, true)
                        onResetAll()
                    }
                ) {
                    Text(stringResource(R.string.btn_confirm_reset), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomTagEditorSection(
    title: String,
    hint: String,
    items: List<CustomTagItem>,
    inputValue: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { idx, item ->
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(
                            imageVector = resolveTagIcon(item.icon),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(item.label) },
                    trailingIcon = if (items.size > 1) {
                        {
                            IconButton(
                                onClick = { onRemove(idx) },
                                modifier = Modifier.size(16.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    } else null
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputValue,
                onValueChange = onInputChange,
                placeholder = { Text(hint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onAdd,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' -> {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            }
            ch == ',' && !inQuotes -> {
                result.add(current.toString().trim())
                current.setLength(0)
            }
            else -> current.append(ch)
        }
        i++
    }
    result.add(current.toString().trim())
    return result
}
