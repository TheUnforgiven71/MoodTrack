package com.moodtrack.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.ContextCorrelationEngine
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.MoodPredictionEngine
import com.moodtrack.app.data.MoodSummaryGenerator
import com.moodtrack.app.data.MoodSummaryTone
import com.moodtrack.app.ui.components.MoodCalendarCard
import com.moodtrack.app.ui.components.stats.CombinedContextsCorrelationSection
import com.moodtrack.app.ui.components.stats.CorrelationSection
import com.moodtrack.app.ui.components.stats.DailyActivityHeatmapCard
import com.moodtrack.app.ui.components.stats.EvolutionChartGrouping
import com.moodtrack.app.ui.components.stats.EvolutionLineChart
import com.moodtrack.app.ui.components.stats.EvolutionTimeFilter
import com.moodtrack.app.ui.components.stats.HourlyBucket
import com.moodtrack.app.ui.components.stats.MoodDonutChart
import com.moodtrack.app.ui.components.stats.MoodPredictionsCard
import com.moodtrack.app.ui.components.stats.MoodSpiderCard
import com.moodtrack.app.ui.components.stats.NotesCorrelationSection
import com.moodtrack.app.ui.components.stats.buildEvolutionChartPoints
import com.moodtrack.app.ui.components.stats.computeCorrelations
import com.moodtrack.app.ui.components.stats.filterEvolutionEntries
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class StatsDetailTab {
    RADAR, BARS, CORRELATIONS, CALENDAR, PREDICTIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    timeFilter: EvolutionTimeFilter,
    onTimeFilterChange: (EvolutionTimeFilter) -> Unit,
    customStartDate: LocalDate,
    onCustomStartDateChange: (LocalDate) -> Unit,
    customEndDate: LocalDate,
    onCustomEndDateChange: (LocalDate) -> Unit,
    chartGrouping: EvolutionChartGrouping,
    onChartGroupingChange: (EvolutionChartGrouping) -> Unit,
    onOpenEvolutionFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var statsDetailTab by rememberSaveable { mutableStateOf(StatsDetailTab.RADAR) }
    var weightedMode by rememberSaveable { mutableStateOf(false) }
    var showWeightingInfo by rememberSaveable { mutableStateOf(false) }

    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }

    val dateTimeShortFormatter = remember { DateTimeFormatter.ofPattern("dd/MM HH:mm") }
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

    val filtered = remember(parsedEntries, timeFilter, customStartDate, customEndDate, zone) {
        filterEvolutionEntries(parsedEntries, timeFilter, customStartDate, customEndDate, zone)
    }

    val activeEntries = remember(filtered) { filtered.map { it.first } }
    val latestRecorded = remember(filtered) { filtered.lastOrNull() }
    val moodEmojiByScore = remember(moods) { moods.associate { it.score to it.emoji } }

    val chartPoints = remember(filtered, chartGrouping, moodEmojiByScore, zone) {
        buildEvolutionChartPoints(filtered, chartGrouping, moodEmojiByScore, zone)
    }
    var selectedEvolutionIndex by remember(chartPoints) { mutableStateOf<Int?>(null) }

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

    val filterLabel = when (timeFilter) {
        EvolutionTimeFilter.ALL -> stringResource(R.string.opt_all_time)
        EvolutionTimeFilter.TODAY -> stringResource(R.string.opt_today)
        EvolutionTimeFilter.THIS_WEEK -> stringResource(R.string.opt_this_week)
        EvolutionTimeFilter.THIS_MONTH -> stringResource(R.string.opt_this_month)
        EvolutionTimeFilter.LAST_30 -> stringResource(R.string.opt_last_30)
        EvolutionTimeFilter.CUSTOM -> stringResource(R.string.opt_custom_range)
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

        // 1. Timeframe Filter Card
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
                            listOf(
                                EvolutionTimeFilter.TODAY to R.string.opt_today,
                                EvolutionTimeFilter.THIS_WEEK to R.string.opt_this_week,
                                EvolutionTimeFilter.THIS_MONTH to R.string.opt_this_month,
                                EvolutionTimeFilter.LAST_30 to R.string.opt_last_30,
                                EvolutionTimeFilter.ALL to R.string.opt_all_time,
                                EvolutionTimeFilter.CUSTOM to R.string.opt_custom_range
                            ).forEach { (tf, labelRes) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    onClick = { onTimeFilterChange(tf); filterMenuExpanded = false }
                                )
                            }
                        }
                    }
                }

                if (timeFilter == EvolutionTimeFilter.CUSTOM) {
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

        // 2. Evolution Line Chart Card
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                EvolutionChartGrouping.LATEST to R.string.evo_latest,
                                EvolutionChartGrouping.DAY to R.string.by_day,
                                EvolutionChartGrouping.WEEK to R.string.by_week
                            ).forEach { (grouping, labelRes) ->
                                FilterChip(
                                    selected = chartGrouping == grouping,
                                    onClick = { onChartGroupingChange(grouping) },
                                    label = { Text(stringResource(labelRes), fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }

                        FilledTonalIconButton(
                            onClick = onOpenEvolutionFullscreen,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("evolution_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = stringResource(R.string.evo_fullscreen_open)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                        selectedIndex = selectedEvolutionIndex,
                        onPointSelected = { selectedEvolutionIndex = it },
                        autoScrollKey = Triple(timeFilter, chartGrouping, chartPoints.lastOrNull()?.detailText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                    )
                    val selectedPoint = selectedEvolutionIndex?.let { chartPoints.getOrNull(it) }
                    if (selectedPoint != null || chartPoints.size > 4) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedPoint != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = selectedPoint.detailText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = "← → ${stringResource(R.string.evo_scroll_hint)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.evo_points_count, chartPoints.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Top Metrics Row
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

        // 4. Sub-navigation Tabs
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
                Triple(StatsDetailTab.PREDICTIONS, Icons.AutoMirrored.Filled.TrendingDown, predictionsTabLabel)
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
                val weekdayStats = remember(filtered) { computeWeekdayStats(filtered) }
                val hourlyBuckets = remember(filtered) { computeHourlyBuckets(filtered) }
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
                val weekdayStats = remember(filtered) { computeWeekdayStats(filtered) }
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

                // Mood Distribution Donut + Breakdown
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

                // Weekday Analysis (Monday..Sunday)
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

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val modeAbsLabel = stringResource(R.string.correlations_mode_absolute)
                            val modeWgtLabel = stringResource(R.string.correlations_mode_weighted)
                            val modeOptions = remember(modeAbsLabel, modeWgtLabel) {
                                listOf(false to modeAbsLabel, true to modeWgtLabel)
                            }
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                modeOptions.forEachIndexed { index, (isW, label) ->
                                    val selected = weightedMode == isW
                                    SegmentedButton(
                                        selected = selected,
                                        onClick = {
                                            if (weightedMode != isW) {
                                                weightedMode = isW
                                                selectedContrastKey = null
                                            }
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = modeOptions.size
                                        ),
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    )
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
                MoodCalendarCard(
                    entries = entries,
                    moods = moods
                )
            }
            StatsDetailTab.PREDICTIONS -> {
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
                        onCustomStartDateChange(picked)
                        if (picked.isAfter(customEndDate)) {
                            onCustomEndDateChange(picked)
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
                        onCustomEndDateChange(picked)
                        if (picked.isBefore(customStartDate)) {
                            onCustomStartDateChange(picked)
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

private fun computeWeekdayStats(filtered: List<Pair<MoodEntry, ZonedDateTime>>): List<Pair<Double?, Int>> {
    val sums = IntArray(7)
    val counts = IntArray(7)
    filtered.forEach { (entry, zdt) ->
        val idx = zdt.dayOfWeek.value - 1
        sums[idx] += entry.score
        counts[idx]++
    }
    return (0..6).map { idx ->
        val c = counts[idx]
        val avg = if (c > 0) sums[idx].toDouble() / c else null
        avg to c
    }
}

private fun computeHourlyBuckets(filtered: List<Pair<MoodEntry, ZonedDateTime>>): List<HourlyBucket> {
    val sums = IntArray(24)
    val counts = IntArray(24)
    filtered.forEach { (entry, zdt) ->
        val h = zdt.hour.coerceIn(0, 23)
        sums[h] += entry.score
        counts[h]++
    }
    return (0..23).map { h ->
        val c = counts[h]
        HourlyBucket(
            hour = h,
            count = c,
            avgScore = if (c > 0) sums[h].toDouble() / c else null
        )
    }
}
