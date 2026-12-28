package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.MoodSummaryResult
import com.moodtrack.app.data.MoodSummaryTone
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnrichedWeeklySummaryCard(
    summary: MoodSummaryResult,
    isFrench: Boolean = false,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val (summaryBg, summaryBorder, summaryAccent) = when (summary.tone) {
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = summaryBg),
        border = BorderStroke(1.dp, summaryBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.summary_7d_title).uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = summaryAccent,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        val delta = summary.metrics?.deltaVsPrev7d
                        if (delta != null) {
                            val formattedDelta = String.format(Locale.US, "%.1f", abs(delta))
                            val (deltaText, deltaIcon, deltaColor) = when {
                                delta >= 0.15 -> Triple(
                                    stringResource(R.string.summary_7d_delta_up, formattedDelta),
                                    Icons.AutoMirrored.Filled.TrendingUp,
                                    Color(0xFF059669)
                                )
                                delta <= -0.15 -> Triple(
                                    stringResource(R.string.summary_7d_delta_down, "-$formattedDelta"),
                                    Icons.AutoMirrored.Filled.TrendingDown,
                                    Color(0xFFD97706)
                                )
                                else -> Triple(
                                    stringResource(R.string.summary_7d_delta_flat),
                                    Icons.AutoMirrored.Filled.TrendingFlat,
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = deltaColor.copy(alpha = 0.14f),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = deltaIcon,
                                        contentDescription = null,
                                        tint = deltaColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = deltaText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = deltaColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = summary.sentence,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (summary.metrics != null) {
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shareTextReport(
                                context = context,
                                subject = context.getString(R.string.share_weekly_title),
                                body = buildWeeklyShareText(context, summary, isFrench)
                            )
                        },
                        modifier = Modifier.testTag("share_weekly_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.share_report),
                            tint = summaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            summary.metrics?.let { metrics ->
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryMetricPill(text = stringResource(R.string.summary_7d_active_days, metrics.activeDays7d))
                    SummaryMetricPill(text = stringResource(R.string.summary_7d_entries, metrics.entryCount7d))
                    SummaryMetricPill(
                        text = stringResource(R.string.summary_7d_best, metrics.bestScore7d, metrics.bestDayLabel7d)
                    )
                    SummaryMetricPill(text = stringResource(R.string.summary_7d_low, metrics.lowScore7d))
                    metrics.topContext7d?.let { ctx ->
                        SummaryMetricPill(text = "★ $ctx")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricPill(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PeriodDeltaBadge(
    comparison: PeriodComparisonResult,
    modifier: Modifier = Modifier
) {
    val basisLabel = when (comparison.basis) {
        ComparisonBasis.YESTERDAY -> stringResource(R.string.compare_vs_yesterday)
        ComparisonBasis.PREV_WEEK -> stringResource(R.string.compare_vs_prev_week)
        ComparisonBasis.PREV_MONTH -> stringResource(R.string.compare_vs_prev_month)
        ComparisonBasis.PREV_30_DAYS -> stringResource(R.string.compare_vs_prev_30)
        ComparisonBasis.PREV_CUSTOM_RANGE -> stringResource(R.string.compare_vs_prev_range)
        ComparisonBasis.LAST_7_VS_PREV_7 -> stringResource(R.string.compare_last_7_vs_prev_7)
    }

    val delta = comparison.deltaAvg
    if (delta == null) {
        Text(
            text = stringResource(R.string.compare_no_prev_data),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    val absFormatted = String.format(Locale.US, "%.1f", abs(delta))
    val (deltaText, icon, color) = when {
        delta >= 0.15 -> Triple("+$absFormatted", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF059669))
        delta <= -0.15 -> Triple("-$absFormatted", Icons.AutoMirrored.Filled.TrendingDown, Color(0xFFD97706))
        else -> Triple("=", Icons.AutoMirrored.Filled.TrendingFlat, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = color.copy(alpha = 0.14f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    maxLines = 1
                )
            }
        }
        Text(
            text = basisLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StreakGoalCard(
    currentStreak: Int,
    streakGoalDays: Int,
    isFrench: Boolean,
    periodComparison: PeriodComparisonResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = if (isFrench) "j" else "d"
    val safeGoal = streakGoalDays.coerceAtLeast(1)
    val fraction = (currentStreak.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val pct = (fraction * 100f).toInt()
    val reached = currentStreak >= safeGoal
    val remaining = (safeGoal - currentStreak).coerceAtLeast(0)

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("streak_goal_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (reached) Icons.Default.EmojiEvents else Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (reached) MaterialTheme.colorScheme.primary else Color(0xFFD97706),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.streak_goal_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (reached) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color(0xFFF59E0B).copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.streak_goal_progress, currentStreak, safeGoal, unit) + " · $pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (reached) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFFD97706),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (reached) MaterialTheme.colorScheme.primary else Color(0xFFD97706),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (reached) {
                        stringResource(R.string.streak_goal_reached)
                    } else {
                        "${stringResource(R.string.streak_goal_remaining, remaining, unit)} · ${stringResource(R.string.streak_goal_hint)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val volText = when {
                    periodComparison.previousCount == 0 -> null
                    periodComparison.deltaCount > 0 -> stringResource(R.string.compare_count_delta_pos, periodComparison.deltaCount)
                    periodComparison.deltaCount < 0 -> stringResource(R.string.compare_count_delta_neg, periodComparison.deltaCount)
                    else -> stringResource(R.string.compare_count_delta_flat)
                }
                if (volText != null) {
                    Text(
                        text = volText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
