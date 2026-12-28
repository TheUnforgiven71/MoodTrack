package com.moodtrack.app.ui.components.stats

import android.content.Context
import android.content.Intent
import com.moodtrack.app.R
import com.moodtrack.app.data.MoodSummaryResult
import java.util.Locale
import kotlin.math.abs

fun shareTextReport(context: Context, subject: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_report_chooser))
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(chooser) }
}

fun buildWeeklyShareText(
    context: Context,
    summary: MoodSummaryResult,
    isFrench: Boolean
): String {
    val lines = mutableListOf<String>()
    lines.add(context.getString(R.string.share_weekly_title))
    lines.add("────────────────")
    lines.add(summary.sentence)
    summary.metrics?.let { m ->
        val avg = String.format(Locale.US, "%.1f", m.avg7d)
        val deltaStr = m.deltaVsPrev7d?.let { d ->
            val sign = if (d >= 0) "+" else "-"
            " ($sign${String.format(Locale.US, "%.1f", abs(d))})"
        }.orEmpty()
        if (isFrench) {
            lines.add("Moyenne : $avg/10$deltaStr · ${m.activeDays7d}/7 j · ${m.entryCount7d} saisies")
            lines.add("Meilleur : ${m.bestScore7d}/10 (${m.bestDayLabel7d}) · Minimum : ${m.lowScore7d}/10")
            m.topContext7d?.let { lines.add("Contexte favori : $it") }
        } else {
            lines.add("Average: $avg/10$deltaStr · ${m.activeDays7d}/7 days · ${m.entryCount7d} logs")
            lines.add("Best: ${m.bestScore7d}/10 (${m.bestDayLabel7d}) · Low: ${m.lowScore7d}/10")
            m.topContext7d?.let { lines.add("Top context: $it") }
        }
    }
    lines.add("")
    lines.add("#MoodTrack")
    return lines.joinToString("\n")
}

fun buildMonthlyShareText(
    context: Context,
    data: MonthlySummaryData,
    isFrench: Boolean
): String {
    val lines = mutableListOf<String>()
    lines.add(context.getString(R.string.share_monthly_title, data.monthLabel))
    lines.add("────────────────")
    val avg = data.avgScore?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
    val deltaStr = data.deltaAvg?.let { d ->
        val sign = if (d >= 0) "+" else "-"
        " ($sign${String.format(Locale.US, "%.1f", abs(d))})"
    }.orEmpty()
    if (isFrench) {
        lines.add("Moyenne : $avg/10$deltaStr · ${data.loggedDays}/${data.daysInMonth} j · ${data.entryCount} saisies")
        if (data.topContexts.isNotEmpty()) {
            lines.add("Contextes favoris : ${data.topContexts.joinToString(", ")}")
        }
        if (data.topMoments.isNotEmpty()) {
            lines.add("")
            lines.add("Meilleurs moments :")
            data.topMoments.forEach { moment ->
                val snippet = moment.note.takeIf { it.isNotBlank() }?.let { " — \"${it.take(80)}\"" }.orEmpty()
                lines.add("• ${moment.emoji} ${moment.score}/10 (${moment.dateLabel})$snippet")
            }
        }
    } else {
        lines.add("Average: $avg/10$deltaStr · ${data.loggedDays}/${data.daysInMonth} days · ${data.entryCount} logs")
        if (data.topContexts.isNotEmpty()) {
            lines.add("Favorite contexts: ${data.topContexts.joinToString(", ")}")
        }
        if (data.topMoments.isNotEmpty()) {
            lines.add("")
            lines.add("Top moments:")
            data.topMoments.forEach { moment ->
                val snippet = moment.note.takeIf { it.isNotBlank() }?.let { " — \"${it.take(80)}\"" }.orEmpty()
                lines.add("• ${moment.emoji} ${moment.score}/10 (${moment.dateLabel})$snippet")
            }
        }
    }
    lines.add("")
    lines.add("#MoodTrack")
    return lines.joinToString("\n")
}
