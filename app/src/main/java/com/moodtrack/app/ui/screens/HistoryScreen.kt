package com.moodtrack.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.ui.components.resolveTagIcon
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs

private enum class HistoryGrouping {
    ALL, DAY, WEEK
}

private enum class EntryTrendDirection {
    UP, DOWN, STABLE
}

@Composable
fun HistoryScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    places: List<CustomTagItem>,
    peopleOptions: List<CustomTagItem>,
    activities: List<CustomTagItem>,
    onDeleteEntry: (MoodEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var grouping by rememberSaveable { mutableStateOf(HistoryGrouping.ALL) }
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

    val entryMillisMap = remember(entries) {
        entries.associate { entry ->
            val ms = runCatching { Instant.parse(entry.date).toEpochMilli() }.getOrDefault(entry.id)
            entry.id to ms
        }
    }

    val sortedEntries = remember(entries, entryMillisMap) {
        entries.sortedWith(
            compareByDescending<MoodEntry> { entryMillisMap[it.id] ?: it.id }
                .thenByDescending { it.id }
        )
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

    val entryTrends = remember(entries, entryMillisMap) {
        val chronoAsc = entries.sortedWith(
            compareBy<MoodEntry> { entryMillisMap[it.id] ?: it.id }
                .thenBy { it.id }
        )
        val map = mutableMapOf<Long, EntryTrendDirection>()
        for (idx in 1 until chronoAsc.size) {
            val prevScore = chronoAsc[idx - 1].score
            val diff = chronoAsc[idx].score - prevScore
            map[chronoAsc[idx].id] = when {
                diff >= 2 -> EntryTrendDirection.UP
                diff <= -2 -> EntryTrendDirection.DOWN
                else -> EntryTrendDirection.STABLE
            }
        }
        map
    }

    val groupedEntries: Map<String, List<MoodEntry>> = remember(sortedEntries, entryMillisMap, grouping, locale) {
        if (grouping == HistoryGrouping.ALL) {
            emptyMap()
        } else {
            val result = linkedMapOf<String, MutableList<MoodEntry>>()
            val wf = WeekFields.ISO
            sortedEntries.forEach { entry ->
                val ms = entryMillisMap[entry.id] ?: entry.id
                val zdt = Instant.ofEpochMilli(ms).atZone(zone)
                val key = if (grouping == HistoryGrouping.DAY) {
                    zdt.format(dayGroupFormatter).replaceFirstChar { it.titlecase(locale) }
                } else {
                    val week = zdt.get(wf.weekOfWeekBasedYear())
                    val year = zdt.get(wf.weekBasedYear())
                    "W$week $year"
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
                        text = stringResource(R.string.entries_count, entries.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = grouping == HistoryGrouping.ALL,
                onClick = { grouping = HistoryGrouping.ALL },
                label = { Text(stringResource(R.string.hist_group_all), fontSize = 12.sp) }
            )
            FilterChip(
                selected = grouping == HistoryGrouping.DAY,
                onClick = { grouping = HistoryGrouping.DAY },
                label = { Text(stringResource(R.string.hist_group_day), fontSize = 12.sp) }
            )
            FilterChip(
                selected = grouping == HistoryGrouping.WEEK,
                onClick = { grouping = HistoryGrouping.WEEK },
                label = { Text(stringResource(R.string.hist_group_week), fontSize = 12.sp) }
            )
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
        } else if (grouping == HistoryGrouping.ALL) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        onDelete = { onDeleteEntry(entry) }
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                groupedEntries.forEach { (groupKey, groupList) ->
                    val groupAvg = groupAverages[groupKey] ?: "0.0"
                    item(key = "header_$groupKey") {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            onDelete = { onDeleteEntry(entry) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEntryCard(
    entry: MoodEntry,
    eventMillis: Long,
    trendDirection: EntryTrendDirection?,
    moodObj: CustomMoodItem?,
    placeIcon: ImageVector?,
    peopleIcon: ImageVector?,
    activityIcon: ImageVector?,
    dateFormatter: DateTimeFormatter,
    zone: ZoneId,
    onDelete: () -> Unit
) {
    val emoji = moodObj?.emoji ?: "🙂"
    val moodLabel = moodObj?.label ?: "Score: ${entry.score}"
    val isCustomTime = remember(eventMillis, entry.id) {
        abs(eventMillis - entry.id) > 60_000L
    }
    val formattedDate = remember(eventMillis, zone, dateFormatter) {
        Instant.ofEpochMilli(eventMillis).atZone(zone).format(dateFormatter)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.widthIn(min = 52.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                            Text(
                                text = "${entry.score}/10",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (trendDirection != null) {
                        val (trendFg, trendIcon, trendDescRes) = when (trendDirection) {
                            EntryTrendDirection.UP -> Triple(Color(0xFF059669), Icons.Default.ArrowUpward, R.string.trend_up)
                            EntryTrendDirection.DOWN -> Triple(Color(0xFFE11D48), Icons.Default.ArrowDownward, R.string.trend_down)
                            EntryTrendDirection.STABLE -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.AutoMirrored.Filled.ArrowForward, R.string.trend_stable)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.widthIn(min = 52.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = trendIcon,
                                    contentDescription = stringResource(trendDescRes),
                                    tint = trendFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = moodLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isCustomTime) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = stringResource(R.string.past_event),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (entry.place.isNotBlank()) {
                            TagPill(
                                text = entry.place,
                                icon = placeIcon,
                                bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                fg = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (entry.people.isNotBlank()) {
                            TagPill(
                                text = entry.people,
                                icon = peopleIcon,
                                bg = Color(0xFF3B82F6).copy(alpha = 0.16f),
                                fg = Color(0xFF2563EB)
                            )
                        }
                        if (entry.activity.isNotBlank()) {
                            TagPill(
                                text = entry.activity,
                                icon = activityIcon,
                                bg = Color(0xFF10B981).copy(alpha = 0.16f),
                                fg = Color(0xFF059669)
                            )
                        }
                    }

                    if (entry.note.isNotBlank()) {
                        Text(
                            text = "\"${entry.note}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_entry),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    icon: ImageVector?,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
