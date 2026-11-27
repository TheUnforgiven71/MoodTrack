package com.moodtrack.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.MoodTrackApp
import com.moodtrack.app.R
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.MoodTrackDefaults
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.notifications.NotificationScheduler
import com.moodtrack.app.ui.screens.DashboardScreen
import com.moodtrack.app.ui.screens.EntryScreen
import com.moodtrack.app.ui.screens.HistoryScreen
import com.moodtrack.app.ui.screens.PrivacyPolicyScreen
import com.moodtrack.app.ui.screens.SettingsScreen
import kotlinx.coroutines.launch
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
    languageMode: String,
    onLanguageModeChange: (String) -> Unit,
    onResetPreferences: () -> Unit,
    initialTab: MoodTrackTab = MoodTrackTab.ENTRY,
    tabRequestKey: Int = 0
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

    var moods by remember { mutableStateOf(prefs.getMoods(isFrench)) }
    var places by remember { mutableStateOf(prefs.getPlaces(isFrench)) }
    var people by remember { mutableStateOf(prefs.getPeople(isFrench)) }
    var activities by remember { mutableStateOf(prefs.getActivities(isFrench)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    suspend fun syncStreakRiskAlarm() {
        val latestMillis = dao.getAllEntryDatesDesc()
            .mapNotNull { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            .maxOrNull() ?: 0L
        prefs.lastEntryMillis = latestMillis
        NotificationScheduler.scheduleStreakRiskReminder(context, latestMillis)
    }

    LaunchedEffect(Unit) {
        prefs.migrateActivitiesIfNeeded(isFrench)
        activities = prefs.getActivities(isFrench)
        dao.migrateLegacyChoresActivity(if (isFrench) "Tâches" else "Tasks")
        syncStreakRiskAlarm()
    }

    LaunchedEffect(isFrench) {
        moods = prefs.getMoods(isFrench)
        places = prefs.getPlaces(isFrench)
        people = prefs.getPeople(isFrench)
        activities = prefs.getActivities(isFrench)
    }

    var selectedTab by remember { mutableStateOf(initialTab) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    LaunchedEffect(initialTab, tabRequestKey) {
        if (tabRequestKey > 0) {
            selectedTab = initialTab
            showPrivacyPolicy = false
        }
    }

    BackHandler(enabled = selectedTab == MoodTrackTab.SETTINGS && showPrivacyPolicy) {
        showPrivacyPolicy = false
    }

    val savedMsg = stringResource(R.string.toast_saved)
    val importedMsg = stringResource(R.string.toast_imported)
    val resetMsg = stringResource(R.string.toast_reset)

    val zone = remember { ZoneId.systemDefault() }
    val (currentStreak, maxStreak) = remember(entries, zone) {
        val uniqueDays = entries.mapNotNull { entry ->
            runCatching { Instant.parse(entry.date).atZone(zone).toLocalDate() }.getOrNull()
        }.distinct().sorted()
        if (uniqueDays.isEmpty()) {
            0 to 0
        } else {
            var best = 1
            var temp = 1
            for (i in 1 until uniqueDays.size) {
                val diff = ChronoUnit.DAYS.between(uniqueDays[i - 1], uniqueDays[i])
                temp = if (diff == 1L) temp + 1 else 1
                if (temp > best) best = temp
            }
            val today = LocalDate.now(zone)
            val yesterday = today.minusDays(1)
            var current = 0
            if (uniqueDays.contains(today) || uniqueDays.contains(yesterday)) {
                var cursor = if (uniqueDays.contains(today)) today else yesterday
                while (uniqueDays.contains(cursor)) {
                    current++
                    cursor = cursor.minusDays(1)
                }
            }
            current to best
        }
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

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
                        Image(
                            painter = painterResource(id = R.drawable.app_icon),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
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
                    if (selectedTab == MoodTrackTab.STATS) {
                        val unit = if (isFrench) "j" else "d"
                        val badgeText = when {
                            screenWidthDp >= 520 ->
                                "$currentStreak ${stringResource(R.string.days_in_a_row)} · ${stringResource(R.string.record_label, maxStreak)}"
                            screenWidthDp >= 380 ->
                                "$currentStreak$unit · ${if (isFrench) "Rec" else "Best"} $maxStreak"
                            else -> "$currentStreak$unit"
                        }
                        Surface(
                            modifier = Modifier.padding(end = 12.dp),
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "🔥", fontSize = 12.sp)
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
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == MoodTrackTab.ENTRY,
                    onClick = {
                        selectedTab = MoodTrackTab.ENTRY
                        showPrivacyPolicy = false
                    },
                    icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_entry)) }
                )
                NavigationBarItem(
                    selected = selectedTab == MoodTrackTab.STATS,
                    onClick = {
                        selectedTab = MoodTrackTab.STATS
                        showPrivacyPolicy = false
                    },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_stats)) }
                )
                NavigationBarItem(
                    selected = selectedTab == MoodTrackTab.HISTORY,
                    onClick = {
                        selectedTab = MoodTrackTab.HISTORY
                        showPrivacyPolicy = false
                    },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_history)) }
                )
                NavigationBarItem(
                    selected = selectedTab == MoodTrackTab.SETTINGS,
                    onClick = {
                        selectedTab = MoodTrackTab.SETTINGS
                        showPrivacyPolicy = false
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings)) }
                )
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
                        dao.insertEntry(entry)
                        syncStreakRiskAlarm()
                        selectedTab = MoodTrackTab.STATS
                        snackbarHostState.showSnackbar(savedMsg)
                    }
                }
            )
            MoodTrackTab.STATS -> DashboardScreen(
                entries = localizedEntries,
                moods = moods,
                modifier = Modifier.padding(innerPadding)
            )
            MoodTrackTab.HISTORY -> HistoryScreen(
                entries = localizedEntries,
                moods = moods,
                places = places,
                peopleOptions = people,
                activities = activities,
                onDeleteEntry = { entry ->
                    coroutineScope.launch {
                        dao.deleteEntry(entry)
                        syncStreakRiskAlarm()
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
            MoodTrackTab.SETTINGS -> if (showPrivacyPolicy) {
                PrivacyPolicyScreen(
                    onBack = { showPrivacyPolicy = false },
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                SettingsScreen(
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
                languageMode = languageMode,
                onLanguageModeChange = onLanguageModeChange,
                onImportBackup = { payload ->
                    coroutineScope.launch {
                        if (payload.entries.isNotEmpty()) {
                            val normalizedEntries = payload.entries.map {
                                MoodTrackDefaults.localizeEntry(it, isFrench)
                            }
                            dao.insertAll(normalizedEntries)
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
                        syncStreakRiskAlarm()
                        snackbarHostState.showSnackbar(importedMsg)
                    }
                },
                onResetAll = {
                    coroutineScope.launch {
                        dao.clearAll()
                        onResetPreferences()
                        syncStreakRiskAlarm()
                        moods = prefs.getMoods(isFrench)
                        places = prefs.getPlaces(isFrench)
                        people = prefs.getPeople(isFrench)
                        activities = prefs.getActivities(isFrench)
                        snackbarHostState.showSnackbar(resetMsg)
                    }
                },
                    onShowMessage = { msg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
