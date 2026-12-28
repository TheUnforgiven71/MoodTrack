package com.moodtrack.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.ui.theme.JetBrainsMonoFamily
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class CalendarDayEntryItem(
    val entry: MoodEntry,
    val timeText: String,
    val emoji: String,
    val label: String,
    val tags: List<String>
)

private data class CalendarDaySummary(
    val date: LocalDate,
    val primaryScore: Int,
    val avgScore: Double,
    val count: Int,
    val emoji: String,
    val label: String,
    val entries: List<CalendarDayEntryItem>
)

private val CALENDAR_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private val CALENDAR_LEGEND_ITEMS = listOf(
    "8–10" to Color(0xFF10B981),
    "6–7" to Color(0xFF3B82F6),
    "4–5" to Color(0xFFF59E0B),
    "1–3" to Color(0xFFEF4444)
)

private fun findNearestMood(moods: List<CustomMoodItem>, score: Int): CustomMoodItem? =
    moods.find { it.score == score } ?: moods.minByOrNull { abs(it.score - score) }

private fun calendarScoreColor(score: Int): Color = when {
    score >= 8 -> Color(0xFF10B981)
    score >= 6 -> Color(0xFF3B82F6)
    score >= 4 -> Color(0xFFF59E0B)
    else -> Color(0xFFEF4444)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodCalendarCard(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    onOpenDayInHistory: ((LocalDate) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember(zone) { LocalDate.now(zone) }
    val currentMonth = remember(today) { YearMonth.from(today) }
    var displayedMonth by remember { mutableStateOf(currentMonth) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    val isFrench = stringResource(R.string.summary_locale) == "fr"
    val locale = remember(isFrench) { if (isFrench) Locale.FRENCH else Locale.ENGLISH }
    val isCurrentMonth = displayedMonth == currentMonth
    val timeFormatter = CALENDAR_TIME_FORMATTER

    val parsedEntries = remember(entries, zone) {
        entries.mapNotNull { entry ->
            runCatching {
                val zdt = Instant.parse(entry.date).atZone(zone)
                entry to zdt
            }.getOrNull()
        }
    }

    val dayMap: Map<LocalDate, CalendarDaySummary> = remember(parsedEntries, moods, displayedMonth) {
        val grouped = mutableMapOf<LocalDate, MutableList<Pair<MoodEntry, ZonedDateTime>>>()
        parsedEntries.forEach { pair ->
            val d = pair.second.toLocalDate()
            if (YearMonth.from(d) == displayedMonth) {
                grouped.getOrPut(d) { mutableListOf() }.add(pair)
            }
        }

        grouped.mapValues { (date, list) ->
            val latestFirst = list.sortedByDescending { it.second }
            val freq = mutableMapOf<Int, Int>()
            var sum = 0
            latestFirst.forEach { (entry, _) ->
                freq[entry.score] = (freq[entry.score] ?: 0) + 1
                sum += entry.score
            }

            // Primary mood: most frequent score recorded that day (ties broken by latest entry)
            var primaryScore = latestFirst.first().first.score
            var bestCount = -1
            for ((entry, _) in latestFirst) {
                val c = freq[entry.score] ?: 0
                if (c > bestCount) {
                    bestCount = c
                    primaryScore = entry.score
                }
            }

            val matchedPrimary = findNearestMood(moods, primaryScore)
            val detailedEntries = latestFirst.map { (entry, zdt) ->
                val matched = findNearestMood(moods, entry.score)
                CalendarDayEntryItem(
                    entry = entry,
                    timeText = zdt.format(timeFormatter),
                    emoji = matched?.emoji ?: "🙂",
                    label = matched?.label ?: "${entry.score}/10",
                    tags = listOf(entry.place, entry.people, entry.activity).filter { it.isNotBlank() }
                )
            }

            CalendarDaySummary(
                date = date,
                primaryScore = primaryScore,
                avgScore = sum.toDouble() / latestFirst.size,
                count = latestFirst.size,
                emoji = matchedPrimary?.emoji ?: "🙂",
                label = matchedPrimary?.label ?: "$primaryScore/10",
                entries = detailedEntries
            )
        }
    }

    val loggedDaysCount = dayMap.size
    val monthAvg = remember(dayMap) {
        if (dayMap.isEmpty()) null
        else dayMap.values.sumOf { it.avgScore } / dayMap.size
    }

    val monthTitle = remember(displayedMonth, locale) {
        val mName = displayedMonth.month.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        "$mName ${displayedMonth.year}"
    }

    val monShort = stringResource(R.string.calendar_mon_short)
    val tueShort = stringResource(R.string.calendar_tue_short)
    val wedShort = stringResource(R.string.calendar_wed_short)
    val thuShort = stringResource(R.string.calendar_thu_short)
    val friShort = stringResource(R.string.calendar_fri_short)
    val satShort = stringResource(R.string.calendar_sat_short)
    val sunShort = stringResource(R.string.calendar_sun_short)
    val weekdayHeaders = remember(monShort, tueShort, wedShort, thuShort, friShort, satShort, sunShort) {
        listOf(monShort, tueShort, wedShort, thuShort, friShort, satShort, sunShort)
    }

    val firstOfMonth = displayedMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value - 1
    val totalDays = displayedMonth.lengthOfMonth()
    val totalCells = ((startOffset + totalDays + 6) / 7) * 7

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.calendar_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (loggedDaysCount > 0 && monthAvg != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${stringResource(R.string.calendar_logged_days, loggedDaysCount)} · ${String.format(Locale.US, "%.1f", monthAvg)}/10",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Month navigation bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            selectedDate = null
                            displayedMonth = displayedMonth.minusMonths(1)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = stringResource(R.string.calendar_prev_month),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isCurrentMonth) {
                            TextButton(
                                onClick = {
                                    displayedMonth = currentMonth
                                    selectedDate = null
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.opt_today),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (!isCurrentMonth) {
                                selectedDate = null
                                displayedMonth = displayedMonth.plusMonths(1)
                            }
                        },
                        enabled = !isCurrentMonth
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.calendar_next_month),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekdayHeaders.forEach { initial ->
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Calendar Grid
            val rows = totalCells / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c
                            val dayNum = idx - startOffset + 1
                            if (dayNum < 1 || dayNum > totalDays) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val cellDate = displayedMonth.atDay(dayNum)
                                val summary = dayMap[cellDate]
                                val isToday = cellDate == today
                                val isFuture = cellDate.isAfter(today)
                                val isSelected = cellDate == selectedDate

                                if (summary != null) {
                                    val cellColor = calendarScoreColor(summary.primaryScore)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = cellColor,
                                        border = when {
                                            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                                            isToday -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                            else -> null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedDate = if (isSelected) null else cellDate
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "$dayNum",
                                                    fontSize = 10.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = summary.emoji,
                                                    fontSize = 11.sp,
                                                    lineHeight = 12.sp
                                                )
                                            }
                                            if (summary.count > 1) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(3.dp)
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.9f))
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.surfaceVariant
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(
                                                alpha = if (isFuture) 0.25f else 0.55f
                                            )
                                        },
                                        border = when {
                                            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                                            isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                            else -> null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(
                                                if (!isFuture) {
                                                    Modifier.clickable {
                                                        selectedDate = if (isSelected) null else cellDate
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$dayNum",
                                                fontSize = 11.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                                    isToday -> MaterialTheme.colorScheme.primary
                                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected Day Mean + Individual Entries Inspector
            val currentSelected = selectedDate
            val activeSummary = currentSelected?.let { dayMap[it] }
            if (currentSelected != null && activeSummary != null) {
                val formattedDate = remember(activeSummary.date, locale) {
                    val dow = activeSummary.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    val mon = activeSummary.date.month.getDisplayName(TextStyle.SHORT, locale)
                    "$dow ${activeSummary.date.dayOfMonth} $mon"
                }
                val meanColor = calendarScoreColor(activeSummary.avgScore.roundToInt())

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$formattedDate · ${stringResource(R.string.calendar_entries_count, activeSummary.count)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = meanColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.calendar_day_mean,
                                                String.format(Locale.US, "%.1f", activeSummary.avgScore)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = meanColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = "${activeSummary.emoji} ${stringResource(R.string.calendar_primary_mood)}: ${activeSummary.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { selectedDate = null }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_close),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                        if (onOpenDayInHistory != null) {
                            TextButton(
                                onClick = { onOpenDayInHistory(currentSelected) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("calendar_open_day_in_history_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.view_in_history),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        activeSummary.entries.forEach { item ->
                            val itemColor = calendarScoreColor(item.entry.score)
                            val tags = item.tags

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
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
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(text = item.emoji, fontSize = 15.sp)
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = itemColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "${item.entry.score}/10",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = itemColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccessTime,
                                                contentDescription = null,
                                                modifier = Modifier.size(11.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = item.timeText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (tags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            tags.forEach { tag ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (item.entry.note.isNotBlank()) {
                                        Text(
                                            text = "“${item.entry.note}”",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (currentSelected != null) {
                val formattedDate = remember(currentSelected, locale) {
                    val dow = currentSelected.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    val mon = currentSelected.month.getDisplayName(TextStyle.SHORT, locale)
                    "$dow ${currentSelected.dayOfMonth} $mon"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.calendar_no_entries_day),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { selectedDate = null }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.btn_close),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = if (loggedDaysCount == 0) {
                        stringResource(R.string.calendar_empty_month)
                    } else {
                        stringResource(R.string.calendar_tap_hint)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Color legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CALENDAR_LEGEND_ITEMS.forEach { (range, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = range,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
