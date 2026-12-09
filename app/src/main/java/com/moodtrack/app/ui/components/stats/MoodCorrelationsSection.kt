package com.moodtrack.app.ui.components.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.ContextAndNoteAnalysis
import com.moodtrack.app.data.ContextComboStat
import com.moodtrack.app.data.ContextComparison
import com.moodtrack.app.data.ContextTone
import com.moodtrack.app.data.NoteContextSnapshot
import com.moodtrack.app.data.TagCorrelationStat
import java.util.Locale

@Composable
fun CorrelationSection(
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
                            text = formatCorrelationScore(shownAvg, item.avg, item.count, isWeighted, rawShort),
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
fun CombinedContextsCorrelationSection(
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
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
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
            val rawShort = stringResource(R.string.correlations_raw_short)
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

            val visibleCombos = if (showAllCombos) analysis.combos else analysis.combos.take(5)
            visibleCombos.forEach { combo ->
                val isBest = activeComparison?.best?.key == combo.key
                val isSelectedContrast = activeComparison?.contrast?.key == combo.key &&
                    selectedContrastKey == combo.key
                val barColor = toneColor(combo.tone)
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
                                text = formatCorrelationScore(comboScore, combo.avgScore, combo.count, analysis.isWeighted, rawShort),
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
fun NotesCorrelationSection(
    analysis: ContextAndNoteAnalysis
) {
    val rawShort = stringResource(R.string.correlations_raw_short)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Notes,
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
                    val accent = toneColor(kw.tone)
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
                    NoteSnapshotCard(
                        label = stringResource(R.string.notes_brightest_label),
                        snapshot = brightest,
                        accent = Color(0xFF059669),
                        containerTint = Color(0xFF10B981)
                    )
                    NoteSnapshotCard(
                        label = stringResource(R.string.notes_toughest_label),
                        snapshot = toughest,
                        accent = Color(0xFFD97706),
                        containerTint = Color(0xFFD97706)
                    )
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
private fun NoteSnapshotCard(
    label: String,
    snapshot: NoteContextSnapshot,
    accent: Color,
    containerTint: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerTint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, containerTint.copy(alpha = 0.3f)),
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
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = "${snapshot.score}/10",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            if (snapshot.contextLabel.isNotBlank()) {
                Text(
                    text = snapshot.contextLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "“${snapshot.note}”",
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun toneColor(tone: ContextTone): Color = when (tone) {
    ContextTone.POSITIVE -> Color(0xFF10B981)
    ContextTone.BALANCED -> Color(0xFF3B82F6)
    ContextTone.CHALLENGING -> Color(0xFFE11D48)
}

private fun formatCorrelationScore(
    shownScore: Double,
    rawScore: Double,
    count: Int,
    isWeighted: Boolean,
    rawShort: String
): String {
    return if (isWeighted) {
        String.format(Locale.US, "%.1f/10 (%s %.1f · %dx)", shownScore, rawShort, rawScore, count)
    } else {
        String.format(Locale.US, "%.1f/10 (%dx)", shownScore, count)
    }
}
