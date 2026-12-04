package com.moodtrack.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.ContextAndNoteAnalysis
import com.moodtrack.app.data.ContextComboStat
import com.moodtrack.app.data.ContextComparison
import com.moodtrack.app.data.ContextCorrelationEngine
import com.moodtrack.app.data.ContextTone
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.DayPrediction
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.MoodPredictionAnalysis
import com.moodtrack.app.data.MoodPredictionEngine
import com.moodtrack.app.data.MoodSummaryGenerator
import com.moodtrack.app.data.MoodSummaryTone
import com.moodtrack.app.data.PredictionConfidence
import com.moodtrack.app.data.TagCorrelationStat
import com.moodtrack.app.ui.components.MoodCalendarCard
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private enum class TimeFilter {
    ALL, TODAY, THIS_WEEK, THIS_MONTH, LAST_30, CUSTOM
}

private enum class ChartGrouping {
    LATEST, DAY, WEEK
}

private enum class SpiderDimension {
    WEEKDAYS, ACTIVITY, PLACE, PEOPLE
}

private enum class StatsDetailTab {
    RADAR, BARS, CORRELATIONS, CALENDAR, PREDICTIONS
}

private data class ChartPoint(val label: String, val value: Float)
private data class CorrelationItem(val label: String, val avg: Double, val count: Int)
private data class HourlyBucket(val hour: Int, val count: Int, val avgScore: Double?)
private data class SpiderAxis(
    val label: String,
    val shortLabel: String,
    val avg: Double,
    val count: Int,
    val hasData: Boolean
)

private val HEAT_STOPS = listOf(
    Color(0xFFDDD6FE),
    Color(0xFFA78BFA),
    Color(0xFF7C3AED),
    Color(0xFF5B21B6)
)

private val SCORE_LEGEND_ITEMS = listOf(
    "8–10" to Color(0xFF10B981),
    "6–7" to Color(0xFF3B82F6),
    "4–5" to Color(0xFFF59E0B),
    "1–3" to Color(0xFFEF4444)
)

private val EVOLUTION_Y_TICKS = listOf(10, 8, 6, 4, 2, 0)
private val SPIDER_LEVELS = listOf(2, 4, 6, 8, 10)
private val SPIDER_SCALE_MARKERS = listOf(2, 6, 10)

private fun computeCorrelations(
    entries: List<MoodEntry>,
    selector: (MoodEntry) -> String
): List<CorrelationItem> {
    return entries
        .filter { selector(it).isNotBlank() }
        .groupBy { selector(it) }
        .map { (key, list) ->
            CorrelationItem(key, list.map { it.score }.average(), list.size)
        }
        .sortedByDescending { it.avg }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    modifier: Modifier = Modifier
) {
    var timeFilter by rememberSaveable { mutableStateOf(TimeFilter.ALL) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var chartGrouping by rememberSaveable { mutableStateOf(ChartGrouping.LATEST) }
    var statsDetailTab by rememberSaveable { mutableStateOf(StatsDetailTab.RADAR) }
    var weightedMode by rememberSaveable { mutableStateOf(false) }
    var showWeightingInfo by rememberSaveable { mutableStateOf(false) }

    val localDateSaver = remember {
        Saver<LocalDate, String>(save = { it.toString() }, restore = { LocalDate.parse(it) })
    }
    var customStartDate by rememberSaveable(stateSaver = localDateSaver) {
        mutableStateOf(LocalDate.now().minusDays(30))
    }
    var customEndDate by rememberSaveable(stateSaver = localDateSaver) {
        mutableStateOf(LocalDate.now())
    }
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }

    val dateShortFormatter = remember { DateTimeFormatter.ofPattern("dd/MM") }
    val dateTimeShortFormatter = remember { DateTimeFormatter.ofPattern("dd/MM HH:mm") }
    val timeOnlyFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFullFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val zone = remember { ZoneId.systemDefault() }

    val parsedEntries = remember(entries, zone) {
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
    val moodEmojiByScore = remember(moods) { moods.associate { it.score to it.emoji } }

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

    // Hourly 24h distribution for circular activity heat map
    val hourlyBuckets = remember(filtered) {
        val sums = IntArray(24)
        val counts = IntArray(24)
        filtered.forEach { (entry, zdt) ->
            val h = zdt.hour.coerceIn(0, 23)
            sums[h] += entry.score
            counts[h]++
        }
        (0..23).map { h ->
            val c = counts[h]
            HourlyBucket(
                hour = h,
                count = c,
                avgScore = if (c > 0) sums[h].toDouble() / c else null
            )
        }
    }

    val filterLabel = when (timeFilter) {
        TimeFilter.ALL -> stringResource(R.string.opt_all_time)
        TimeFilter.TODAY -> stringResource(R.string.opt_today)
        TimeFilter.THIS_WEEK -> stringResource(R.string.opt_this_week)
        TimeFilter.THIS_MONTH -> stringResource(R.string.opt_this_month)
        TimeFilter.LAST_30 -> stringResource(R.string.opt_last_30)
        TimeFilter.CUSTOM -> stringResource(R.string.opt_custom_range)
    }

    val isFrenchSummary = stringResource(R.string.summary_locale) == "fr"
    var selectedContrastKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showAllCombos by rememberSaveable { mutableStateOf(false) }

    val summary7d = remember(entries, isFrenchSummary, zone) {
        MoodSummaryGenerator.generate7DaySummary(
            entries = entries,
            isFrench = isFrenchSummary,
            zone = zone
        )
    }

    val (summaryBg, summaryBorder, summaryAccent) = when (summary7d.tone) {
        MoodSummaryTone.POSITIVE -> Triple(
            Color(0xFF10B981).copy(alpha = 0.11f),
            Color(0xFF10B981).copy(alpha = 0.30f),
            Color(0xFF059669)
        )
        MoodSummaryTone.BALANCED -> Triple(
            Color(0xFF3B82F6).copy(alpha = 0.11f),
            Color(0xFF3B82F6).copy(alpha = 0.28f),
            Color(0xFF2563EB)
        )
        MoodSummaryTone.CHALLENGING -> Triple(
            Color(0xFFF59E0B).copy(alpha = 0.13f),
            Color(0xFFF59E0B).copy(alpha = 0.32f),
            Color(0xFFD97706)
        )
        MoodSummaryTone.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.primary
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Compact 7-Day Offline Pattern Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = summaryBg),
            border = BorderStroke(1.dp, summaryBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = summaryAccent.copy(alpha = 0.16f),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = summaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.summary_7d_title).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = summaryAccent
                    )
                    Text(
                        text = summary7d.sentence,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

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
                            val moodEmoji = moodEmojiByScore[entry.score] ?: "🙂"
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
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val shownLabels = remember(chartPoints) {
                            if (chartPoints.size <= 4) chartPoints
                            else listOf(chartPoints.first(), chartPoints[chartPoints.size / 2], chartPoints.last())
                        }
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

        // 4.5 Sub-navigation Tabs (2x2 grid): Radar & Activity, Bar Charts, Calendar, Predictions
        val monLabel = stringResource(R.string.weekday_mon)
        val tueLabel = stringResource(R.string.weekday_tue)
        val wedLabel = stringResource(R.string.weekday_wed)
        val thuLabel = stringResource(R.string.weekday_thu)
        val friLabel = stringResource(R.string.weekday_fri)
        val satLabel = stringResource(R.string.weekday_sat)
        val sunLabel = stringResource(R.string.weekday_sun)
        val weekdayLabels = remember(monLabel, tueLabel, wedLabel, thuLabel, friLabel, satLabel, sunLabel) {
            listOf(monLabel, tueLabel, wedLabel, thuLabel, friLabel, satLabel, sunLabel)
        }

        val radarTabLabel = stringResource(R.string.stats_tab_radar)
        val barsTabLabel = stringResource(R.string.stats_tab_bars)
        val calendarTabLabel = stringResource(R.string.stats_tab_calendar)
        val predictionsTabLabel = stringResource(R.string.stats_tab_predictions)
        val statsTabs = remember(radarTabLabel, barsTabLabel, calendarTabLabel, predictionsTabLabel) {
            listOf(
                Triple(StatsDetailTab.RADAR, Icons.Default.TrackChanges, radarTabLabel),
                Triple(StatsDetailTab.BARS, Icons.Default.BarChart, barsTabLabel),
                Triple(StatsDetailTab.CALENDAR, Icons.Default.CalendarMonth, calendarTabLabel),
                Triple(StatsDetailTab.PREDICTIONS, Icons.Default.TrendingDown, predictionsTabLabel)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statsTabs.chunked(2).forEach { rowTabs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowTabs.forEach { (tab, icon, label) ->
                            val isSelected = statsDetailTab == tab
                            Surface(
                                onClick = { statsDetailTab = tab },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                val isCorr = statsDetailTab == StatsDetailTab.CORRELATIONS
                Surface(
                    onClick = { statsDetailTab = StatsDetailTab.CORRELATIONS },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCorr) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = if (isCorr) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.correlations_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isCorr) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCorr) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (statsDetailTab) {
            StatsDetailTab.RADAR -> {
                // Tab 1 (Default): Mood Balance Spider / Radar Diagram + Daily Activity Heat Map
                val actCorrelations = remember(activeEntries) { computeCorrelations(activeEntries) { it.activity } }
                val placeCorrelations = remember(activeEntries) { computeCorrelations(activeEntries) { it.place } }
                val peopleCorrelations = remember(activeEntries) { computeCorrelations(activeEntries) { it.people } }

                MoodSpiderCard(
                    weekdayLabels = weekdayLabels,
                    weekdayStats = weekdayStats,
                    actCorrelations = actCorrelations,
                    placeCorrelations = placeCorrelations,
                    peopleCorrelations = peopleCorrelations,
                    hasEntries = filtered.isNotEmpty()
                )

                DailyActivityHeatmapCard(
                    buckets = hourlyBuckets,
                    hasEntries = filtered.isNotEmpty()
                )
            }
            StatsDetailTab.BARS -> {
                // Tab 2: Bar Charts (Distribution, Weekday Analysis, Correlations)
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

                    val distTopLabel = stringResource(R.string.dist_top)
                    val distPosLabel = stringResource(R.string.dist_pos)
                    val distNeuLabel = stringResource(R.string.dist_neu)
                    val distDiffLabel = stringResource(R.string.dist_diff)
                    val distItems = remember(
                        distTopLabel,
                        distPosLabel,
                        distNeuLabel,
                        distDiffLabel,
                        topCount,
                        posCount,
                        neuCount,
                        diffCount
                    ) {
                        listOf(
                            Triple(distTopLabel, topCount, Color(0xFF10B981)),
                            Triple(distPosLabel, posCount, Color(0xFF3B82F6)),
                            Triple(distNeuLabel, neuCount, Color(0xFFF59E0B)),
                            Triple(distDiffLabel, diffCount, Color(0xFFEF4444))
                        )
                    }
                    val donutSlices = remember(distItems) { distItems.map { it.second to it.third } }
                    val totalCount = activeEntries.size.coerceAtLeast(1)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MoodDonutChart(
                            slices = donutSlices,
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
            }
            StatsDetailTab.CORRELATIONS -> {
                // Tab 3: Correlations & Insights (Activity, Location, Companion, Combined Contexts & Notes)
                val contextAnalysis = remember(activeEntries, isFrenchSummary, weightedMode) {
                    ContextCorrelationEngine.analyze(activeEntries, isFrenchSummary, weighted = weightedMode)
                }
                val weightedActCorrelations = remember(activeEntries, weightedMode) {
                    ContextCorrelationEngine.computeTagCorrelations(activeEntries, weightedMode) { it.activity }
                }
                val weightedPlaceCorrelations = remember(activeEntries, weightedMode) {
                    ContextCorrelationEngine.computeTagCorrelations(activeEntries, weightedMode) { it.place }
                }
                val weightedPeopleCorrelations = remember(activeEntries, weightedMode) {
                    ContextCorrelationEngine.computeTagCorrelations(activeEntries, weightedMode) { it.people }
                }
                val activeComparison = remember(contextAnalysis, selectedContrastKey, isFrenchSummary, weightedMode) {
                    val auto = contextAnalysis.autoComparison
                    val combos = contextAnalysis.combos
                    if (combos.size < 2) {
                        auto
                    } else {
                        val topCombo = auto?.best ?: combos.first()
                        val targetKey = selectedContrastKey
                        if (targetKey != null && targetKey != topCombo.key) {
                            val target = combos.find { it.key == targetKey }
                            if (target != null) {
                                ContextCorrelationEngine.buildComparison(
                                    best = topCombo,
                                    contrast = target,
                                    isFrench = isFrenchSummary,
                                    isCustom = true,
                                    weighted = weightedMode
                                )
                            } else {
                                auto
                            }
                        } else {
                            auto
                        }
                    }
                }

                Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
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
                            onClick = { showWeightingInfo = !showWeightingInfo },
                            shape = RoundedCornerShape(50),
                            color = if (showWeightingInfo) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (showWeightingInfo) Icons.Default.ExpandLess else Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (showWeightingInfo) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (showWeightingInfo) R.string.correlations_hide_info
                                        else R.string.correlations_learn_more
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showWeightingInfo) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    // Absolute vs Weighted (Pondéré) segmented toggle
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            val modeAbsLabel = stringResource(R.string.correlations_mode_absolute)
                            val modeWgtLabel = stringResource(R.string.correlations_mode_weighted)
                            val modeOptions = remember(modeAbsLabel, modeWgtLabel) {
                                listOf(false to modeAbsLabel, true to modeWgtLabel)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                modeOptions.forEach { (isW, label) ->
                                    val selected = weightedMode == isW
                                    Surface(
                                        onClick = {
                                            if (weightedMode != isW) {
                                                weightedMode = isW
                                                selectedContrastKey = null
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(
                                if (weightedMode) R.string.correlations_mode_hint_weighted
                                else R.string.correlations_mode_hint_absolute
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AnimatedVisibility(visible = showWeightingInfo) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.correlations_info_title),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.correlations_info_abs_title),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.correlations_info_abs_body),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.correlations_info_wgt_title),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.correlations_info_wgt_body),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.correlations_info_example),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                activeEntries.isEmpty() -> stringResource(R.string.no_data)
                                weightedMode -> stringResource(
                                    R.string.correlations_weighted_baseline,
                                    String.format(Locale.US, "%.1f", contextAnalysis.weightedBaseline),
                                    String.format(Locale.US, "%.1f", contextAnalysis.rawBaseline)
                                )
                                else -> avgScore?.let {
                                    "${stringResource(R.string.metric_average)}: ${String.format(Locale.US, "%.1f", it)}/10"
                                } ?: stringResource(R.string.no_data)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    CombinedContextsCorrelationSection(
                        analysis = contextAnalysis,
                        activeComparison = activeComparison,
                        selectedContrastKey = selectedContrastKey,
                        showAllCombos = showAllCombos,
                        onSelectContrast = { key ->
                            selectedContrastKey = if (selectedContrastKey == key) null else key
                        },
                        onResetContrast = { selectedContrastKey = null },
                        onToggleShowAll = { showAllCombos = !showAllCombos }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    NotesCorrelationSection(analysis = contextAnalysis)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val rawShort = stringResource(R.string.correlations_raw_short)
                    CorrelationSection(
                        title = stringResource(R.string.avg_by_activity),
                        items = weightedActCorrelations,
                        isWeighted = weightedMode,
                        rawShort = rawShort,
                        barColor = MaterialTheme.colorScheme.primary
                    )
                    CorrelationSection(
                        title = stringResource(R.string.avg_by_place),
                        items = weightedPlaceCorrelations,
                        isWeighted = weightedMode,
                        rawShort = rawShort,
                        barColor = Color(0xFF3B82F6)
                    )
                    CorrelationSection(
                        title = stringResource(R.string.avg_by_people),
                        items = weightedPeopleCorrelations,
                        isWeighted = weightedMode,
                        rawShort = rawShort,
                        barColor = Color(0xFF10B981)
                    )
                }
            }
            }
            StatsDetailTab.CALENDAR -> {
                // Tab 3: Monthly Mood Calendar Overview
                MoodCalendarCard(
                    entries = entries,
                    moods = moods
                )
            }
            StatsDetailTab.PREDICTIONS -> {
                // Tab 4: Offline 7-day Predictions from who, where & what history
                val predictionAnalysis = remember(entries, isFrenchSummary, zone) {
                    MoodPredictionEngine.analyze(
                        entries = entries,
                        isFrench = isFrenchSummary,
                        zone = zone
                    )
                }
                MoodPredictionsCard(analysis = predictionAnalysis)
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
                        val picked = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        customStartDate = picked
                        if (picked.isAfter(customEndDate)) {
                            customEndDate = picked
                        }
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
                        val picked = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        customEndDate = picked
                        if (picked.isBefore(customStartDate)) {
                            customStartDate = picked
                        }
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
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val measuredTicks = remember(textMeasurer, labelColor) {
        EVOLUTION_Y_TICKS.map { level ->
            level to textMeasurer.measure(
                text = "$level",
                style = TextStyle(fontSize = 10.sp, color = labelColor)
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxLabelWidth = measuredTicks.maxOf { it.second.size.width }.toFloat()
        val leftPad = maxLabelWidth + 16f
        val rightPad = 12f
        val topPad = 14f
        val bottomPad = 14f
        val chartW = (w - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

        measuredTicks.forEach { (level, measured) ->
            val y = topPad + (1f - level / 10f) * chartH
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(w - rightPad, y),
                strokeWidth = 1.5f
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - 10f - measured.size.width).coerceAtLeast(0f),
                    y = (y - measured.size.height / 2f).coerceIn(0f, (h - measured.size.height).coerceAtLeast(0f))
                )
            )
        }

        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (idx.toFloat() / (points.size - 1)) * chartW
            }
            val y = topPad + (1f - (pt.value / 10f).coerceIn(0f, 1f)) * chartH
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
                lineTo(coords.last().x, h - bottomPad)
                lineTo(coords.first().x, h - bottomPad)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                    startY = topPad,
                    endY = h - bottomPad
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
    items: List<TagCorrelationStat>,
    isWeighted: Boolean,
    rawShort: String,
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
                val shownAvg = item.activeAvg(isWeighted)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = if (isWeighted) {
                                String.format(Locale.US, "%.1f/10 (%s %.1f · %dx)", shownAvg, rawShort, item.avg, item.count)
                            } else {
                                String.format(Locale.US, "%.1f/10 (%dx)", shownAvg, item.count)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = barColor
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { (shownAvg / 10.0).toFloat().coerceIn(0f, 1f) },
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

@Composable
private fun CombinedContextsCorrelationSection(
    analysis: ContextAndNoteAnalysis,
    activeComparison: ContextComparison?,
    selectedContrastKey: String?,
    showAllCombos: Boolean,
    onSelectContrast: (String) -> Unit,
    onResetContrast: () -> Unit,
    onToggleShowAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CompareArrows,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.context_combos_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (activeComparison?.isCustom == true) {
                TextButton(onClick = onResetContrast) {
                    Text(
                        text = stringResource(R.string.context_compare_reset),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (analysis.combos.size < 2) {
            Text(
                text = stringResource(R.string.context_need_more),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            if (activeComparison != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = stringResource(
                                    when {
                                        activeComparison.isWeighted && activeComparison.isCustom ->
                                            R.string.correlations_weighted_compare_custom
                                        activeComparison.isWeighted ->
                                            R.string.correlations_weighted_compare_label
                                        activeComparison.isCustom ->
                                            R.string.context_compare_custom
                                        else ->
                                            R.string.context_compare_label
                                    }
                                ).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val deltaPts = activeComparison.best.activeScore(analysis.isWeighted) -
                                activeComparison.contrast.activeScore(analysis.isWeighted)
                            Text(
                                text = "Δ ${String.format(Locale.US, "%.1f", deltaPts)} pts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = activeComparison.sentence,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val rawShort = stringResource(R.string.correlations_raw_short)
                        ContextCompareSideCard(
                            combo = activeComparison.best,
                            isWeighted = analysis.isWeighted,
                            rawShort = rawShort,
                            accent = Color(0xFF10B981)
                        )
                        val contrastScore = activeComparison.contrast.activeScore(analysis.isWeighted)
                        ContextCompareSideCard(
                            combo = activeComparison.contrast,
                            isWeighted = analysis.isWeighted,
                            rawShort = rawShort,
                            accent = if (contrastScore < 5.5) Color(0xFFE11D48) else Color(0xFFD97706)
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.context_compare_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val rawShort = stringResource(R.string.correlations_raw_short)
            val visibleCombos = if (showAllCombos) analysis.combos else analysis.combos.take(5)
            visibleCombos.forEach { combo ->
                val isBest = activeComparison?.best?.key == combo.key
                val isSelectedContrast = activeComparison?.contrast?.key == combo.key &&
                    selectedContrastKey == combo.key
                val barColor = when (combo.tone) {
                    ContextTone.POSITIVE -> Color(0xFF10B981)
                    ContextTone.BALANCED -> Color(0xFF3B82F6)
                    ContextTone.CHALLENGING -> Color(0xFFE11D48)
                }
                val tagsLine = listOf(combo.people, combo.activity, combo.place)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                val comboScore = combo.activeScore(analysis.isWeighted)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelectedContrast) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelectedContrast) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBest) { onSelectContrast(combo.key) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tagsLine,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = if (analysis.isWeighted) {
                                    String.format(Locale.US, "%.1f/10 (%s %.1f · %dx)", comboScore, rawShort, combo.avgScore, combo.count)
                                } else {
                                    String.format(Locale.US, "%.1f/10 (%dx)", comboScore, combo.count)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (comboScore / 10.0).toFloat().coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        if (combo.notes.isNotEmpty()) {
                            Text(
                                text = "“${combo.notes.first()}”",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (analysis.combos.size > 5) {
                TextButton(onClick = onToggleShowAll) {
                    Text(
                        text = if (showAllCombos) {
                            stringResource(R.string.context_show_less)
                        } else {
                            stringResource(R.string.context_show_all, analysis.combos.size)
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextCompareSideCard(
    combo: ContextComboStat,
    isWeighted: Boolean,
    rawShort: String,
    accent: Color
) {
    val tagsLine = listOf(combo.people, combo.activity, combo.place)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val shownScore = combo.activeScore(isWeighted)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tagsLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = if (isWeighted) {
                        String.format(Locale.US, "%.1f/10 (%s %.1f · %dx)", shownScore, rawShort, combo.avgScore, combo.count)
                    } else {
                        String.format(Locale.US, "%.1f/10 · %dx", shownScore, combo.count)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            if (combo.notes.isNotEmpty()) {
                Text(
                    text = "“${combo.notes.first()}”",
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NotesCorrelationSection(
    analysis: ContextAndNoteAnalysis
) {
    val rawShort = stringResource(R.string.correlations_raw_short)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Notes,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.notes_correlations_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        when {
            analysis.notedEntryCount == 0 -> {
                Text(
                    text = stringResource(R.string.notes_add_more_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            analysis.noteKeywords.isNotEmpty() -> {
                analysis.noteKeywords.forEach { kw ->
                    val accent = when (kw.tone) {
                        ContextTone.POSITIVE -> Color(0xFF10B981)
                        ContextTone.BALANCED -> Color(0xFF3B82F6)
                        ContextTone.CHALLENGING -> Color(0xFFE11D48)
                    }
                    val kwScore = kw.activeScore(analysis.isWeighted)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "“${kw.displayWord}”",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (analysis.isWeighted) {
                                        String.format(Locale.US, "%.1f/10 (%s %.1f · %dx)", kwScore, rawShort, kw.avgScore, kw.count)
                                    } else {
                                        String.format(Locale.US, "%.1f/10 · %dx", kwScore, kw.count)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            if (kw.topContextTags.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.notes_often_with,
                                        kw.topContextTags.joinToString(" · ")
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (kw.sampleNote.isNotBlank()) {
                                Text(
                                    text = "“${kw.sampleNote}”",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                val brightest = analysis.brightestNoteSnapshot
                val toughest = analysis.toughestNoteSnapshot
                if (brightest != null && toughest != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.notes_brightest_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                                Text(
                                    text = "${brightest.score}/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                            }
                            if (brightest.contextLabel.isNotBlank()) {
                                Text(
                                    text = brightest.contextLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "“${brightest.note}”",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFD97706).copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.notes_toughest_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                                Text(
                                    text = "${toughest.score}/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                            }
                            if (toughest.contextLabel.isNotBlank()) {
                                Text(
                                    text = toughest.contextLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "“${toughest.note}”",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.notes_recurring_empty),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DailyActivityHeatmapCard(
    buckets: List<HourlyBucket>,
    hasEntries: Boolean
) {
    var selectedHour by remember(buckets) { mutableStateOf<Int?>(null) }
    val maxCount = remember(buckets) { buckets.maxOfOrNull { it.count } ?: 0 }
    val activeHoursCount = remember(buckets) { buckets.count { it.count > 0 } }
    val peakHour = remember(buckets, maxCount) {
        if (maxCount == 0) null
        else buckets.filter { it.count == maxCount }.maxByOrNull { it.avgScore ?: -1.0 }?.hour
    }

    val activeHour = selectedHour ?: peakHour
    val activeBucket = activeHour?.let { buckets.getOrNull(it) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.daily_activity_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.daily_activity_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (maxCount > 0) {
                    Text(
                        text = "$activeHoursCount/24h",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!hasEntries) {
                Text(
                    text = stringResource(R.string.no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(248.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "00h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    Text(
                        text = "12h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                    Text(
                        text = "18h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                    )
                    Text(
                        text = "06h",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                    )

                    DailyActivityHeatmapCanvas(
                        buckets = buckets,
                        maxCount = maxCount,
                        selectedHour = activeHour,
                        emptyColor = MaterialTheme.colorScheme.surfaceVariant,
                        guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        accentStroke = Color(0xFFF59E0B),
                        onHourSelected = { tapped ->
                            selectedHour = if (selectedHour == tapped) null else tapped
                        },
                        modifier = Modifier.size(204.dp)
                    )

                    activeBucket?.let { bucket ->
                        val nextH = (bucket.hour + 1) % 24
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (selectedHour != null) {
                                    String.format(Locale.US, "%02d:00–%02d:00", bucket.hour, nextH)
                                } else {
                                    stringResource(R.string.peak_hour_label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (selectedHour != null) {
                                    "${bucket.count}x"
                                } else {
                                    String.format(Locale.US, "%02dh–%02dh", bucket.hour, nextH)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bucket.avgScore?.let { avg ->
                                    if (selectedHour != null) {
                                        String.format(Locale.US, "%.1f/10", avg)
                                    } else {
                                        String.format(Locale.US, "%dx · %.1f/10", bucket.count, avg)
                                    }
                                } ?: stringResource(R.string.no_data),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedHour?.let { h ->
                            String.format(Locale.US, "%02d:00–%02d:00", h, (h + 1) % 24)
                        } ?: stringResource(R.string.tap_hour_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.heat_less),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        HEAT_STOPS.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                        }
                        Text(
                            text = stringResource(R.string.heat_more),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyActivityHeatmapCanvas(
    buckets: List<HourlyBucket>,
    maxCount: Int,
    selectedHour: Int?,
    emptyColor: Color,
    guideColor: Color,
    accentStroke: Color,
    onHourSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.pointerInput(buckets) {
            detectTapGestures { offset ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val dist = sqrt(dx * dx + dy * dy)
                val minR = size.width.coerceAtMost(size.height) * 0.22f
                val maxR = size.width.coerceAtMost(size.height) * 0.50f
                if (dist in minR..maxR) {
                    var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                    if (angleDeg < 0f) angleDeg += 360f
                    val tappedHour = (angleDeg / 15f).toInt().coerceIn(0, 23)
                    onHourSelected(tappedHour)
                }
            }
        }
    ) {
        val minDim = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = minDim * 0.24f
        val baseThick = minDim * 0.085f
        val maxExtraThick = minDim * 0.115f
        val outerGuideR = innerR + baseThick + maxExtraThick + 4f

        drawCircle(
            color = guideColor,
            radius = outerGuideR,
            center = Offset(cx, cy),
            style = Stroke(
                width = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        )

        for (h in 0 until 24 step 3) {
            val rad = ((h * 15f - 90f) * (PI / 180.0))
            val r1 = outerGuideR - 4f
            val r2 = outerGuideR + 4f
            drawLine(
                color = guideColor,
                start = Offset(cx + (cos(rad) * r1).toFloat(), cy + (sin(rad) * r1).toFloat()),
                end = Offset(cx + (cos(rad) * r2).toFloat(), cy + (sin(rad) * r2).toFloat()),
                strokeWidth = if (h % 6 == 0) 3f else 1.5f
            )
        }

        buckets.forEach { b ->
            val ratio = if (maxCount > 0 && b.count > 0) b.count.toFloat() / maxCount.toFloat() else 0f
            val thickness = if (b.count > 0) baseThick + 4f + ratio * maxExtraThick else baseThick * 0.85f
            val midR = innerR + thickness / 2f
            val startAngle = -90f + b.hour * 15f + 1.2f
            val sweepAngle = 12.6f

            val sectorColor = if (b.count == 0) {
                emptyColor
            } else {
                when {
                    ratio < 0.34f -> lerp(Color(0xFFDDD6FE), Color(0xFFA78BFA), ratio / 0.34f)
                    ratio < 0.67f -> lerp(Color(0xFFA78BFA), Color(0xFF7C3AED), (ratio - 0.34f) / 0.33f)
                    else -> lerp(Color(0xFF7C3AED), Color(0xFF5B21B6), (ratio - 0.67f) / 0.33f)
                }
            }

            drawArc(
                color = sectorColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(cx - midR, cy - midR),
                size = Size(midR * 2f, midR * 2f),
                style = Stroke(width = thickness, cap = StrokeCap.Butt)
            )

            if (selectedHour == b.hour) {
                val outerEdgeR = innerR + thickness
                drawArc(
                    color = accentStroke,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(cx - outerEdgeR, cy - outerEdgeR),
                    size = Size(outerEdgeR * 2f, outerEdgeR * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodSpiderCard(
    weekdayLabels: List<String>,
    weekdayStats: List<Pair<Double?, Int>>,
    actCorrelations: List<CorrelationItem>,
    placeCorrelations: List<CorrelationItem>,
    peopleCorrelations: List<CorrelationItem>,
    hasEntries: Boolean
) {
    var dimension by remember { mutableStateOf(SpiderDimension.WEEKDAYS) }
    var selectedAxisIdx by remember(dimension, weekdayStats, actCorrelations, placeCorrelations, peopleCorrelations) {
        mutableStateOf<Int?>(null)
    }

    val axes = remember(dimension, weekdayLabels, weekdayStats, actCorrelations, placeCorrelations, peopleCorrelations) {
        when (dimension) {
            SpiderDimension.WEEKDAYS -> weekdayLabels.mapIndexed { idx, dayName ->
                val (avg, count) = weekdayStats[idx]
                SpiderAxis(
                    label = dayName,
                    shortLabel = dayName.take(3),
                    avg = avg ?: 0.0,
                    count = count,
                    hasData = count > 0
                )
            }
            SpiderDimension.ACTIVITY -> actCorrelations
                .sortedByDescending { it.count }
                .take(8)
                .map { item ->
                    SpiderAxis(
                        label = item.label,
                        shortLabel = if (item.label.length > 9) "${item.label.take(8)}…" else item.label,
                        avg = item.avg,
                        count = item.count,
                        hasData = true
                    )
                }
            SpiderDimension.PLACE -> placeCorrelations
                .sortedByDescending { it.count }
                .take(8)
                .map { item ->
                    SpiderAxis(
                        label = item.label,
                        shortLabel = if (item.label.length > 9) "${item.label.take(8)}…" else item.label,
                        avg = item.avg,
                        count = item.count,
                        hasData = true
                    )
                }
            SpiderDimension.PEOPLE -> peopleCorrelations
                .sortedByDescending { it.count }
                .take(8)
                .map { item ->
                    SpiderAxis(
                        label = item.label,
                        shortLabel = if (item.label.length > 9) "${item.label.take(8)}…" else item.label,
                        avg = item.avg,
                        count = item.count,
                        hasData = true
                    )
                }
        }
    }

    val bestAxis = remember(axes) {
        axes.filter { it.hasData }.maxByOrNull { it.avg }
    }
    val inspectedAxis = selectedAxisIdx?.let { axes.getOrNull(it) } ?: bestAxis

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
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = stringResource(R.string.spider_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.spider_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = dimension == SpiderDimension.WEEKDAYS,
                    onClick = { dimension = SpiderDimension.WEEKDAYS },
                    label = { Text(stringResource(R.string.spider_dim_weekdays), fontSize = 11.sp) }
                )
                FilterChip(
                    selected = dimension == SpiderDimension.ACTIVITY,
                    onClick = { dimension = SpiderDimension.ACTIVITY },
                    label = { Text(stringResource(R.string.spider_dim_activity), fontSize = 11.sp) }
                )
                FilterChip(
                    selected = dimension == SpiderDimension.PLACE,
                    onClick = { dimension = SpiderDimension.PLACE },
                    label = { Text(stringResource(R.string.spider_dim_place), fontSize = 11.sp) }
                )
                FilterChip(
                    selected = dimension == SpiderDimension.PEOPLE,
                    onClick = { dimension = SpiderDimension.PEOPLE },
                    label = { Text(stringResource(R.string.spider_dim_people), fontSize = 11.sp) }
                )
            }

            when {
                !hasEntries -> {
                    Text(
                        text = stringResource(R.string.no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                axes.size < 3 -> {
                    Text(
                        text = stringResource(R.string.spider_min_axes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MoodSpiderCanvas(
                            axes = axes,
                            selectedIndex = selectedAxisIdx,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            webColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            mutedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            accentColor = Color(0xFFF59E0B),
                            onAxisTapped = { idx ->
                                selectedAxisIdx = if (selectedAxisIdx == idx) null else idx
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                        )
                    }

                    inspectedAxis?.let { axis ->
                        // Score Color Legend (matches Bar Diagrams)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SCORE_LEGEND_ITEMS.forEachIndexed { idx, (label, dotColor) ->
                                if (idx > 0) Spacer(modifier = Modifier.width(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedAxisIdx != null) {
                                    axis.label
                                } else {
                                    "${stringResource(R.string.spider_top_axis)}: ${axis.label}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (axis.hasData) {
                                    String.format(Locale.US, "%.1f/10 · %dx", axis.avg, axis.count)
                                } else {
                                    stringResource(R.string.no_data)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (axis.hasData) spiderScoreColor(axis.avg) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun spiderScoreColor(score: Double): Color = when {
    score >= 8.0 -> Color(0xFF10B981)
    score >= 6.0 -> Color(0xFF3B82F6)
    score >= 4.0 -> Color(0xFFF59E0B)
    else -> Color(0xFFEF4444)
}

private fun spiderRingColor(level: Int): Color = when {
    level >= 8 -> Color(0xFF10B981)
    level >= 6 -> Color(0xFF3B82F6)
    level >= 4 -> Color(0xFFF59E0B)
    else -> Color(0xFFEF4444)
}

@Composable
private fun MoodSpiderCanvas(
    axes: List<SpiderAxis>,
    selectedIndex: Int?,
    primaryColor: Color,
    webColor: Color,
    labelColor: Color,
    mutedColor: Color,
    accentColor: Color,
    onAxisTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier.pointerInput(axes) {
            detectTapGestures { offset ->
                if (axes.size < 3) return@detectTapGestures
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = (size.width.coerceAtMost(size.height) * 0.34f).coerceAtLeast(1f)
                val angleSlice = (2.0 * PI) / axes.size
                var bestIdx = -1
                var bestDist = Float.MAX_VALUE
                axes.forEachIndexed { i, axis ->
                    val angle = i * angleSlice - PI / 2.0
                    val r = ((axis.avg / 10.0).toFloat().coerceIn(0f, 1f)) * maxR
                    val vx = cx + (cos(angle) * r).toFloat()
                    val vy = cy + (sin(angle) * r).toFloat()
                    val d = hypot(offset.x - vx, offset.y - vy)
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = i
                    }
                }
                if (bestIdx >= 0 && bestDist <= 64f) {
                    onAxisTapped(bestIdx)
                }
            }
        }
    ) {
        if (axes.size < 3) return@Canvas
        val n = axes.size
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.34f
        val labelR = maxR + 26f
        val angleSlice = (2.0 * PI) / n

        // Concentric spider web rings at 2, 4, 6, 8, 10 tinted by score zone
        SPIDER_LEVELS.forEach { lvl ->
            val r = (lvl / 10f) * maxR
            val ringPath = Path().apply {
                for (i in 0 until n) {
                    val angle = i * angleSlice - PI / 2.0
                    val x = cx + (cos(angle) * r).toFloat()
                    val y = cy + (sin(angle) * r).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            val ringColor = spiderRingColor(lvl).copy(alpha = if (lvl == 10) 0.45f else 0.28f)
            drawPath(
                path = ringPath,
                color = ringColor,
                style = Stroke(
                    width = if (lvl == 10) 2.2f else 1.4f,
                    pathEffect = if (lvl < 10) PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f) else null
                )
            )
        }

        // Spokes & outer labels
        axes.forEachIndexed { i, axis ->
            val angle = i * angleSlice - PI / 2.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val endX = cx + cosA * maxR
            val endY = cy + sinA * maxR
            val isSelected = selectedIndex == i
            val axisScoreColor = if (axis.hasData) spiderScoreColor(axis.avg) else accentColor

            drawLine(
                color = if (isSelected) axisScoreColor else webColor,
                start = Offset(cx, cy),
                end = Offset(endX, endY),
                strokeWidth = if (isSelected) 2.5f else 1.5f
            )

            val measured = textMeasurer.measure(
                text = axis.shortLabel,
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected && axis.hasData) axisScoreColor else if (isSelected) primaryColor else labelColor
                )
            )
            val lx = cx + cosA * labelR - measured.size.width / 2f
            val ly = cy + sinA * labelR - measured.size.height / 2f
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = lx.coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                    y = ly.coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                )
            )
        }

        // Scale markers (2, 6, 10)
        SPIDER_SCALE_MARKERS.forEach { lvl ->
            val y = cy - (lvl / 10f) * maxR
            val measured = textMeasurer.measure(
                text = "$lvl",
                style = TextStyle(fontSize = 9.sp, color = mutedColor)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(cx + 4f, y - measured.size.height / 2f)
            )
        }

        // Data polygon with score-based radial gradient matching bar diagrams
        val vertices = axes.mapIndexed { i, axis ->
            val angle = i * angleSlice - PI / 2.0
            val r = ((axis.avg / 10.0).toFloat().coerceIn(0f, 1f)) * maxR
            Offset(cx + (cos(angle) * r).toFloat(), cy + (sin(angle) * r).toFloat())
        }

        val dataPath = Path().apply {
            vertices.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }

        val fillBrush = Brush.radialGradient(
            0.0f to Color(0xFFEF4444).copy(alpha = 0.28f),
            0.38f to Color(0xFFEF4444).copy(alpha = 0.26f),
            0.48f to Color(0xFFF59E0B).copy(alpha = 0.26f),
            0.66f to Color(0xFF3B82F6).copy(alpha = 0.28f),
            0.84f to Color(0xFF10B981).copy(alpha = 0.32f),
            1.0f to Color(0xFF10B981).copy(alpha = 0.36f),
            center = Offset(cx, cy),
            radius = maxR.coerceAtLeast(1f)
        )
        val strokeBrush = Brush.radialGradient(
            0.0f to Color(0xFFEF4444),
            0.38f to Color(0xFFEF4444),
            0.48f to Color(0xFFF59E0B),
            0.66f to Color(0xFF3B82F6),
            0.84f to Color(0xFF10B981),
            1.0f to Color(0xFF10B981),
            center = Offset(cx, cy),
            radius = maxR.coerceAtLeast(1f)
        )

        drawPath(
            path = dataPath,
            brush = fillBrush
        )
        drawPath(
            path = dataPath,
            brush = strokeBrush,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Vertex nodes colored by axis score
        vertices.forEachIndexed { i, pt ->
            val axis = axes[i]
            val isSelected = selectedIndex == i
            if (axis.hasData) {
                val nodeColor = spiderScoreColor(axis.avg)
                if (isSelected) {
                    drawCircle(
                        color = nodeColor,
                        radius = 12f,
                        center = pt,
                        style = Stroke(width = 3f)
                    )
                }
                drawCircle(color = Color.White, radius = 8f, center = pt)
                drawCircle(color = nodeColor, radius = 5.5f, center = pt)
            } else {
                drawCircle(color = webColor, radius = 4.5f, center = pt)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodPredictionsCard(analysis: MoodPredictionAnalysis) {
    var selectedDayIso by remember(analysis) { mutableStateOf<String?>(null) }
    val selectedDay = remember(analysis, selectedDayIso) {
        analysis.upcomingDays.find { it.dateIsoDay == selectedDayIso }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE11D48).copy(alpha = 0.12f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.predictions_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.predictions_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = stringResource(R.string.predictions_offline_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (!analysis.hasEnoughData) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.predictions_need_more),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinearProgressIndicator(
                                progress = { (analysis.analyzedCount / 5f).coerceIn(0f, 1f) },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(
                                    R.string.predictions_entries_progress,
                                    analysis.analyzedCount.coerceAtMost(5)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                // 7-day forecast strip
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.predictions_strip_label).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        analysis.upcomingDays.forEach { day ->
                            val isSelected = selectedDayIso == day.dateIsoDay
                            val hasWeekdayData = day.weekdayAvg != null
                            val tileBg = when {
                                day.isLowRisk -> Color(0xFFE11D48).copy(alpha = if (isSelected) 0.22f else 0.12f)
                                hasWeekdayData && day.predictedScore >= 7.0 ->
                                    Color(0xFF10B981).copy(alpha = if (isSelected) 0.20f else 0.10f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isSelected) 0.85f else 0.45f)
                            }
                            val tileBorder = when {
                                isSelected && day.isLowRisk -> Color(0xFFE11D48)
                                isSelected -> MaterialTheme.colorScheme.primary
                                day.isLowRisk -> Color(0xFFE11D48).copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            val scoreColor = when {
                                !hasWeekdayData -> MaterialTheme.colorScheme.onSurfaceVariant
                                day.isLowRisk -> Color(0xFFE11D48)
                                day.predictedScore >= 7.0 -> Color(0xFF059669)
                                else -> MaterialTheme.colorScheme.primary
                            }

                            Surface(
                                onClick = {
                                    selectedDayIso = if (isSelected) null else day.dateIsoDay
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = tileBg,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, tileBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = day.dayLabelShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (day.isLowRisk) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = day.dateLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (hasWeekdayData) {
                                            "~${String.format(Locale.US, "%.1f", day.predictedScore)}"
                                        } else {
                                            "–"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = scoreColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected day detail OR default list of low-risk days / steady outlook
                if (selectedDay != null) {
                    if (selectedDay.isLowRisk) {
                        PredictionDayDetailCard(day = selectedDay)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${selectedDay.dayLabelFull} · ${selectedDay.dateLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (selectedDay.weekdayAvg != null) {
                                        Text(
                                            text = "~${String.format(Locale.US, "%.1f", selectedDay.predictedScore)}/10",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF059669)
                                        )
                                    }
                                }
                                Text(
                                    text = if (selectedDay.weekdayAvg == null) {
                                        stringResource(R.string.predictions_day_nodata)
                                    } else {
                                        stringResource(
                                            R.string.predictions_day_steady,
                                            String.format(Locale.US, "%.1f", selectedDay.weekdayAvg),
                                            selectedDay.weekdayCount
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                selectedDay.counterbalance?.let { anchor ->
                                    Text(
                                        text = stringResource(
                                            R.string.predictions_helps_most,
                                            "${anchor.tagsLine} (${String.format(Locale.US, "%.1f", anchor.avgScore)}/10)"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }
                    }
                } else if (analysis.lowRiskDays.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.predictions_watch_header).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE11D48)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        analysis.lowRiskDays.forEach { day ->
                            PredictionDayDetailCard(day = day)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.predictions_steady_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                                Text(
                                    text = stringResource(R.string.predictions_steady_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                analysis.upcomingDays.firstNotNullOfOrNull { it.counterbalance }?.let { anchor ->
                                    Text(
                                        text = stringResource(
                                            R.string.predictions_helps_most,
                                            "${anchor.tagsLine} (${String.format(Locale.US, "%.1f", anchor.avgScore)}/10)"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PredictionDayDetailCard(day: DayPrediction) {
    val confidenceText = when (day.confidence) {
        PredictionConfidence.HIGH -> stringResource(R.string.predictions_conf_high)
        PredictionConfidence.MEDIUM -> stringResource(R.string.predictions_conf_med)
        PredictionConfidence.LOW -> stringResource(R.string.predictions_conf_low)
    }
    val riskAccent = if (day.predictedScore <= 4.8) Color(0xFFE11D48) else Color(0xFFD97706)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = riskAccent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, riskAccent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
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
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = riskAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${day.dayLabelFull} · ${day.dateLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = riskAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "~${String.format(Locale.US, "%.1f", day.predictedScore)}/10",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = riskAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = confidenceText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (day.explanation.isNotBlank()) {
                Text(
                    text = day.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (day.drivers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.predictions_drivers_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        day.drivers.forEach { driver ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, riskAccent.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = "${driver.tagsLine} · ${String.format(Locale.US, "%.1f", driver.avgScore)}/10 (${driver.count}x)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = riskAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            day.counterbalance?.let { anchor ->
                Text(
                    text = stringResource(
                        R.string.predictions_helps_most,
                        "${anchor.tagsLine} (${String.format(Locale.US, "%.1f", anchor.avgScore)}/10 · ${anchor.count}x)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF059669)
                )
            }
        }
    }
}
