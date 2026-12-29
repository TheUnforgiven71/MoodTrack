package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.MoodEntry
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

data class TopMomentItem(
    val id: Long,
    val date: LocalDate,
    val dateLabel: String,
    val score: Int,
    val emoji: String,
    val contextLabel: String,
    val note: String
)

data class MonthlySummaryData(
    val yearMonth: YearMonth,
    val monthLabel: String,
    val entryCount: Int,
    val loggedDays: Int,
    val daysInMonth: Int,
    val avgScore: Double?,
    val deltaAvg: Double?,
    val topMoments: List<TopMomentItem>,
    val topContexts: List<String>
)

private val MONTHLY_DATE_FORMATTER_FR: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)
private val MONTHLY_DATE_FORMATTER_EN: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlySummaryCard(
    entries: List<MoodEntry>,
    moods: List<CustomMoodItem>,
    isFrench: Boolean,
    hapticsEnabled: Boolean,
    onOpenDateInHistory: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val zone = remember { ZoneId.systemDefault() }
    val locale = remember(isFrench) { if (isFrench) Locale.FRENCH else Locale.ENGLISH }
    val currentMonth = remember(zone) { YearMonth.now(zone) }
    var displayedMonth by remember { mutableStateOf(currentMonth) }
    val isCurrentMonth = displayedMonth == currentMonth

    val moodEmojiByScore = remember(moods) { moods.associate { it.score to it.emoji } }
    val dateFormatter = if (isFrench) MONTHLY_DATE_FORMATTER_FR else MONTHLY_DATE_FORMATTER_EN

    val data = remember(entries, moodEmojiByScore, displayedMonth, locale, zone) {
        val parsed = entries.mapNotNull { entry ->
            runCatching {
                val zdt = Instant.parse(entry.date).atZone(zone)
                entry to zdt
            }.getOrNull()
        }
        val monthEntries = parsed.filter { YearMonth.from(it.second.toLocalDate()) == displayedMonth }
        val prevMonth = displayedMonth.minusMonths(1)
        val prevEntries = parsed.filter { YearMonth.from(it.second.toLocalDate()) == prevMonth }

        val monthName = displayedMonth.month.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.titlecase(locale) }
        val monthLabel = "$monthName ${displayedMonth.year}"

        val avg = monthEntries.takeIf { it.isNotEmpty() }?.map { it.first.score }?.average()
        val prevAvg = prevEntries.takeIf { it.isNotEmpty() }?.map { it.first.score }?.average()
        val delta = if (avg != null && prevAvg != null) avg - prevAvg else null
        val loggedDays = monthEntries.map { it.second.toLocalDate() }.distinct().size

        val topMoments = monthEntries
            .sortedWith(
                compareByDescending<Pair<MoodEntry, java.time.ZonedDateTime>> { it.first.score }
                    .thenByDescending { it.first.note.isNotBlank() }
                    .thenByDescending { it.second }
            )
            .take(3)
            .map { (entry, zdt) ->
                val ctx = listOf(entry.activity, entry.people, entry.place)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                TopMomentItem(
                    id = entry.id,
                    date = zdt.toLocalDate(),
                    dateLabel = zdt.format(dateFormatter),
                    score = entry.score,
                    emoji = moodEmojiByScore[entry.score] ?: "🙂",
                    contextLabel = ctx,
                    note = entry.note
                )
            }

        val topContexts = buildList {
            monthEntries.forEach { (e, _) ->
                if (e.activity.isNotBlank()) add(e.activity.trim())
                if (e.people.isNotBlank()) add(e.people.trim())
                if (e.place.isNotBlank()) add(e.place.trim())
            }
        }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }

        MonthlySummaryData(
            yearMonth = displayedMonth,
            monthLabel = monthLabel,
            entryCount = monthEntries.size,
            loggedDays = loggedDays,
            daysInMonth = displayedMonth.lengthOfMonth(),
            avgScore = avg,
            deltaAvg = delta,
            topMoments = topMoments,
            topContexts = topContexts
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_summary_card"),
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.monthly_summary_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = data.monthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.minusMonths(1) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = stringResource(R.string.monthly_summary_prev_month),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!isCurrentMonth) displayedMonth = displayedMonth.plusMonths(1)
                        },
                        enabled = !isCurrentMonth
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.monthly_summary_next_month),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val subject = context.getString(R.string.share_monthly_title, data.monthLabel)
                            shareTextReport(context, subject, buildMonthlyShareText(context, data, isFrench))
                        },
                        enabled = data.entryCount > 0,
                        modifier = Modifier.testTag("share_monthly_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.share_report),
                            tint = if (data.entryCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (data.entryCount == 0) {
                Text(
                    text = stringResource(R.string.monthly_summary_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", data.avgScore ?: 0.0)} / 10",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        data.deltaAvg?.let { delta ->
                            val formatted = String.format(Locale.US, "%.1f", abs(delta))
                            val (txt, icon, col) = when {
                                delta >= 0.15 -> Triple("+$formatted", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF059669))
                                delta <= -0.15 -> Triple("-$formatted", Icons.AutoMirrored.Filled.TrendingDown, Color(0xFFD97706))
                                else -> Triple("=", Icons.AutoMirrored.Filled.TrendingFlat, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = col.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(12.dp))
                                    Text(txt, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = col)
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.monthly_summary_days, data.loggedDays, data.daysInMonth),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { (data.loggedDays.toFloat() / data.daysInMonth.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                if (data.topContexts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.monthly_summary_top_contexts),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            data.topContexts.forEach { ctx ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = ctx,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (data.topMoments.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.monthly_summary_top_moments),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        data.topMoments.forEach { moment ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenDateInHistory(moment.date)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = moment.emoji, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${moment.score}/10",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = moment.dateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val secondary = moment.note.ifBlank { moment.contextLabel }
                                        if (secondary.isNotBlank()) {
                                            Text(
                                                text = secondary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontStyle = if (moment.note.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.view_in_history),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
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
