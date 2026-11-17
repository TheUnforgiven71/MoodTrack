package com.moodtrack.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.MoodEntry
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

private enum class TimeFilter {
    ALL, TODAY, THIS_WEEK, THIS_MONTH, LAST_30, CUSTOM
}

private enum class ChartGrouping {
    LATEST, DAY, WEEK
}

private data class ChartPoint(val label: String, val value: Float)
private data class CorrelationItem(val label: String, val avg: Double, val count: Int)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    modifier: Modifier = Modifier
) {
    var timeFilter by remember { mutableStateOf(TimeFilter.ALL) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var chartGrouping by remember { mutableStateOf(ChartGrouping.DAY) }

    var customStartDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val dateShortFormatter = remember { DateTimeFormatter.ofPattern("dd/MM") }
    val dateTimeShortFormatter = remember { DateTimeFormatter.ofPattern("dd/MM HH:mm") }
    val timeOnlyFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFullFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val zone = remember { ZoneId.systemDefault() }

    val parsedEntries = remember(entries) {
        entries.mapNotNull { entry ->
            runCatching {
                val zdt = Instant.parse(entry.date).atZone(zone)
                entry to zdt
            }.getOrNull()
        }.sortedBy { it.second }
    }

    val filtered = remember(parsedEntries, timeFilter, customStartDate, customEndDate) {
        val today = LocalDate.now(zone)
        when (timeFilter) {
            TimeFilter.ALL -> parsedEntries
            TimeFilter.TODAY -> {
                parsedEntries.filter { it.second.toLocalDate() == today }
            }
            TimeFilter.THIS_WEEK -> {
                val startOfWeek = today.with(DayOfWeek.MONDAY)
                parsedEntries.filter { !it.second.toLocalDate().isBefore(startOfWeek) }
            }
            TimeFilter.THIS_MONTH -> {
                val startOfMonth = today.withDayOfMonth(1)
                parsedEntries.filter { !it.second.toLocalDate().isBefore(startOfMonth) }
            }
            TimeFilter.LAST_30 -> {
                val cutoff = today.minusDays(30)
                parsedEntries.filter { !it.second.toLocalDate().isBefore(cutoff) }
            }
            TimeFilter.CUSTOM -> {
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(customStartDate) && !d.isAfter(customEndDate)
                }
            }
        }
    }

    val activeEntries = remember(filtered) { filtered.map { it.first } }
    val latestRecorded = remember(filtered) { filtered.lastOrNull() }

    // Evolution chart points (Latest individual entries, By Day, or By Week)
    val chartPoints = remember(filtered, chartGrouping) {
        if (filtered.isEmpty()) {
            emptyList()
        } else when (chartGrouping) {
            ChartGrouping.LATEST -> {
                val today = LocalDate.now(zone)
                filtered.takeLast(14).map { (entry, zdt) ->
                    val label = if (zdt.toLocalDate() == today) {
                        zdt.format(timeOnlyFormatter)
                    } else {
                        zdt.format(dateTimeShortFormatter)
                    }
                    ChartPoint(label = label, value = entry.score.toFloat())
                }
            }
            ChartGrouping.DAY -> {
                filtered.groupBy { it.second.toLocalDate() }
                    .toSortedMap()
                    .map { (date, list) ->
                        ChartPoint(
                            label = date.format(dateShortFormatter),
                            value = list.map { it.first.score }.average().toFloat()
                        )
                    }
            }
            ChartGrouping.WEEK -> {
                val wf = WeekFields.ISO
                filtered.groupBy {
                    val d = it.second.toLocalDate()
                    d.get(wf.weekBasedYear()) * 100 + d.get(wf.weekOfWeekBasedYear())
                }.toSortedMap().map { (yw, list) ->
                    val year = yw / 100
                    val week = yw % 100
                    ChartPoint(
                        label = "W$week $year",
                        value = list.map { it.first.score }.average().toFloat()
                    )
                }
            }
        }
    }

    // Overall Average & Top Place
    val avgScore = remember(activeEntries) {
        if (activeEntries.isEmpty()) null else activeEntries.map { it.score }.average()
    }
    val topPlace = remember(activeEntries) {
        activeEntries.mapNotNull { it.place.takeIf(String::isNotBlank) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "-"
    }

    // Streaks (Current & Record across all entries)
    val (currentStreak, maxStreak) = remember(parsedEntries) {
        val uniqueDays = parsedEntries.map { it.second.toLocalDate() }.distinct().sorted()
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

    // Distribution counts
    val (topCount, posCount, neuCount, diffCount) = remember(activeEntries) {
        var top = 0
        var pos = 0
        var neu = 0
        var diff = 0
        activeEntries.forEach { e ->
            when {
                e.score >= 8 -> top++
                e.score >= 6 -> pos++
                e.score >= 4 -> neu++
                else -> diff++
            }
        }
        listOf(top, pos, neu, diff)
    }

    // Weekday averages (Monday=0 .. Sunday=6)
    val weekdayStats = remember(filtered) {
        val sums = IntArray(7)
        val counts = IntArray(7)
        filtered.forEach { (entry, zdt) ->
            val idx = zdt.dayOfWeek.value - 1
            sums[idx] += entry.score
            counts[idx]++
        }
        (0..6).map { idx ->
            val c = counts[idx]
            val avg = if (c > 0) sums[idx].toDouble() / c else null
            avg to c
        }
    }

    fun computeCorrelations(selector: (MoodEntry) -> String): List<CorrelationItem> {
        return activeEntries
            .filter { selector(it).isNotBlank() }
            .groupBy { selector(it) }
            .map { (key, list) ->
                CorrelationItem(key, list.map { it.score }.average(), list.size)
            }
            .sortedByDescending { it.avg }
    }

    val actCorrelations = remember(activeEntries) { computeCorrelations { it.activity } }
    val placeCorrelations = remember(activeEntries) { computeCorrelations { it.place } }
    val peopleCorrelations = remember(activeEntries) { computeCorrelations { it.people } }

    val filterLabel = when (timeFilter) {
        TimeFilter.ALL -> stringResource(R.string.opt_all_time)
        TimeFilter.TODAY -> stringResource(R.string.opt_today)
        TimeFilter.THIS_WEEK -> stringResource(R.string.opt_this_week)
        TimeFilter.THIS_MONTH -> stringResource(R.string.opt_this_month)
        TimeFilter.LAST_30 -> stringResource(R.string.opt_last_30)
        TimeFilter.CUSTOM -> stringResource(R.string.opt_custom_range)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Timeframe Filter Card (All Time, Today, This Week, This Month, Last 30 Days, Custom Range)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.filter_period),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box {
                        OutlinedButton(
                            onClick = { filterMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(filterLabel, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = filterMenuExpanded,
                            onDismissRequest = { filterMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_today)) },
                                onClick = { timeFilter = TimeFilter.TODAY; filterMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_this_week)) },
                                onClick = { timeFilter = TimeFilter.THIS_WEEK; filterMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_this_month)) },
                                onClick = { timeFilter = TimeFilter.THIS_MONTH; filterMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_last_30)) },
                                onClick = { timeFilter = TimeFilter.LAST_30; filterMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_all_time)) },
                                onClick = { timeFilter = TimeFilter.ALL; filterMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opt_custom_range)) },
                                onClick = { timeFilter = TimeFilter.CUSTOM; filterMenuExpanded = false }
                            )
                        }
                    }
                }

                if (timeFilter == TimeFilter.CUSTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showStartPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("${stringResource(R.string.from)} ${customStartDate.format(dateFullFormatter)}", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { showEndPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("${stringResource(R.string.to)} ${customEndDate.format(dateFullFormatter)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 2. Evolution Line Chart Card (Latest / By Day / By Week + Latest Recorded Mood badge)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.chart_evolution),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.score_over_10),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        latestRecorded?.let { (entry, zdt) ->
                            val moodEmoji = moods.find { it.score == entry.score }?.emoji ?: "🙂"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.latest_recorded,
                                        "$moodEmoji ${entry.score}/10 · ${zdt.format(dateTimeShortFormatter)}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = chartGrouping == ChartGrouping.LATEST,
                            onClick = { chartGrouping = ChartGrouping.LATEST },
                            label = { Text(stringResource(R.string.evo_latest), fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = chartGrouping == ChartGrouping.DAY,
                            onClick = { chartGrouping = ChartGrouping.DAY },
                            label = { Text(stringResource(R.string.by_day), fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = chartGrouping == ChartGrouping.WEEK,
                            onClick = { chartGrouping = ChartGrouping.WEEK },
                            label = { Text(stringResource(R.string.by_week), fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (chartPoints.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    EvolutionLineChart(
                        points = chartPoints,
                        lineColor = MaterialTheme.colorScheme.primary,
                        gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val shownLabels = if (chartPoints.size <= 4) chartPoints
                        else listOf(chartPoints.first(), chartPoints[chartPoints.size / 2], chartPoints.last())
                        shownLabels.forEach { pt ->
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Top Metrics Row (Average & Top Location)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.SentimentSatisfiedAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.metric_average),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = avgScore?.let { String.format(Locale.US, "%.1f / 10", it) } ?: "-",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.overall_level),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.14f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.metric_top_place),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = topPlace,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.most_frequent),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Streak & Regularity Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFFF59E0B), Color(0xFFF97316))
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFEF3C7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.streak_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$currentStreak ${stringResource(R.string.days_in_a_row)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.record_label, maxStreak),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFEF3C7)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🔥", fontSize = 24.sp)
                    }
                }
            }
        }

        // 5. Mood Distribution Donut + Breakdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.chart_distribution),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                val distItems = listOf(
                    Triple(stringResource(R.string.dist_top), topCount, Color(0xFF10B981)),
                    Triple(stringResource(R.string.dist_pos), posCount, Color(0xFF3B82F6)),
                    Triple(stringResource(R.string.dist_neu), neuCount, Color(0xFFF59E0B)),
                    Triple(stringResource(R.string.dist_diff), diffCount, Color(0xFFEF4444))
                )
                val totalCount = activeEntries.size.coerceAtLeast(1)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MoodDonutChart(
                        slices = distItems.map { it.second to it.third },
                        emptyColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(110.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        distItems.forEach { (label, count, color) ->
                            val pct = if (activeEntries.isEmpty()) 0 else (count * 100 / totalCount)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(label, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        "${count}x (${pct}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { if (activeEntries.isEmpty()) 0f else count.toFloat() / totalCount },
                                    color = color,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Weekday Analysis (Monday..Sunday)
        val weekdayLabels = listOf(
            stringResource(R.string.weekday_mon),
            stringResource(R.string.weekday_tue),
            stringResource(R.string.weekday_wed),
            stringResource(R.string.weekday_thu),
            stringResource(R.string.weekday_fri),
            stringResource(R.string.weekday_sat),
            stringResource(R.string.weekday_sun)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.weekday_analysis),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                weekdayLabels.forEachIndexed { idx, dayName ->
                    val (avg, count) = weekdayStats[idx]
                    val barColor = when {
                        avg == null -> MaterialTheme.colorScheme.surfaceVariant
                        avg >= 7.5 -> Color(0xFF10B981)
                        avg >= 5.5 -> MaterialTheme.colorScheme.primary
                        else -> Color(0xFFF59E0B)
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dayName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = avg?.let { String.format(Locale.US, "%.1f/10 (%dx)", it, count) }
                                    ?: stringResource(R.string.no_data),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ((avg ?: 0.0) / 10.0).toFloat().coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }

        // 7. Correlations & Insights (Activity, Location, Companion)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Psychology,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.correlations_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = avgScore?.let {
                            "${stringResource(R.string.metric_average)}: ${String.format(Locale.US, "%.1f", it)}/10"
                        } ?: stringResource(R.string.no_data),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                CorrelationSection(
                    title = stringResource(R.string.avg_by_activity),
                    items = actCorrelations,
                    barColor = MaterialTheme.colorScheme.primary
                )
                CorrelationSection(
                    title = stringResource(R.string.avg_by_place),
                    items = placeCorrelations,
                    barColor = Color(0xFF3B82F6)
                )
                CorrelationSection(
                    title = stringResource(R.string.avg_by_people),
                    items = peopleCorrelations,
                    barColor = Color(0xFF10B981)
                )
            }
        }
    }

    if (showStartPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = customStartDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        customStartDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showStartPicker = false
                }) { Text(stringResource(R.string.btn_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = customEndDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        customEndDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showEndPicker = false
                }) { Text(stringResource(R.string.btn_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun EvolutionLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 12f
        val chartW = (w - pad * 2).coerceAtLeast(1f)
        val chartH = (h - pad * 2).coerceAtLeast(1f)

        for (step in 0..4) {
            val y = pad + chartH * (step / 4f)
            drawLine(
                color = gridColor,
                start = Offset(pad, y),
                end = Offset(w - pad, y),
                strokeWidth = 1.5f
            )
        }

        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) w / 2f else pad + (idx.toFloat() / (points.size - 1)) * chartW
            val y = pad + (1f - (pt.value / 10f).coerceIn(0f, 1f)) * chartH
            Offset(x, y)
        }

        if (coords.size >= 2) {
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h - pad)
                lineTo(coords.first().x, h - pad)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                    startY = pad,
                    endY = h - pad
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        coords.forEach { pt ->
            drawCircle(color = Color.White, radius = 8f, center = pt)
            drawCircle(color = lineColor, radius = 5f, center = pt)
        }
    }
}

@Composable
private fun MoodDonutChart(
    slices: List<Pair<Int, Color>>,
    emptyColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val total = slices.sumOf { it.first }
        val strokeWidth = 28f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        if (total == 0) {
            drawArc(
                color = emptyColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
        } else {
            var startAngle = -90f
            slices.forEach { (count, color) ->
                if (count > 0) {
                    val sweep = (count.toFloat() / total) * 360f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
    }
}

@Composable
private fun CorrelationSection(
    title: String,
    items: List<CorrelationItem>,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.no_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            items.forEach { item ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.label, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = String.format(Locale.US, "%.1f/10 (%dx)", item.avg, item.count),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = barColor
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { (item.avg / 10.0).toFloat().coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
