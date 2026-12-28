package com.moodtrack.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.moodtrack.app.BuildConfig
import com.moodtrack.app.R
import com.moodtrack.app.data.AutoBackupManager
import com.moodtrack.app.data.AutoBackupStatus
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.data.MoodBackupPayload
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.MoodNotificationWorker
import com.moodtrack.app.notifications.NotificationScheduler
import com.moodtrack.app.ui.components.MoodTrackAppIcon
import com.moodtrack.app.ui.components.settings.AccentColorCarousel
import com.moodtrack.app.ui.components.settings.BackupDocumentCreateRequest
import com.moodtrack.app.ui.components.settings.BackupDocumentOpenRequest
import com.moodtrack.app.ui.components.settings.CreateBackupDocumentContract
import com.moodtrack.app.ui.components.settings.CustomChoicesCard
import com.moodtrack.app.ui.components.settings.OfflineUpdateInfoDialog
import com.moodtrack.app.ui.components.settings.OpenBackupDocumentContract
import com.moodtrack.app.ui.components.settings.PinCodeDialog
import com.moodtrack.app.ui.components.settings.PinDialogMode
import com.moodtrack.app.ui.components.settings.ReminderTimePickerDialog
import com.moodtrack.app.ui.components.settings.ResetDataConfirmationDialog
import com.moodtrack.app.ui.components.settings.hasAnyData
import com.moodtrack.app.ui.components.settings.readBackupPayloadFromUri
import com.moodtrack.app.ui.components.settings.writeTextToUri
import com.moodtrack.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AUTO_BACKUP_TIMESTAMP_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@OptIn(ExperimentalLayoutApi::class)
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
    accentPalette: String = PreferencesManager.ACCENT_VIOLET,
    onAccentPaletteChange: (String) -> Unit = {},
    customAccentArgb: Int = PreferencesManager.DEFAULT_CUSTOM_ACCENT_ARGB,
    onCustomAccentChange: (Int) -> Unit = {},
    hapticsEnabled: Boolean = true,
    onHapticsEnabledChange: (Boolean) -> Unit = {},
    languageMode: String,
    onLanguageModeChange: (String) -> Unit,
    onImportBackup: (MoodBackupPayload) -> Unit,
    onResetAll: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReplayTutorial: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val coroutineScope = rememberCoroutineScope()

    var remindersEnabled by remember { mutableStateOf(prefs.remindersEnabled) }
    var streakAlertsEnabled by remember { mutableStateOf(prefs.streakAlertsEnabled) }
    var weeklyBackupAlertsEnabled by remember { mutableStateOf(prefs.weeklyBackupAlertsEnabled) }
    var autoBackupEnabled by remember { mutableStateOf(prefs.autoBackupEnabled) }
    var lastAutoBackupMillis by remember { mutableLongStateOf(prefs.lastAutoBackupMillis) }
    var isRunningAutoBackup by remember { mutableStateOf(false) }
    var reminderTimes by remember { mutableStateOf(prefs.reminderTimes) }
    var selectedHour by rememberSaveable { mutableIntStateOf(12) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(0) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var pinLockEnabled by remember { mutableStateOf(prefs.isPinLockEnabled) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    val haptics = LocalHapticFeedback.current

    val appVersionName: String = BuildConfig.VERSION_NAME
    val pinEnabledMsg = stringResource(R.string.pin_enabled_toast)
    val pinDisabledMsg = stringResource(R.string.pin_disabled_toast)
    val exportedMsg = stringResource(R.string.toast_exported)
    val exportErrorMsg = stringResource(R.string.toast_export_error)
    val importErrorMsg = stringResource(R.string.toast_import_error)
    val notifPermissionNeededMsg = stringResource(R.string.toast_notif_permission_needed)
    val reminderAddedMsg = stringResource(R.string.toast_reminder_added)
    val autoBackupDestination = remember { AutoBackupManager.destinationDisplayPath() }
    val autoBackupDoneMsg = stringResource(R.string.toast_auto_backup_done, autoBackupDestination)
    val autoBackupEmptyMsg = stringResource(R.string.toast_auto_backup_empty)
    val autoBackupErrorMsg = stringResource(R.string.toast_auto_backup_error)

    fun triggerTestNotification(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                onShowMessage(notifPermissionNeededMsg)
                return
            }
        }
        action()
    }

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
                lastAutoBackupMillis = prefs.lastAutoBackupMillis
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = CreateBackupDocumentContract()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                val ok = writeTextToUri(context, it) {
                    AutoBackupManager.buildBackupJson(
                        versionName = appVersionName,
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
                        streakGoalDays = prefs.streakGoalDays
                    )
                }
                onShowMessage(if (ok) exportedMsg else exportErrorMsg)
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = CreateBackupDocumentContract()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                val ok = writeTextToUri(context, it) {
                    AutoBackupManager.buildHistoryCsv(entries)
                }
                onShowMessage(if (ok) exportedMsg else exportErrorMsg)
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = OpenBackupDocumentContract()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                val imported = readBackupPayloadFromUri(context, it)
                if (imported != null && imported.hasAnyData()) {
                    imported.remindersEnabled?.let { enabled ->
                        remindersEnabled = enabled
                        prefs.remindersEnabled = enabled
                    }
                    imported.streakAlertsEnabled?.let { enabled ->
                        streakAlertsEnabled = enabled
                        prefs.streakAlertsEnabled = enabled
                    }
                    imported.weeklyBackupAlertsEnabled?.let { enabled ->
                        weeklyBackupAlertsEnabled = enabled
                        prefs.weeklyBackupAlertsEnabled = enabled
                    }
                    imported.autoBackupEnabled?.let { enabled ->
                        autoBackupEnabled = enabled
                        prefs.autoBackupEnabled = enabled
                        if (enabled) {
                            AutoBackupManager.scheduleDailyCheck(context)
                            NotificationScheduler.cancelWeeklyBackupReminder(context)
                        } else {
                            AutoBackupManager.cancelDailyCheck(context)
                            if (weeklyBackupAlertsEnabled && remindersEnabled) {
                                NotificationScheduler.scheduleWeeklyBackupReminder(context)
                            }
                        }
                    }
                    if (imported.reminderTimes.isNotEmpty()) {
                        reminderTimes = imported.reminderTimes.distinct().sorted()
                        prefs.reminderTimes = reminderTimes
                    }
                    if (imported.reminderTimes.isNotEmpty() || imported.remindersEnabled != null) {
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
                    listOf(
                        PreferencesManager.LANG_SYSTEM to R.string.lang_system,
                        PreferencesManager.LANG_FR to R.string.lang_fr,
                        PreferencesManager.LANG_EN to R.string.lang_en
                    ).forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = languageMode == mode,
                            onClick = { onLanguageModeChange(mode) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.theme_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        PreferencesManager.THEME_SYSTEM to R.string.theme_system,
                        PreferencesManager.THEME_LIGHT to R.string.theme_light,
                        PreferencesManager.THEME_DARK to R.string.theme_dark
                    ).forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                AccentColorCarousel(
                    themeMode = themeMode,
                    accentPalette = accentPalette,
                    hapticsEnabled = hapticsEnabled,
                    onAccentPaletteChange = onAccentPaletteChange,
                    customAccentArgb = customAccentArgb,
                    onCustomAccentApply = onCustomAccentChange
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.haptics_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.haptics_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onHapticsEnabledChange(enabled)
                            if (enabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        modifier = Modifier.testTag("haptics_switch")
                    )
                }
            }
        }

        // 2. Reminders & Notifications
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                                    enabled = remindersEnabled
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.remove_item_desc, time),
                                        modifier = Modifier.size(16.dp)
                                    )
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                val weeklyReminderInteractive = remindersEnabled && !autoBackupEnabled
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
                            color = if (weeklyReminderInteractive) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = stringResource(
                                if (autoBackupEnabled) {
                                    R.string.weekly_backup_paused_subtitle
                                } else {
                                    R.string.weekly_backup_subtitle
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = weeklyBackupAlertsEnabled,
                        enabled = weeklyReminderInteractive,
                        onCheckedChange = { enabled ->
                            weeklyBackupAlertsEnabled = enabled
                            prefs.weeklyBackupAlertsEnabled = enabled
                            if (enabled && !autoBackupEnabled) {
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
                                    data = "package:${context.packageName}".toUri()
                                }
                                runCatching { context.startActivity(intent) }
                            }) {
                                Text(stringResource(R.string.allow_exact_alarm))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationTestButton(
                        label = stringResource(R.string.test_notification),
                        onClick = { triggerTestNotification { MoodNotificationWorker.showDailyMoodNotification(context) } }
                    )
                    NotificationTestButton(
                        label = stringResource(R.string.test_streak_notification),
                        onClick = { triggerTestNotification { MoodNotificationWorker.showStreakRiskNotification(context) } }
                    )
                    NotificationTestButton(
                        label = stringResource(R.string.test_weekly_backup_notification),
                        onClick = { triggerTestNotification { MoodNotificationWorker.showWeeklyBackupNotification(context) } }
                    )
                }
            }
        }

        // 2b. Privacy PIN Lock (optional, OFF by default)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.pin_lock_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pin_lock_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.pin_lock_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = pinLockEnabled,
                        onCheckedChange = { enable ->
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            pinDialogMode = if (enable) {
                                PinDialogMode.SETUP
                            } else {
                                PinDialogMode.VERIFY_TO_DISABLE
                            }
                        },
                        modifier = Modifier.testTag("pin_lock_switch")
                    )
                }
            }
        }

        // 3. Data Management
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
                        onClick = {
                            coroutineScope.launch {
                                val initialUri = AutoBackupManager.prepareManualBackupInitialUri(context)
                                exportJsonLauncher.launch(
                                    BackupDocumentCreateRequest(
                                        fileName = "moodtrack_complete_backup_${LocalDate.now()}.json",
                                        mimeType = "application/json",
                                        initialUri = initialUri
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.export_json))
                    }
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val initialUri = AutoBackupManager.prepareManualBackupInitialUri(context)
                                exportCsvLauncher.launch(
                                    BackupDocumentCreateRequest(
                                        fileName = "moodtrack_history_backup_${LocalDate.now()}.csv",
                                        mimeType = "text/csv",
                                        initialUri = initialUri
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.export_csv))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val initialUri = AutoBackupManager.existingManualBackupInitialUri(context)
                            importFileLauncher.launch(
                                BackupDocumentOpenRequest(
                                    mimeTypes = listOf(
                                        "application/json",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "text/plain",
                                        "application/octet-stream"
                                    ),
                                    initialUri = initialUri
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.import_label))
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.auto_backup_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.auto_backup_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoBackupEnabled,
                        onCheckedChange = { enabled ->
                            autoBackupEnabled = enabled
                            prefs.autoBackupEnabled = enabled
                            if (enabled) {
                                AutoBackupManager.scheduleDailyCheck(context)
                                NotificationScheduler.cancelWeeklyBackupReminder(context)
                                coroutineScope.launch {
                                    isRunningAutoBackup = true
                                    val status = AutoBackupManager.runBackup(context, force = false)
                                    isRunningAutoBackup = false
                                    lastAutoBackupMillis = prefs.lastAutoBackupMillis
                                    if (status == AutoBackupStatus.SUCCESS) {
                                        onShowMessage(autoBackupDoneMsg)
                                    }
                                }
                            } else {
                                AutoBackupManager.cancelDailyCheck(context)
                                NotificationScheduler.scheduleWeeklyBackupReminder(context)
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = autoBackupEnabled) {
                    val lastBackupFormatted = remember(lastAutoBackupMillis) {
                        if (lastAutoBackupMillis > 0L) {
                            Instant.ofEpochMilli(lastAutoBackupMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(AUTO_BACKUP_TIMESTAMP_FORMATTER)
                        } else {
                            null
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.auto_backup_destination, autoBackupDestination),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.auto_backup_formats),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = stringResource(
                                    R.string.auto_backup_last,
                                    lastBackupFormatted ?: stringResource(R.string.auto_backup_never)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FilledTonalButton(
                                onClick = {
                                    if (!isRunningAutoBackup) {
                                        coroutineScope.launch {
                                            isRunningAutoBackup = true
                                            val status = AutoBackupManager.runBackup(context, force = true)
                                            isRunningAutoBackup = false
                                            lastAutoBackupMillis = prefs.lastAutoBackupMillis
                                            when (status) {
                                                AutoBackupStatus.SUCCESS -> onShowMessage(autoBackupDoneMsg)
                                                AutoBackupStatus.SKIPPED_NO_ENTRIES -> onShowMessage(autoBackupEmptyMsg)
                                                else -> onShowMessage(autoBackupErrorMsg)
                                            }
                                        }
                                    }
                                },
                                enabled = !isRunningAutoBackup,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isRunningAutoBackup) {
                                            R.string.auto_backup_running
                                        } else {
                                            R.string.auto_backup_now
                                        }
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_reset_app), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // 4. Customize Options
        CustomChoicesCard(
            moods = moods,
            places = places,
            people = people,
            activities = activities,
            onUpdateMoods = onUpdateMoods,
            onUpdatePlaces = onUpdatePlaces,
            onUpdatePeople = onUpdatePeople,
            onUpdateActivities = onUpdateActivities
        )

        // 5. Credits & App Info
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
                MoodTrackAppIcon(size = 56.dp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                SuggestionChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.app_version, appVersionName)) }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.credits_author),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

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
                OutlinedButton(
                    onClick = onReplayTutorial,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.tutorial_replay_btn))
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showUpdateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.update_check_btn))
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://github.com/TheUnforgiven71/MoodTrack".toUri()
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
        ReminderTimePickerDialog(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            onConfirm = { hour, minute ->
                selectedHour = hour
                selectedMinute = minute
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showResetDialog) {
        ResetDataConfirmationDialog(
            onConfirm = {
                showResetDialog = false
                reminderTimes = listOf("09:00", "20:00")
                remindersEnabled = true
                streakAlertsEnabled = true
                weeklyBackupAlertsEnabled = true
                autoBackupEnabled = false
                lastAutoBackupMillis = 0L
                AutoBackupManager.cancelDailyCheck(context)
                prefs.lastEntryMillis = 0L
                NotificationScheduler.rescheduleAll(context, reminderTimes, true)
                onResetAll()
            },
            onDismiss = { showResetDialog = false }
        )
    }

    if (showUpdateDialog) {
        OfflineUpdateInfoDialog(
            appVersionName = appVersionName,
            onDismiss = { showUpdateDialog = false }
        )
    }

    val activePinDialogMode = pinDialogMode
    if (activePinDialogMode != null) {
        PinCodeDialog(
            mode = activePinDialogMode,
            hapticsEnabled = hapticsEnabled,
            verifyPin = { prefs.verifyPinCode(it) },
            onPinCreated = { pin ->
                prefs.setPinCode(pin)
                pinLockEnabled = true
                pinDialogMode = null
                onShowMessage(pinEnabledMsg)
            },
            onVerifiedDisable = {
                prefs.clearPinCode()
                pinLockEnabled = false
                pinDialogMode = null
                onShowMessage(pinDisabledMsg)
            },
            onDismiss = { pinDialogMode = null }
        )
    }
}

@Composable
private fun NotificationTestButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}
