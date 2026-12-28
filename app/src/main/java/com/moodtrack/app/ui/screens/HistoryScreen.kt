package com.moodtrack.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.ui.components.history.EditMoodEntryDialog
import com.moodtrack.app.ui.components.history.EntryTrendDirection
import com.moodtrack.app.ui.components.history.HistoryEntryCard
import com.moodtrack.app.ui.components.resolveTagIcon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HistoryFilterRequest(
    val id: Long = System.nanoTime(),
    val date: LocalDate? = null,
    val place: String = "",
    val searchQuery: String = ""
)

private enum class HistoryGrouping {
    DAY, MONTH, ALL
}

private enum class MoodRangeFilter {
    ALL, TOP, POSITIVE, NEUTRAL, DIFFICULT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    places: List<CustomTagItem>,
    peopleOptions: List<CustomTagItem>,
    activities: List<CustomTagItem>,
    onUpdateEntry: (MoodEntry) -> Unit,
    onDeleteEntry: (MoodEntry) -> Unit,
    filterRequest: HistoryFilterRequest? = null,
    onFilterRequestConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var grouping by rememberSaveable { mutableStateOf(HistoryGrouping.DAY) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var moodFilter by rememberSaveable { mutableStateOf(MoodRangeFilter.ALL) }
    var placeFilter by rememberSaveable { mutableStateOf("") }
    var peopleFilter by rememberSaveable { mutableStateOf("") }
    var activityFilter by rememberSaveable { mutableStateOf("") }
    var dateFilterIso by rememberSaveable { mutableStateOf<String?>(null) }
    var editingEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteEntryId by rememberSaveable { mutableStateOf<Long?>(null) }

    val activeDateFilter = remember(dateFilterIso) {
        dateFilterIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }

    LaunchedEffect(filterRequest?.id) {
        if (filterRequest != null) {
            searchQuery = filterRequest.searchQuery
            placeFilter = filterRequest.place
            peopleFilter = ""
            activityFilter = ""
            moodFilter = MoodRangeFilter.ALL
            dateFilterIso = filterRequest.date?.toString()
            grouping = if (filterRequest.date != null) HistoryGrouping.ALL else HistoryGrouping.DAY
            onFilterRequestConsumed()
        }
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()
    }
    val zone = remember { ZoneId.systemDefault() }

    val cardDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", locale)
    }
    val dayGroupFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)
    }
    val monthGroupFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    }
    val activeDateChipFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE d MMM yyyy", locale)
    }

    val entryMillisMap = remember(entries) {
        entries.associate { entry ->
            val ms = runCatching { Instant.parse(entry.date).toEpochMilli() }.getOrDefault(entry.id)
            entry.id to ms
        }
    }

    val moodByScore = remember(moods) { moods.associateBy { it.score } }
    val placeIconByLabel = remember(places) {
        places.associate { it.label to resolveTagIcon(it.icon) }
    }
    val peopleIconByLabel = remember(peopleOptions) {
        peopleOptions.associate { it.label to resolveTagIcon(it.icon) }
    }
    val activityIconByLabel = remember(activities) {
        activities.associate { it.label to resolveTagIcon(it.icon) }
    }

    // Always compute trend arrows against the full chronological history
    val entryTrends = remember(entries, entryMillisMap) {
        val chronoAsc = entries.sortedWith(
            compareBy<MoodEntry> { entryMillisMap[it.id] ?: it.id }
                .thenBy { it.id }
        )
        val map = mutableMapOf<Long, EntryTrendDirection>()
        for (idx in 1 until chronoAsc.size) {
            val diff = chronoAsc[idx].score - chronoAsc[idx - 1].score
            map[chronoAsc[idx].id] = when {
                diff >= 2 -> EntryTrendDirection.UP
                diff <= -2 -> EntryTrendDirection.DOWN
                else -> EntryTrendDirection.STABLE
            }
        }
        map
    }

    val availablePlaces = remember(entries) {
        entries.mapNotNull { it.place.takeIf(String::isNotBlank) }.distinct().sorted()
    }
    val availablePeople = remember(entries) {
        entries.mapNotNull { it.people.takeIf(String::isNotBlank) }.distinct().sorted()
    }
    val availableActivities = remember(entries) {
        entries.mapNotNull { it.activity.takeIf(String::isNotBlank) }.distinct().sorted()
    }

    val activeFilterCount = (if (moodFilter != MoodRangeFilter.ALL) 1 else 0) +
        (if (placeFilter.isNotBlank()) 1 else 0) +
        (if (peopleFilter.isNotBlank()) 1 else 0) +
        (if (activityFilter.isNotBlank()) 1 else 0) +
        (if (activeDateFilter != null) 1 else 0)
    val hasActiveQueryOrFilter = searchQuery.isNotBlank() || activeFilterCount > 0

    val filteredEntries = remember(
        entries,
        searchQuery,
        moodFilter,
        placeFilter,
        peopleFilter,
        activityFilter,
        activeDateFilter,
        moodByScore,
        zone
    ) {
        val q = searchQuery.trim().lowercase(locale)
        entries.filter { entry ->
            if (activeDateFilter != null) {
                val entryDate = runCatching {
                    Instant.ofEpochMilli(entryMillisMap[entry.id] ?: entry.id).atZone(zone).toLocalDate()
                }.getOrNull()
                if (entryDate != activeDateFilter) return@filter false
            }
            val moodOk = when (moodFilter) {
                MoodRangeFilter.ALL -> true
                MoodRangeFilter.TOP -> entry.score >= 8
                MoodRangeFilter.POSITIVE -> entry.score in 6..7
                MoodRangeFilter.NEUTRAL -> entry.score in 4..5
                MoodRangeFilter.DIFFICULT -> entry.score <= 3
            }
            if (!moodOk) return@filter false
            if (placeFilter.isNotBlank() && entry.place != placeFilter) return@filter false
            if (peopleFilter.isNotBlank() && entry.people != peopleFilter) return@filter false
            if (activityFilter.isNotBlank() && entry.activity != activityFilter) return@filter false
            if (q.isEmpty()) return@filter true

            val moodLabel = moodByScore[entry.score]?.label.orEmpty()
            entry.note.lowercase(locale).contains(q) ||
                entry.place.lowercase(locale).contains(q) ||
                entry.people.lowercase(locale).contains(q) ||
                entry.activity.lowercase(locale).contains(q) ||
                moodLabel.lowercase(locale).contains(q) ||
                "${entry.score}/10".contains(q) ||
                entry.score.toString() == q
        }
    }

    val sortedEntries = remember(filteredEntries, entryMillisMap) {
        filteredEntries.sortedWith(
            compareByDescending<MoodEntry> { entryMillisMap[it.id] ?: it.id }
                .thenByDescending { it.id }
        )
    }

    val groupedEntries: Map<String, List<MoodEntry>> = remember(sortedEntries, entryMillisMap, grouping, locale) {
        if (grouping == HistoryGrouping.ALL) {
            emptyMap()
        } else {
            val result = linkedMapOf<String, MutableList<MoodEntry>>()
            sortedEntries.forEach { entry ->
                val ms = entryMillisMap[entry.id] ?: entry.id
                val zdt = Instant.ofEpochMilli(ms).atZone(zone)
                val key = if (grouping == HistoryGrouping.DAY) {
                    zdt.format(dayGroupFormatter).replaceFirstChar { it.titlecase(locale) }
                } else {
                    zdt.format(monthGroupFormatter).replaceFirstChar { it.titlecase(locale) }
                }
                result.getOrPut(key) { mutableListOf() }.add(entry)
            }
            result
        }
    }

    val groupAverages: Map<String, String> = remember(groupedEntries) {
        groupedEntries.mapValues { (_, list) ->
            String.format(Locale.US, "%.1f", list.map { it.score }.average())
        }
    }

    fun clearAllFilters() {
        searchQuery = ""
        moodFilter = MoodRangeFilter.ALL
        placeFilter = ""
        peopleFilter = ""
        activityFilter = ""
        dateFilterIso = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (hasActiveQueryOrFilter) {
                            stringResource(R.string.history_count_filtered, filteredEntries.size, entries.size)
                        } else {
                            stringResource(R.string.entries_count, entries.size)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (hasActiveQueryOrFilter) {
                TextButton(
                    onClick = { clearAllFilters() },
                    modifier = Modifier.testTag("history_clear_filters_button")
                ) {
                    Text(
                        text = stringResource(R.string.history_filters_clear),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (entries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.history_search_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("history_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.history_clear_search),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = grouping == HistoryGrouping.DAY,
                onClick = { grouping = HistoryGrouping.DAY },
                label = { Text(stringResource(R.string.hist_group_day), fontSize = 12.sp) },
                modifier = Modifier.testTag("history_group_day_chip")
            )
            FilterChip(
                selected = grouping == HistoryGrouping.MONTH,
                onClick = { grouping = HistoryGrouping.MONTH },
                label = { Text(stringResource(R.string.hist_group_month), fontSize = 12.sp) },
                modifier = Modifier.testTag("history_group_month_chip")
            )
            FilterChip(
                selected = grouping == HistoryGrouping.ALL,
                onClick = { grouping = HistoryGrouping.ALL },
                label = { Text(stringResource(R.string.hist_group_all), fontSize = 12.sp) },
                modifier = Modifier.testTag("history_group_all_chip")
            )

            if (entries.isNotEmpty()) {
                FilterChip(
                    selected = showFilters || activeFilterCount > 0,
                    onClick = { showFilters = !showFilters },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        val base = stringResource(R.string.history_filters)
                        Text(
                            text = if (activeFilterCount > 0) "$base ($activeFilterCount)" else base,
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier.testTag("history_filters_toggle_chip")
                )
            }
        }

        if (activeDateFilter != null) {
            val formattedActiveDate = remember(activeDateFilter, activeDateChipFormatter, locale) {
                activeDateFilter.format(activeDateChipFormatter)
                    .replaceFirstChar { it.titlecase(locale) }
            }
            Spacer(modifier = Modifier.height(6.dp))
            FilterChip(
                selected = true,
                onClick = { dateFilterIso = null },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.history_filter_date_clear),
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text(formattedActiveDate, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("history_active_date_chip")
            )
        }

        AnimatedVisibility(visible = showFilters && entries.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.history_filter_mood),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            MoodRangeFilter.ALL to R.string.history_filter_all,
                            MoodRangeFilter.TOP to R.string.dist_top,
                            MoodRangeFilter.POSITIVE to R.string.dist_pos,
                            MoodRangeFilter.NEUTRAL to R.string.dist_neu,
                            MoodRangeFilter.DIFFICULT to R.string.dist_diff
                        ).forEach { (range, labelRes) ->
                            FilterChip(
                                selected = moodFilter == range,
                                onClick = { moodFilter = range },
                                label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (availablePlaces.isNotEmpty()) {
                        FilterTagRow(
                            title = stringResource(R.string.history_filter_place),
                            options = availablePlaces,
                            selected = placeFilter,
                            onSelect = { placeFilter = if (placeFilter == it) "" else it }
                        )
                    }
                    if (availablePeople.isNotEmpty()) {
                        FilterTagRow(
                            title = stringResource(R.string.history_filter_people),
                            options = availablePeople,
                            selected = peopleFilter,
                            onSelect = { peopleFilter = if (peopleFilter == it) "" else it }
                        )
                    }
                    if (availableActivities.isNotEmpty()) {
                        FilterTagRow(
                            title = stringResource(R.string.history_filter_activity),
                            options = availableActivities,
                            selected = activityFilter,
                            onSelect = { activityFilter = if (activityFilter == it) "" else it }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = stringResource(R.string.no_data),
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (filteredEntries.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_no_results_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.history_no_results_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { clearAllFilters() }) {
                        Text(stringResource(R.string.history_filters_clear))
                    }
                }
            }
        } else if (grouping == HistoryGrouping.ALL) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(sortedEntries, key = { it.id }) { entry ->
                    HistoryEntryCard(
                        entry = entry,
                        eventMillis = entryMillisMap[entry.id] ?: entry.id,
                        trendDirection = entryTrends[entry.id],
                        moodObj = moodByScore[entry.score],
                        placeIcon = placeIconByLabel[entry.place],
                        peopleIcon = peopleIconByLabel[entry.people],
                        activityIcon = activityIconByLabel[entry.activity],
                        dateFormatter = cardDateFormatter,
                        zone = zone,
                        onEdit = { editingEntryId = entry.id },
                        onDelete = { pendingDeleteEntryId = entry.id }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                groupedEntries.forEach { (groupKey, groupList) ->
                    val groupAvg = groupAverages[groupKey] ?: "0.0"
                    item(key = "header_$groupKey") {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = groupKey,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = stringResource(R.string.avg_prefix, groupAvg),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }

                    items(groupList, key = { "${groupKey}_${it.id}" }) { entry ->
                        HistoryEntryCard(
                            entry = entry,
                            eventMillis = entryMillisMap[entry.id] ?: entry.id,
                            trendDirection = entryTrends[entry.id],
                            moodObj = moodByScore[entry.score],
                            placeIcon = placeIconByLabel[entry.place],
                            peopleIcon = peopleIconByLabel[entry.people],
                            activityIcon = activityIconByLabel[entry.activity],
                            dateFormatter = cardDateFormatter,
                            zone = zone,
                            onEdit = { editingEntryId = entry.id },
                            onDelete = { pendingDeleteEntryId = entry.id }
                        )
                    }
                }
            }
        }
    }

    val editingEntry = remember(editingEntryId, entries) {
        editingEntryId?.let { id -> entries.find { it.id == id } }
    }
    if (editingEntry != null) {
        EditMoodEntryDialog(
            entry = editingEntry,
            moods = moods,
            places = places,
            peopleOptions = peopleOptions,
            activities = activities,
            onSave = { updated ->
                onUpdateEntry(updated)
                editingEntryId = null
            },
            onDismiss = { editingEntryId = null }
        )
    }

    val pendingDeleteEntry = remember(pendingDeleteEntryId, entries) {
        pendingDeleteEntryId?.let { id -> entries.find { it.id == id } }
    }
    if (pendingDeleteEntry != null) {
        val moodObj = moodByScore[pendingDeleteEntry.score]
        val eventMillis = entryMillisMap[pendingDeleteEntry.id] ?: pendingDeleteEntry.id
        val formattedDate = Instant.ofEpochMilli(eventMillis).atZone(zone).format(cardDateFormatter)
        AlertDialog(
            onDismissRequest = { pendingDeleteEntryId = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.confirm_delete_body))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = moodObj?.emoji ?: "🙂", fontSize = 18.sp)
                            Text(
                                text = "${pendingDeleteEntry.score}/10",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteEntryId = null
                        onDeleteEntry(pendingDeleteEntry)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_entry_button")
                ) {
                    Text(stringResource(R.string.btn_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteEntryId = null },
                    modifier = Modifier.testTag("cancel_delete_entry_button")
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun FilterTagRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
