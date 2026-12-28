package com.moodtrack.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moodtrack.app.MoodTrackApp
import com.moodtrack.app.R
import com.moodtrack.app.data.AutoBackupManager
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.MoodTrackDefaults
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.NotificationScheduler
import com.moodtrack.app.ui.components.AppGuideDialog
import com.moodtrack.app.ui.components.MoodTrackAppIcon
import com.moodtrack.app.ui.components.SpotlightTourOverlay
import com.moodtrack.app.ui.components.StreakSummary
import com.moodtrack.app.ui.components.StreakSummaryDialog
import com.moodtrack.app.ui.components.nextStreakGoal
import com.moodtrack.app.ui.components.stats.EvolutionChartGrouping
import com.moodtrack.app.ui.components.stats.EvolutionFullscreenOverlay
import com.moodtrack.app.ui.components.stats.EvolutionTimeFilter
import com.moodtrack.app.ui.screens.DashboardScreen
import com.moodtrack.app.ui.screens.EntryScreen
import com.moodtrack.app.ui.screens.HistoryFilterRequest
import com.moodtrack.app.ui.screens.HistoryScreen
import com.moodtrack.app.ui.screens.PrivacyPolicyDialog
import com.moodtrack.app.ui.screens.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class MoodTrackTab {
    ENTRY, STATS, HISTORY, SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodTrackRootNavigation(
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    accentPalette: String = PreferencesManager.ACCENT_VIOLET,
    onAccentPaletteChange: (String) -> Unit = {},
    customAccentArgb: Int = PreferencesManager.DEFAULT_CUSTOM_ACCENT_ARGB,
    onCustomAccentChange: (Int) -> Unit = {},
    onRestoreAccent: (String?, Int?) -> Unit = { palette, customArgb ->
        if (customArgb != null) onCustomAccentChange(customArgb)
        if (palette != null && palette != PreferencesManager.ACCENT_CUSTOM) {
            onAccentPaletteChange(palette)
        }
    },
    hapticsEnabled: Boolean = true,
    onHapticsEnabledChange: (Boolean) -> Unit = {},
    languageMode: String,
    onLanguageModeChange: (String) -> Unit,
    onResetPreferences: () -> Unit,
    initialTab: MoodTrackTab = MoodTrackTab.ENTRY,
    tabRequestKey: Int = 0,
    isSplashVisible: Boolean = false
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoodTrackApp
    val dao = remember { app.database.moodDao() }
    val prefs = remember { PreferencesManager(context) }
    val entries by dao.getAllEntries().collectAsState(initial = emptyList())

    val isFrench = when (languageMode) {
        PreferencesManager.LANG_FR -> true
        PreferencesManager.LANG_EN -> false
        else -> Locale.getDefault().language.startsWith("fr")
    }

    val localizedEntries = remember(entries, isFrench) {
        entries.map { MoodTrackDefaults.localizeEntry(it, isFrench) }
    }

    var moods by remember(isFrench) { mutableStateOf(prefs.getMoods(isFrench)) }
    var places by remember(isFrench) { mutableStateOf(prefs.getPlaces(isFrench)) }
    var people by remember(isFrench) { mutableStateOf(prefs.getPeople(isFrench)) }
    var activities by remember(isFrench) { mutableStateOf(prefs.getActivities(isFrench)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    suspend fun syncStreakRiskAlarm() {
        withContext(Dispatchers.IO) {
            val latestMillis = dao.getAllEntryDatesDesc()
                .mapNotNull { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
                .maxOrNull() ?: 0L
            prefs.lastEntryMillis = latestMillis
            NotificationScheduler.scheduleStreakRiskReminder(context, latestMillis)
        }
    }

    LaunchedEffect(Unit) {
        val migratedActivities = withContext(Dispatchers.IO) {
            val didMigrate = prefs.migrateActivitiesIfNeeded(isFrench)
            if (didMigrate) {
                dao.migrateLegacyChoresActivity(if (isFrench) "Tâches" else "Tasks")
                prefs.getActivities(isFrench)
            } else {
                null
            }
        }
        if (migratedActivities != null) {
            activities = migratedActivities
        }
        syncStreakRiskAlarm()
    }

    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showStreakDialog by rememberSaveable { mutableStateOf(false) }
    var showInfoGuideDialog by rememberSaveable { mutableStateOf(false) }
    var tutorialStep by rememberSaveable { mutableStateOf<Int?>(null) }
    var resumeTourAfterGuide by rememberSaveable { mutableStateOf(false) }
    var pendingTutorialTrigger by rememberSaveable { mutableStateOf(!prefs.hasSeenTutorial) }
    var streakGoalDays by rememberSaveable { mutableStateOf(prefs.streakGoalDays) }
    var pendingHistoryFilter by remember { mutableStateOf<HistoryFilterRequest?>(null) }

    val localDateSaver = remember {
        Saver<LocalDate, String>(save = { it.toString() }, restore = { LocalDate.parse(it) })
    }
    var statsTimeFilter by rememberSaveable { mutableStateOf(EvolutionTimeFilter.ALL) }
    var statsCustomStartDate by rememberSaveable(stateSaver = localDateSaver) {
        mutableStateOf(LocalDate.now().minusDays(30))
    }
    var statsCustomEndDate by rememberSaveable(stateSaver = localDateSaver) {
        mutableStateOf(LocalDate.now())
    }
    var statsChartGrouping by rememberSaveable { mutableStateOf(EvolutionChartGrouping.LATEST) }
    var showEvolutionFullscreen by rememberSaveable { mutableStateOf(false) }

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var infoPillBounds by remember { mutableStateOf<Rect?>(null) }
    var statsTabBounds by remember { mutableStateOf<Rect?>(null) }
    var historyTabBounds by remember { mutableStateOf<Rect?>(null) }
    var settingsTabBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(initialTab, tabRequestKey) {
        if (tabRequestKey > 0) {
            selectedTab = initialTab
            showPrivacyPolicy = false
            showInfoGuideDialog = false
            showEvolutionFullscreen = false
            tutorialStep = null
            resumeTourAfterGuide = false
        }
    }

    LaunchedEffect(
        isSplashVisible,
        pendingTutorialTrigger,
        selectedTab,
        showPrivacyPolicy,
        showInfoGuideDialog,
        showStreakDialog
    ) {
        if (
            !isSplashVisible &&
            pendingTutorialTrigger &&
            selectedTab == MoodTrackTab.ENTRY &&
            !showPrivacyPolicy &&
            !showInfoGuideDialog &&
            !showStreakDialog
        ) {
            delay(320L)
            if (!prefs.hasSeenTutorial && selectedTab == MoodTrackTab.ENTRY && !showPrivacyPolicy) {
                tutorialStep = 0
                pendingTutorialTrigger = false
            }
        }
    }

    fun finishTutorial() {
        tutorialStep = null
        resumeTourAfterGuide = false
        pendingTutorialTrigger = false
        prefs.hasSeenTutorial = true
    }

    fun closeGuideDialog() {
        showInfoGuideDialog = false
        if (resumeTourAfterGuide) {
            resumeTourAfterGuide = false
            tutorialStep = 1
        }
    }

    fun closePrivacyPolicy() {
        showPrivacyPolicy = false
        if (resumeTourAfterGuide && selectedTab == MoodTrackTab.ENTRY) {
            resumeTourAfterGuide = false
            tutorialStep = 1
        }
    }

    BackHandler(enabled = tutorialStep != null) {
        finishTutorial()
    }

    val savedMsg = stringResource(R.string.toast_saved)
    val entryUpdatedMsg = stringResource(R.string.toast_entry_updated)
    val entryDeletedMsg = stringResource(R.string.toast_entry_deleted)
    val undoLabel = stringResource(R.string.action_undo)
    val importedMsg = stringResource(R.string.toast_imported)
    val resetMsg = stringResource(R.string.toast_reset)

    val zone = remember { ZoneId.systemDefault() }
    val streakSummary = remember(entries, zone) { computeStreakSummary(entries, zone) }
    val currentStreak = streakSummary.currentStreak
    LaunchedEffect(currentStreak) {
        if (currentStreak >= streakGoalDays && streakGoalDays < 365) {
            val nextGoal = nextStreakGoal(currentStreak)
            if (nextGoal != streakGoalDays) {
                streakGoalDays = nextGoal
                prefs.streakGoalDays = nextGoal
            }
        }
    }
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val maxDialogHeight = (configuration.screenHeightDp * 0.55f).dp.coerceIn(180.dp, 400.dp)

    if (showStreakDialog) {
        StreakSummaryDialog(
            streakSummary = streakSummary,
            streakGoalDays = streakGoalDays,
            onStreakGoalChange = { newGoal ->
                streakGoalDays = newGoal
                prefs.streakGoalDays = newGoal
            },
            isFrench = isFrench,
            onLogNow = {
                showStreakDialog = false
                showPrivacyPolicy = false
                selectedTab = MoodTrackTab.ENTRY
            },
            onDismiss = { showStreakDialog = false }
        )
    }

    if (showInfoGuideDialog) {
        AppGuideDialog(
            maxDialogHeight = maxDialogHeight,
            onOpenPrivacyPolicy = {
                showInfoGuideDialog = false
                showPrivacyPolicy = true
            },
            onDismiss = { closeGuideDialog() }
        )
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(
            onDismiss = { closePrivacyPolicy() }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val next = coords.positionInRoot()
                if (next != rootTopLeft) rootTopLeft = next
            }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoodTrackAppIcon(size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (selectedTab == MoodTrackTab.ENTRY) {
                            Surface(
                                onClick = { showInfoGuideDialog = true },
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .onGloballyPositioned { coords ->
                                        val next = coords.boundsInRoot().translate(-rootTopLeft)
                                        if (next != infoPillBounds) infoPillBounds = next
                                    },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (screenWidthDp >= 440) 11.dp else 9.dp,
                                        vertical = 6.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = stringResource(R.string.guide_button_desc),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (screenWidthDp >= 440) {
                                        Text(
                                            text = stringResource(R.string.guide_pill_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else if (selectedTab == MoodTrackTab.STATS) {
                            val unit = if (isFrench) "j" else "d"
                            val badgeText = if (screenWidthDp >= 440) {
                                "$currentStreak ${stringResource(R.string.days_in_a_row)}"
                            } else {
                                "$currentStreak$unit"
                            }
                            Surface(
                                onClick = { showStreakDialog = true },
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD97706),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                val navItems = listOf(
                    Triple(MoodTrackTab.ENTRY, R.string.tab_entry, Icons.Filled.AddCircle to Icons.Outlined.AddCircleOutline),
                    Triple(MoodTrackTab.STATS, R.string.tab_stats, Icons.Filled.BarChart to Icons.Outlined.BarChart),
                    Triple(MoodTrackTab.HISTORY, R.string.tab_history, Icons.Filled.History to Icons.Outlined.History),
                    Triple(MoodTrackTab.SETTINGS, R.string.tab_settings, Icons.Filled.Settings to Icons.Outlined.Settings)
                )
                NavigationBar {
                    navItems.forEach { (tab, labelRes, iconPair) ->
                        val isSelected = selectedTab == tab
                        val tabModifier = when (tab) {
                            MoodTrackTab.STATS -> Modifier.onGloballyPositioned { coords ->
                                val next = coords.boundsInRoot().translate(-rootTopLeft)
                                if (next != statsTabBounds) statsTabBounds = next
                            }
                            MoodTrackTab.HISTORY -> Modifier.onGloballyPositioned { coords ->
                                val next = coords.boundsInRoot().translate(-rootTopLeft)
                                if (next != historyTabBounds) historyTabBounds = next
                            }
                            MoodTrackTab.SETTINGS -> Modifier.onGloballyPositioned { coords ->
                                val next = coords.boundsInRoot().translate(-rootTopLeft)
                                if (next != settingsTabBounds) settingsTabBounds = next
                            }
                            MoodTrackTab.ENTRY -> Modifier
                        }
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                selectedTab = tab
                                showPrivacyPolicy = false
                                showInfoGuideDialog = false
                                showEvolutionFullscreen = false
                            },
                            modifier = tabModifier,
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) iconPair.first else iconPair.second,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                MoodTrackTab.ENTRY -> EntryScreen(
                    moods = moods,
                    places = places,
                    peopleOptions = people,
                    activities = activities,
                    modifier = Modifier.padding(innerPadding),
                    onSaveEntry = { entry: MoodEntry ->
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                dao.insertEntry(entry)
                                prefs.markDataModified()
                            }
                            syncStreakRiskAlarm()
                            selectedTab = MoodTrackTab.STATS
                            snackbarHostState.showSnackbar(savedMsg)
                        }
                    }
                )
                MoodTrackTab.STATS -> DashboardScreen(
                    entries = localizedEntries,
                    moods = moods,
                    timeFilter = statsTimeFilter,
                    onTimeFilterChange = { statsTimeFilter = it },
                    customStartDate = statsCustomStartDate,
                    onCustomStartDateChange = { statsCustomStartDate = it },
                    customEndDate = statsCustomEndDate,
                    onCustomEndDateChange = { statsCustomEndDate = it },
                    chartGrouping = statsChartGrouping,
                    onChartGroupingChange = { statsChartGrouping = it },
                    onOpenEvolutionFullscreen = { showEvolutionFullscreen = true },
                    currentStreak = currentStreak,
                    streakGoalDays = streakGoalDays,
                    onOpenStreakDialog = { showStreakDialog = true },
                    hapticsEnabled = hapticsEnabled,
                    onOpenHistory = { request ->
                        pendingHistoryFilter = request
                        selectedTab = MoodTrackTab.HISTORY
                    },
                    modifier = Modifier.padding(innerPadding)
                )
                MoodTrackTab.HISTORY -> HistoryScreen(
                    entries = localizedEntries,
                    moods = moods,
                    places = places,
                    peopleOptions = people,
                    activities = activities,
                    filterRequest = pendingHistoryFilter,
                    onFilterRequestConsumed = { pendingHistoryFilter = null },
                    onUpdateEntry = { updated ->
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                dao.insertEntry(updated)
                                prefs.markDataModified()
                            }
                            syncStreakRiskAlarm()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(entryUpdatedMsg)
                        }
                    },
                    onDeleteEntry = { entry ->
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                dao.deleteEntry(entry)
                                prefs.markDataModified()
                            }
                            syncStreakRiskAlarm()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = entryDeletedMsg,
                                actionLabel = undoLabel,
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                withContext(Dispatchers.IO) {
                                    dao.insertEntry(entry)
                                    prefs.markDataModified()
                                }
                                syncStreakRiskAlarm()
                            }
                        }
                    },
                    modifier = Modifier.padding(innerPadding)
                )
                MoodTrackTab.SETTINGS -> SettingsScreen(
                    entries = localizedEntries,
                    moods = moods,
                    places = places,
                    people = people,
                    activities = activities,
                    onUpdateMoods = { updated ->
                        moods = updated
                        prefs.saveMoods(updated)
                    },
                    onUpdatePlaces = { updated ->
                        places = updated
                        prefs.savePlaces(updated)
                    },
                    onUpdatePeople = { updated ->
                        people = updated
                        prefs.savePeople(updated)
                    },
                    onUpdateActivities = { updated ->
                        activities = updated
                        prefs.saveActivities(updated)
                    },
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    accentPalette = accentPalette,
                    onAccentPaletteChange = onAccentPaletteChange,
                    customAccentArgb = customAccentArgb,
                    onCustomAccentChange = onCustomAccentChange,
                    hapticsEnabled = hapticsEnabled,
                    onHapticsEnabledChange = onHapticsEnabledChange,
                    languageMode = languageMode,
                    onLanguageModeChange = onLanguageModeChange,
                    onImportBackup = { payload ->
                        coroutineScope.launch {
                            if (payload.entries.isNotEmpty()) {
                                withContext(Dispatchers.IO) {
                                    val normalizedEntries = payload.entries.map {
                                        MoodTrackDefaults.localizeEntry(it, isFrench)
                                    }
                                    dao.insertAll(normalizedEntries)
                                }
                            }
                            if (payload.moods.isNotEmpty()) {
                                val normalizedMoods = MoodTrackDefaults.localizeMoods(payload.moods, isFrench)
                                moods = normalizedMoods
                                prefs.saveMoods(normalizedMoods)
                            }
                            if (payload.places.isNotEmpty()) {
                                val normalizedPlaces = MoodTrackDefaults.localizeTags(
                                    payload.places,
                                    MoodTrackDefaults.TagCategory.PLACE,
                                    isFrench
                                )
                                places = normalizedPlaces
                                prefs.savePlaces(normalizedPlaces)
                            }
                            if (payload.people.isNotEmpty()) {
                                val normalizedPeople = MoodTrackDefaults.localizeTags(
                                    payload.people,
                                    MoodTrackDefaults.TagCategory.PEOPLE,
                                    isFrench
                                )
                                people = normalizedPeople
                                prefs.savePeople(normalizedPeople)
                            }
                            if (payload.activities.isNotEmpty()) {
                                val normalizedActivities = MoodTrackDefaults.localizeTags(
                                    payload.activities,
                                    MoodTrackDefaults.TagCategory.ACTIVITY,
                                    isFrench
                                )
                                activities = normalizedActivities
                                prefs.saveActivities(normalizedActivities)
                            }
                            payload.themeMode?.takeIf {
                                it == PreferencesManager.THEME_SYSTEM ||
                                    it == PreferencesManager.THEME_LIGHT ||
                                    it == PreferencesManager.THEME_DARK
                            }?.let { onThemeModeChange(it) }
                            val importedCustomArgb = payload.customAccentArgb
                            val importedPalette = payload.accentPalette?.takeIf {
                                it in setOf(
                                    PreferencesManager.ACCENT_SYSTEM,
                                    PreferencesManager.ACCENT_VIOLET,
                                    PreferencesManager.ACCENT_LAVENDER,
                                    PreferencesManager.ACCENT_INDIGO,
                                    PreferencesManager.ACCENT_OCEAN,
                                    PreferencesManager.ACCENT_SKY,
                                    PreferencesManager.ACCENT_TEAL,
                                    PreferencesManager.ACCENT_MINT,
                                    PreferencesManager.ACCENT_EMERALD,
                                    PreferencesManager.ACCENT_LIME,
                                    PreferencesManager.ACCENT_AMBER,
                                    PreferencesManager.ACCENT_PEACH,
                                    PreferencesManager.ACCENT_CORAL,
                                    PreferencesManager.ACCENT_ROSE,
                                    PreferencesManager.ACCENT_MAGENTA,
                                    PreferencesManager.ACCENT_SLATE,
                                    PreferencesManager.ACCENT_CUSTOM
                                )
                            }
                            if (importedCustomArgb != null || importedPalette != null) {
                                onRestoreAccent(importedPalette, importedCustomArgb)
                            }
                            payload.hapticsEnabled?.let { onHapticsEnabledChange(it) }
                            payload.languageMode?.takeIf {
                                it == PreferencesManager.LANG_SYSTEM ||
                                    it == PreferencesManager.LANG_FR ||
                                    it == PreferencesManager.LANG_EN
                            }?.let { onLanguageModeChange(it) }
                            payload.streakGoalDays?.let { goal ->
                                val clamped = goal.coerceIn(1, 365)
                                streakGoalDays = clamped
                                prefs.streakGoalDays = clamped
                            }
                            prefs.markDataModified()
                            syncStreakRiskAlarm()
                            snackbarHostState.showSnackbar(importedMsg)
                        }
                    },
                    onResetAll = {
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                dao.clearAll()
                            }
                            AutoBackupManager.cancelDailyCheck(context)
                            onResetPreferences()
                            syncStreakRiskAlarm()
                            moods = prefs.getMoods(isFrench)
                            places = prefs.getPlaces(isFrench)
                            people = prefs.getPeople(isFrench)
                            activities = prefs.getActivities(isFrench)
                            showPrivacyPolicy = false
                            showInfoGuideDialog = false
                            resumeTourAfterGuide = false
                            pendingTutorialTrigger = false
                            selectedTab = MoodTrackTab.ENTRY
                            tutorialStep = 0
                            snackbarHostState.showSnackbar(resetMsg)
                        }
                    },
                    onShowMessage = { msg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                    onReplayTutorial = {
                        showPrivacyPolicy = false
                        showInfoGuideDialog = false
                        resumeTourAfterGuide = false
                        pendingTutorialTrigger = false
                        selectedTab = MoodTrackTab.ENTRY
                        tutorialStep = 0
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        val activeStep = tutorialStep
        if (activeStep != null && selectedTab == MoodTrackTab.ENTRY && !showPrivacyPolicy && !showInfoGuideDialog) {
            val targetBounds = when (activeStep) {
                0 -> infoPillBounds
                1 -> statsTabBounds
                2 -> historyTabBounds
                else -> settingsTabBounds
            }
            if (targetBounds != null) {
                SpotlightTourOverlay(
                    step = activeStep,
                    totalSteps = 4,
                    targetBounds = targetBounds,
                    onTargetTap = if (activeStep == 0) {
                        {
                            tutorialStep = null
                            resumeTourAfterGuide = true
                            showInfoGuideDialog = true
                        }
                    } else null,
                    onNext = {
                        if (activeStep < 3) {
                            tutorialStep = activeStep + 1
                        } else {
                            finishTutorial()
                        }
                    },
                    onSkip = { finishTutorial() }
                )
            }
        }

        if (showEvolutionFullscreen && selectedTab == MoodTrackTab.STATS) {
            EvolutionFullscreenOverlay(
                entries = localizedEntries,
                moods = moods,
                timeFilter = statsTimeFilter,
                onTimeFilterChange = { statsTimeFilter = it },
                customStartDate = statsCustomStartDate,
                onCustomStartDateChange = { statsCustomStartDate = it },
                customEndDate = statsCustomEndDate,
                onCustomEndDateChange = { statsCustomEndDate = it },
                chartGrouping = statsChartGrouping,
                onChartGroupingChange = { statsChartGrouping = it },
                onDismiss = { showEvolutionFullscreen = false }
            )
        }
    }
}

private fun computeStreakSummary(entries: List<MoodEntry>, zone: ZoneId): StreakSummary {
    val uniqueDays = entries.mapNotNull { entry ->
        runCatching { Instant.parse(entry.date).atZone(zone).toLocalDate() }.getOrNull()
    }.toHashSet()
    if (uniqueDays.isEmpty()) {
        return StreakSummary(0, 0, 0, false)
    }
    val today = LocalDate.now(zone)
    val yesterday = today.minusDays(1)
    val loggedToday = uniqueDays.contains(today)
    var current = 0
    if (loggedToday || uniqueDays.contains(yesterday)) {
        var cursor = if (loggedToday) today else yesterday
        while (uniqueDays.contains(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }
    }
    val sortedDays = uniqueDays.sorted()
    var best = 0
    var run = 0
    for (i in sortedDays.indices) {
        run = if (i == 0 || ChronoUnit.DAYS.between(sortedDays[i - 1], sortedDays[i]) == 1L) {
            if (i == 0) 1 else run + 1
        } else {
            1
        }
        if (run > best) best = run
    }
    return StreakSummary(
        currentStreak = current,
        bestStreak = best,
        totalDays = uniqueDays.size,
        loggedToday = loggedToday
    )
}
