package com.moodtrack.app.ui.components.stats

import com.moodtrack.app.data.MoodEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class ComparisonBasis {
    YESTERDAY,
    PREV_WEEK,
    PREV_MONTH,
    PREV_30_DAYS,
    PREV_CUSTOM_RANGE,
    LAST_7_VS_PREV_7
}

data class PeriodComparisonResult(
    val basis: ComparisonBasis,
    val currentAvg: Double?,
    val previousAvg: Double?,
    val deltaAvg: Double?,
    val currentCount: Int,
    val previousCount: Int,
    val deltaCount: Int
)

fun computePeriodComparison(
    parsedEntries: List<Pair<MoodEntry, ZonedDateTime>>,
    currentFiltered: List<Pair<MoodEntry, ZonedDateTime>>,
    timeFilter: EvolutionTimeFilter,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    zone: ZoneId
): PeriodComparisonResult {
    val today = LocalDate.now(zone)

    val (basis, currentWindow, previousWindow) = when (timeFilter) {
        EvolutionTimeFilter.TODAY -> {
            val yesterday = today.minusDays(1)
            Triple(
                ComparisonBasis.YESTERDAY,
                currentFiltered,
                parsedEntries.filter { it.second.toLocalDate() == yesterday }
            )
        }
        EvolutionTimeFilter.THIS_WEEK -> {
            val startOfWeek = today.with(DayOfWeek.MONDAY)
            val prevStart = startOfWeek.minusWeeks(1)
            val prevEnd = startOfWeek.minusDays(1)
            Triple(
                ComparisonBasis.PREV_WEEK,
                currentFiltered,
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(prevStart) && !d.isAfter(prevEnd)
                }
            )
        }
        EvolutionTimeFilter.THIS_MONTH -> {
            val startOfMonth = today.withDayOfMonth(1)
            val prevStart = startOfMonth.minusMonths(1)
            val prevEnd = startOfMonth.minusDays(1)
            Triple(
                ComparisonBasis.PREV_MONTH,
                currentFiltered,
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(prevStart) && !d.isAfter(prevEnd)
                }
            )
        }
        EvolutionTimeFilter.LAST_30 -> {
            val currentStart = today.minusDays(30)
            val prevEnd = currentStart.minusDays(1)
            val prevStart = prevEnd.minusDays(30)
            Triple(
                ComparisonBasis.PREV_30_DAYS,
                currentFiltered,
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(prevStart) && !d.isAfter(prevEnd)
                }
            )
        }
        EvolutionTimeFilter.CUSTOM -> {
            val spanDays = ChronoUnit.DAYS.between(customStartDate, customEndDate).coerceAtLeast(0L) + 1L
            val prevEnd = customStartDate.minusDays(1)
            val prevStart = prevEnd.minusDays(spanDays - 1L)
            Triple(
                ComparisonBasis.PREV_CUSTOM_RANGE,
                currentFiltered,
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(prevStart) && !d.isAfter(prevEnd)
                }
            )
        }
        EvolutionTimeFilter.ALL -> {
            val last7Start = today.minusDays(6)
            val prev7End = last7Start.minusDays(1)
            val prev7Start = prev7End.minusDays(6)
            Triple(
                ComparisonBasis.LAST_7_VS_PREV_7,
                parsedEntries.filter { !it.second.toLocalDate().isBefore(last7Start) },
                parsedEntries.filter {
                    val d = it.second.toLocalDate()
                    !d.isBefore(prev7Start) && !d.isAfter(prev7End)
                }
            )
        }
    }

    val currentAvg = currentWindow.takeIf { it.isNotEmpty() }?.map { it.first.score }?.average()
    val previousAvg = previousWindow.takeIf { it.isNotEmpty() }?.map { it.first.score }?.average()
    val deltaAvg = if (currentAvg != null && previousAvg != null) currentAvg - previousAvg else null

    return PeriodComparisonResult(
        basis = basis,
        currentAvg = currentAvg,
        previousAvg = previousAvg,
        deltaAvg = deltaAvg,
        currentCount = currentWindow.size,
        previousCount = previousWindow.size,
        deltaCount = currentWindow.size - previousWindow.size
    )
}
