package com.moodtrack.app.ui.components.stats

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.MoodEntry
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

enum class EvolutionTimeFilter {
    ALL, TODAY, THIS_WEEK, THIS_MONTH, LAST_30, CUSTOM
}

enum class EvolutionChartGrouping {
    LATEST, DAY, WEEK
}

fun filterEvolutionEntries(
    parsedEntries: List<Pair<MoodEntry, ZonedDateTime>>,
    timeFilter: EvolutionTimeFilter,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    zone: ZoneId
): List<Pair<MoodEntry, ZonedDateTime>> {
    val today = LocalDate.now(zone)
    return when (timeFilter) {
        EvolutionTimeFilter.ALL -> parsedEntries
        EvolutionTimeFilter.TODAY -> parsedEntries.filter { it.second.toLocalDate() == today }
        EvolutionTimeFilter.THIS_WEEK -> {
            val startOfWeek = today.with(DayOfWeek.MONDAY)
            parsedEntries.filter { !it.second.toLocalDate().isBefore(startOfWeek) }
        }
        EvolutionTimeFilter.THIS_MONTH -> {
            val startOfMonth = today.withDayOfMonth(1)
            parsedEntries.filter { !it.second.toLocalDate().isBefore(startOfMonth) }
        }
        EvolutionTimeFilter.LAST_30 -> {
            val cutoff = today.minusDays(30)
            parsedEntries.filter { !it.second.toLocalDate().isBefore(cutoff) }
        }
        EvolutionTimeFilter.CUSTOM -> {
            parsedEntries.filter {
                val d = it.second.toLocalDate()
                !d.isBefore(customStartDate) && !d.isAfter(customEndDate)
            }
        }
    }
}

private val EVO_DATE_SHORT_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val EVO_DATETIME_SHORT_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")
private val EVO_TIME_ONLY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val EVO_DATE_FULL_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun buildEvolutionChartPoints(
    filtered: List<Pair<MoodEntry, ZonedDateTime>>,
    chartGrouping: EvolutionChartGrouping,
    moodEmojiByScore: Map<Int, String>,
    zone: ZoneId
): List<ChartPoint> {
    if (filtered.isEmpty()) return emptyList()
    val dateShortFormatter = EVO_DATE_SHORT_FORMATTER
    val dateTimeShortFormatter = EVO_DATETIME_SHORT_FORMATTER
    val timeOnlyFormatter = EVO_TIME_ONLY_FORMATTER
    val dateFullFormatter = EVO_DATE_FULL_FORMATTER

    return when (chartGrouping) {
        EvolutionChartGrouping.LATEST -> {
            val today = LocalDate.now(zone)
            filtered.map { (entry, zdt) ->
                val label = if (zdt.toLocalDate() == today) {
                    zdt.format(timeOnlyFormatter)
                } else {
                    zdt.format(dateTimeShortFormatter)
                }
                val emoji = moodEmojiByScore[entry.score] ?: "🙂"
                ChartPoint(
                    label = label,
                    value = entry.score.toFloat(),
                    detailText = "$emoji ${entry.score}/10 · ${zdt.format(dateTimeShortFormatter)}"
                )
            }
        }
        EvolutionChartGrouping.DAY -> {
            filtered.groupBy { it.second.toLocalDate() }
                .toSortedMap()
                .map { (date, list) ->
                    val avg = list.map { it.first.score }.average().toFloat()
                    ChartPoint(
                        label = date.format(dateShortFormatter),
                        value = avg,
                        detailText = "${String.format(Locale.US, "%.1f", avg)}/10 (${list.size}x) · ${date.format(dateFullFormatter)}"
                    )
                }
        }
        EvolutionChartGrouping.WEEK -> {
            val wf = WeekFields.ISO
            filtered.groupBy {
                val d = it.second.toLocalDate()
                d.get(wf.weekBasedYear()) * 100 + d.get(wf.weekOfWeekBasedYear())
            }.toSortedMap().map { (yw, list) ->
                val year = yw / 100
                val week = yw % 100
                val avg = list.map { it.first.score }.average().toFloat()
                val label = "W$week $year"
                ChartPoint(
                    label = label,
                    value = avg,
                    detailText = "${String.format(Locale.US, "%.1f", avg)}/10 (${list.size}x) · $label"
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvolutionFullscreenOverlay(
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    DisposableEffect(activity, view) {
        val window = activity?.window
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = previousOrientation
        }
    }

    BackHandler(onBack = onDismiss)

    val zone = remember { ZoneId.systemDefault() }
    val dateFullFormatter = EVO_DATE_FULL_FORMATTER
    val dateTimeShortFormatter = EVO_DATETIME_SHORT_FORMATTER
    val moodEmojiByScore = remember(moods) { moods.associate { it.score to it.emoji } }

    val parsedEntries = remember(entries, zone) {
        entries.mapNotNull { entry ->
            runCatching {
                entry to Instant.parse(entry.date).atZone(zone)
            }.getOrNull()
        }.sortedBy { it.second }
    }

    val filtered = remember(parsedEntries, timeFilter, customStartDate, customEndDate, zone) {
        filterEvolutionEntries(parsedEntries, timeFilter, customStartDate, customEndDate, zone)
    }

    val chartPoints = remember(filtered, chartGrouping, moodEmojiByScore, zone) {
        buildEvolutionChartPoints(filtered, chartGrouping, moodEmojiByScore, zone)
    }

    val latestRecorded = remember(filtered) { filtered.lastOrNull() }
    var selectedPointIndex by remember(chartPoints) { mutableStateOf<Int?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val filterLabel = when (timeFilter) {
        EvolutionTimeFilter.ALL -> stringResource(R.string.opt_all_time)
        EvolutionTimeFilter.TODAY -> stringResource(R.string.opt_today)
        EvolutionTimeFilter.THIS_WEEK -> stringResource(R.string.opt_this_week)
        EvolutionTimeFilter.THIS_MONTH -> stringResource(R.string.opt_this_month)
        EvolutionTimeFilter.LAST_30 -> stringResource(R.string.opt_last_30)
        EvolutionTimeFilter.CUSTOM -> stringResource(R.string.opt_custom_range)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact landscape toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("evolution_fullscreen_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.evo_fullscreen_close)
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.chart_evolution),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (chartPoints.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.evo_points_count, chartPoints.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.score_over_10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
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

                    if (timeFilter == EvolutionTimeFilter.CUSTOM) {
                        OutlinedButton(
                            onClick = { showStartPicker = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = customStartDate.format(dateFullFormatter),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        OutlinedButton(
                            onClick = { showEndPicker = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = customEndDate.format(dateFullFormatter),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Box {
                        OutlinedButton(
                            onClick = { filterMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(filterLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Spacer(modifier = Modifier.width(2.dp))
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
                                EvolutionTimeFilter.ALL to R.string.opt_all_time,
                                EvolutionTimeFilter.LAST_30 to R.string.opt_last_30,
                                EvolutionTimeFilter.THIS_MONTH to R.string.opt_this_month,
                                EvolutionTimeFilter.CUSTOM to R.string.opt_custom_range
                            ).forEach { (tf, labelRes) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    onClick = {
                                        onTimeFilterChange(tf)
                                        filterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Status / selected point strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selectedPoint = selectedPointIndex?.let { chartPoints.getOrNull(it) }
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (latestRecorded != null) {
                    val (entry, zdt) = latestRecorded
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (chartPoints.size > 1) {
                    Text(
                        text = "← → ${stringResource(R.string.evo_scroll_hint)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Full-height landscape chart card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                if (chartPoints.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_data),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    EvolutionLineChart(
                        points = chartPoints,
                        lineColor = MaterialTheme.colorScheme.primary,
                        gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        isFullscreen = true,
                        selectedIndex = selectedPointIndex,
                        onPointSelected = { selectedPointIndex = it },
                        autoScrollKey = Triple(timeFilter, chartGrouping, chartPoints.lastOrNull()?.detailText),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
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
