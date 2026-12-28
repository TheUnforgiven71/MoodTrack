package com.moodtrack.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private val PREDICTION_DATE_LABEL_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

enum class PredictionConfidence {
    LOW,
    MEDIUM,
    HIGH
}

data class ContextDriver(
    val phrase: String,
    val tagsLine: String,
    val avgScore: Double,
    val count: Int,
    val isWeekdaySpecific: Boolean
)

data class DayPrediction(
    val dateIsoDay: String,
    val dayOfWeekIndex: Int, // 0 = Monday .. 6 = Sunday
    val dayLabelShort: String,
    val dayLabelFull: String,
    val dateLabel: String,
    val predictedScore: Double,
    val weekdayAvg: Double?,
    val weekdayCount: Int,
    val lowRate: Double,
    val isLowRisk: Boolean,
    val confidence: PredictionConfidence,
    val drivers: List<ContextDriver>,
    val counterbalance: ContextDriver?,
    val explanation: String
)

data class MoodPredictionAnalysis(
    val upcomingDays: List<DayPrediction>,
    val lowRiskDays: List<DayPrediction>,
    val hasEnoughData: Boolean,
    val globalAvg: Double,
    val analyzedCount: Int
)

object MoodPredictionEngine {

    private const val MIN_ENTRIES_FOR_PREDICTIONS = 5
    private const val RECENCY_HALF_LIFE_DAYS = 21.0
    private const val RECENCY_FLOOR = 0.25
    private const val PRIOR_WEIGHT_WEEKDAY = 2.0
    private const val PRIOR_WEIGHT_COMBO = 2.0

    private fun fmt(v: Double): String {
        val tenths = (v * 10.0).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else String.format(Locale.US, "%.1f", tenths / 10.0)
    }

    private fun recencyWeight(entryMillis: Long, referenceMillis: Long): Double {
        val ageDays = (referenceMillis - entryMillis).coerceAtLeast(0L).toDouble() / 86_400_000.0
        return RECENCY_FLOOR + (1.0 - RECENCY_FLOOR) * 0.5.pow(ageDays / RECENCY_HALF_LIFE_DAYS)
    }

    private data class ParsedEntry(
        val entry: MoodEntry,
        val millis: Long,
        val localDate: LocalDate,
        val dowIndex: Int // 0 = Mon .. 6 = Sun
    )

    private data class ComboAggregate(
        val key: String,
        val people: String,
        val activity: String,
        val place: String,
        val avgScore: Double,
        val weightedScore: Double,
        val count: Int
    )

    fun analyze(
        entries: List<MoodEntry>,
        isFrench: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone)
    ): MoodPredictionAnalysis {
        val parsed = entries.mapNotNull { entry ->
            runCatching {
                val instant = Instant.parse(entry.date)
                val zdt = instant.atZone(zone)
                ParsedEntry(
                    entry = entry,
                    millis = instant.toEpochMilli(),
                    localDate = zdt.toLocalDate(),
                    dowIndex = zdt.dayOfWeek.value - 1
                )
            }.getOrNull()
        }

        if (parsed.size < MIN_ENTRIES_FOR_PREDICTIONS) {
            return MoodPredictionAnalysis(
                upcomingDays = emptyList(),
                lowRiskDays = emptyList(),
                hasEnoughData = false,
                globalAvg = if (parsed.isEmpty()) 0.0 else parsed.map { it.entry.score }.average(),
                analyzedCount = parsed.size
            )
        }

        val referenceMillis = parsed.maxOf { it.millis }
        val weights = parsed.map { recencyWeight(it.millis, referenceMillis) }

        var globalWeightedSum = 0.0
        var globalWeightTotal = 0.0
        parsed.forEachIndexed { idx, item ->
            val w = weights[idx]
            globalWeightedSum += item.entry.score * w
            globalWeightTotal += w
        }
        val globalAvg = if (globalWeightTotal > 0.0) {
            globalWeightedSum / globalWeightTotal
        } else {
            parsed.map { it.entry.score }.average()
        }

        // Global multi-tag context aggregates (tagCount >= 2)
        val globalComboMap = linkedMapOf<String, MutableList<Pair<ParsedEntry, Double>>>()
        parsed.forEachIndexed { idx, item ->
            val people = item.entry.people.trim()
            val activity = item.entry.activity.trim()
            val place = item.entry.place.trim()
            val tagCount = (if (people.isNotEmpty()) 1 else 0) +
                (if (activity.isNotEmpty()) 1 else 0) +
                (if (place.isNotEmpty()) 1 else 0)
            if (tagCount >= 2) {
                val key = "$people|$activity|$place"
                globalComboMap.getOrPut(key) { mutableListOf() }.add(item to weights[idx])
            }
        }

        val globalCombos = globalComboMap.mapValues { (key, list) ->
            val first = list.first().first.entry
            val rawAvg = list.map { it.first.entry.score }.average()
            var wSum = 0.0
            var wTot = 0.0
            list.forEach { (p, w) ->
                wSum += p.entry.score * w
                wTot += w
            }
            val shrunk = (wSum + PRIOR_WEIGHT_COMBO * globalAvg) / (wTot + PRIOR_WEIGHT_COMBO)
            ComboAggregate(
                key = key,
                people = first.people.trim(),
                activity = first.activity.trim(),
                place = first.place.trim(),
                avgScore = rawAvg,
                weightedScore = shrunk,
                count = list.size
            )
        }

        val bestGlobalCounterbalance = globalCombos.values
            .filter { it.count >= 2 && it.avgScore >= 6.8 }
            .maxByOrNull { it.weightedScore }
            ?.let { combo ->
                ContextDriver(
                    phrase = ContextCorrelationEngine.formatContextPhrase(
                        combo.people,
                        combo.activity,
                        combo.place,
                        isFrench
                    ),
                    tagsLine = listOf(combo.people, combo.activity, combo.place)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    avgScore = combo.avgScore,
                    count = combo.count,
                    isWeekdaySpecific = false
                )
            }

        val locale = if (isFrench) Locale.FRENCH else Locale.ENGLISH
        val dateLabelFormatter = PREDICTION_DATE_LABEL_FORMATTER
        val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        // Group entries by DayOfWeek index (0 = Mon .. 6 = Sun)
        val indexedByDow = (0..6).associateWith { dow ->
            parsed.mapIndexedNotNull { idx, item ->
                if (item.dowIndex == dow) item to weights[idx] else null
            }
        }

        val upcomingDays = (1..7).map { offset ->
            val targetDate = today.plusDays(offset.toLong())
            val dow = targetDate.dayOfWeek.value - 1
            val dayShort = targetDate.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                .replaceFirstChar { it.uppercase(locale) }
            val dayFull = targetDate.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                .replaceFirstChar { it.uppercase(locale) }
            val dateLabel = targetDate.format(dateLabelFormatter)
            val dateIso = targetDate.format(isoFormatter)

            val dowItems = indexedByDow[dow].orEmpty()
            val dowCount = dowItems.size

            if (dowCount == 0) {
                return@map DayPrediction(
                    dateIsoDay = dateIso,
                    dayOfWeekIndex = dow,
                    dayLabelShort = dayShort,
                    dayLabelFull = dayFull,
                    dateLabel = dateLabel,
                    predictedScore = globalAvg,
                    weekdayAvg = null,
                    weekdayCount = 0,
                    lowRate = 0.0,
                    isLowRisk = false,
                    confidence = PredictionConfidence.LOW,
                    drivers = emptyList(),
                    counterbalance = bestGlobalCounterbalance,
                    explanation = ""
                )
            }

            var dowWSum = 0.0
            var dowWTot = 0.0
            dowItems.forEach { (item, w) ->
                dowWSum += item.entry.score * w
                dowWTot += w
            }
            val rawDowAvg = dowItems.map { it.first.entry.score }.average()
            val weightedDowAvg = if (dowWTot > 0.0) dowWSum / dowWTot else rawDowAvg
            val smoothedDowAvg = (dowWTot * weightedDowAvg + PRIOR_WEIGHT_WEEKDAY * globalAvg) /
                (dowWTot + PRIOR_WEIGHT_WEEKDAY)
            val lowRate = dowItems.count { it.first.entry.score <= 5 }.toDouble() / dowCount

            // Identify recurring context drivers on this weekday
            val dowComboMap = linkedMapOf<String, MutableList<ParsedEntry>>()
            dowItems.forEach { (item, _) ->
                val p = item.entry.people.trim()
                val a = item.entry.activity.trim()
                val pl = item.entry.place.trim()
                val tagCount = (if (p.isNotEmpty()) 1 else 0) +
                    (if (a.isNotEmpty()) 1 else 0) +
                    (if (pl.isNotEmpty()) 1 else 0)
                if (tagCount >= 2) {
                    dowComboMap.getOrPut("$p|$a|$pl") { mutableListOf() }.add(item)
                }
            }

            val comboDrivers = dowComboMap.entries.mapNotNull { (key, list) ->
                val globalMatch = globalCombos[key]
                val dowComboAvg = list.map { it.entry.score }.average()
                val dowComboCount = list.size
                val globalComboCount = globalMatch?.count ?: dowComboCount
                val globalComboAvg = globalMatch?.avgScore ?: dowComboAvg

                val isRecurringHere = dowComboCount >= 2
                val isGloballyRecurring = globalComboCount >= 2
                val effectiveAvg = if (isRecurringHere) dowComboAvg else (dowComboAvg + globalComboAvg) / 2.0
                val isLowLeaning = effectiveAvg < 6.0 || effectiveAvg <= globalAvg - 0.6

                if ((isRecurringHere || isGloballyRecurring) && isLowLeaning) {
                    val sample = list.first().entry
                    val p = sample.people.trim()
                    val a = sample.activity.trim()
                    val pl = sample.place.trim()
                    ContextDriver(
                        phrase = ContextCorrelationEngine.formatContextPhrase(p, a, pl, isFrench),
                        tagsLine = listOf(p, a, pl).filter { it.isNotBlank() }.joinToString(" · "),
                        avgScore = if (isRecurringHere) dowComboAvg else globalComboAvg,
                        count = if (isRecurringHere) dowComboCount else globalComboCount,
                        isWeekdaySpecific = isRecurringHere
                    )
                } else {
                    null
                }
            }.sortedWith(
                compareByDescending<ContextDriver> { it.isWeekdaySpecific }
                    .thenBy { it.avgScore }
                    .thenByDescending { it.count }
            )

            // Fallback to single-tag drivers on this weekday if no multi-tag driver matched
            val finalDrivers = if (comboDrivers.isNotEmpty()) {
                comboDrivers.take(2)
            } else {
                val singleTagBuckets = linkedMapOf<String, MutableList<Int>>()
                dowItems.forEach { (item, _) ->
                    listOf(
                        item.entry.people.trim(),
                        item.entry.activity.trim(),
                        item.entry.place.trim()
                    ).filter { it.isNotEmpty() }.forEach { tag ->
                        singleTagBuckets.getOrPut(tag) { mutableListOf() }.add(item.entry.score)
                    }
                }
                singleTagBuckets.entries.mapNotNull { (tag, scores) ->
                    val avg = scores.average()
                    if (scores.size >= 2 && (avg < 6.0 || avg <= globalAvg - 0.6)) {
                        ContextDriver(
                            phrase = tag,
                            tagsLine = tag,
                            avgScore = avg,
                            count = scores.size,
                            isWeekdaySpecific = true
                        )
                    } else {
                        null
                    }
                }.sortedWith(
                    compareBy<ContextDriver> { it.avgScore }
                        .thenByDescending { it.count }
                ).take(2)
            }

            val predictedScore = if (finalDrivers.isNotEmpty()) {
                val driverMean = finalDrivers.map { it.avgScore }.average()
                (0.65 * smoothedDowAvg + 0.35 * driverMean).coerceIn(1.0, 10.0)
            } else {
                smoothedDowAvg.coerceIn(1.0, 10.0)
            }

            val hasGlobalLowCombo = finalDrivers.any { !it.isWeekdaySpecific && it.count >= 2 && it.avgScore <= 5.5 }
            val eligibleSample = dowCount >= 2 || (dowCount == 1 && hasGlobalLowCombo)
            val isLowRisk = eligibleSample && (
                predictedScore <= 5.8 ||
                    ((globalAvg - predictedScore) >= 0.75 && predictedScore < 6.8) ||
                    (lowRate >= 0.5 && dowCount >= 2 && predictedScore < 6.5) ||
                    (finalDrivers.isNotEmpty() && predictedScore < 6.2 && finalDrivers.first().avgScore <= 5.5)
                )

            val confidence = when {
                dowCount >= 4 && finalDrivers.any { it.count >= 2 } -> PredictionConfidence.HIGH
                dowCount >= 2 -> PredictionConfidence.MEDIUM
                else -> PredictionConfidence.LOW
            }

            val explanation = if (finalDrivers.isNotEmpty()) {
                val lead = finalDrivers.first()
                if (isFrench) {
                    "Les ${dayFull.lowercase(locale)}s tournent autour de ${fmt(rawDowAvg)}/10 (${dowCount}x) — souvent lié à ${lead.tagsLine} (${fmt(lead.avgScore)}/10 · ${lead.count}x)."
                } else {
                    "${dayFull}s average ${fmt(rawDowAvg)}/10 (${dowCount}x) — recurring pattern: ${lead.phrase} (${fmt(lead.avgScore)}/10 · ${lead.count}x)."
                }
            } else {
                val pctLow = (lowRate * 100.0).roundToInt()
                if (isFrench) {
                    "Les ${dayFull.lowercase(locale)}s sont souvent plus bas (${fmt(rawDowAvg)}/10 sur $dowCount saisie(s), $pctLow% d'humeurs basses)."
                } else {
                    "${dayFull}s tend to dip (${fmt(rawDowAvg)}/10 across $dowCount entries, $pctLow% low moods)."
                }
            }

            DayPrediction(
                dateIsoDay = dateIso,
                dayOfWeekIndex = dow,
                dayLabelShort = dayShort,
                dayLabelFull = dayFull,
                dateLabel = dateLabel,
                predictedScore = predictedScore,
                weekdayAvg = rawDowAvg,
                weekdayCount = dowCount,
                lowRate = lowRate,
                isLowRisk = isLowRisk,
                confidence = confidence,
                drivers = finalDrivers,
                counterbalance = bestGlobalCounterbalance,
                explanation = explanation
            )
        }

        val lowRiskDays = upcomingDays
            .filter { it.isLowRisk }
            .sortedBy { it.predictedScore }

        return MoodPredictionAnalysis(
            upcomingDays = upcomingDays,
            lowRiskDays = lowRiskDays,
            hasEnoughData = true,
            globalAvg = globalAvg,
            analyzedCount = parsed.size
        )
    }
}
