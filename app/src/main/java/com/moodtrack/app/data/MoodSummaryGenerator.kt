package com.moodtrack.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

enum class MoodSummaryTone {
    POSITIVE,
    BALANCED,
    CHALLENGING,
    NEUTRAL
}

data class MoodSummaryMetrics(
    val entryCount7d: Int,
    val activeDays7d: Int,
    val avg7d: Double,
    val prevAvg7d: Double?,
    val deltaVsPrev7d: Double?,
    val bestScore7d: Int,
    val bestDayLabel7d: String,
    val lowScore7d: Int,
    val topContext7d: String?
)

data class MoodSummaryResult(
    val sentence: String,
    val tone: MoodSummaryTone,
    val metrics: MoodSummaryMetrics? = null
)

private enum class TagKind {
    ACTIVITY,
    PEOPLE,
    PLACE
}

private data class SummaryTagStat(
    val kind: TagKind,
    val label: String,
    val avg: Double,
    val count: Int
)

object MoodSummaryGenerator {

    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    private const val FOURTEEN_DAYS_MS = 14L * 24L * 60L * 60L * 1000L

    private fun fmt(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    private fun toneForScore(avg: Double): MoodSummaryTone = when {
        avg >= 6.8 -> MoodSummaryTone.POSITIVE
        avg >= 4.5 -> MoodSummaryTone.BALANCED
        else -> MoodSummaryTone.CHALLENGING
    }

    fun generate7DaySummary(
        entries: List<MoodEntry>,
        isFrench: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): MoodSummaryResult {
        val base = generate7DaySummaryInternal(entries, isFrench, nowMillis, zone)
        val metrics = compute7DayMetrics(entries, isFrench, nowMillis, zone)
        return base.copy(metrics = metrics)
    }

    private fun compute7DayMetrics(
        entries: List<MoodEntry>,
        isFrench: Boolean,
        nowMillis: Long,
        zone: ZoneId
    ): MoodSummaryMetrics? {
        if (entries.isEmpty()) return null
        val start7d = nowMillis - SEVEN_DAYS_MS
        val start14d = nowMillis - FOURTEEN_DAYS_MS

        val parsed = entries.mapNotNull { entry ->
            runCatching {
                val instant = Instant.parse(entry.date)
                Triple(entry, instant.toEpochMilli(), instant.atZone(zone))
            }.getOrNull()
        }
        val recent7d = parsed.filter { it.second in start7d..(nowMillis + 86_400_000L) }
        if (recent7d.isEmpty()) return null

        val prev7d = parsed.filter { it.second in start14d until start7d }
        val avg7d = recent7d.map { it.first.score }.average()
        val prevAvg7d = prev7d.takeIf { it.isNotEmpty() }?.map { it.first.score }?.average()
        val delta = prevAvg7d?.let { avg7d - it }

        val bestTriple = recent7d.maxByOrNull { it.first.score }!!
        val lowScore = recent7d.minOf { it.first.score }
        val locale = if (isFrench) Locale.FRENCH else Locale.ENGLISH
        val bestDayLabel = bestTriple.third.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            .replace(".", "")

        val topContext = buildList {
            recent7d.forEach { (e, _, _) ->
                if (e.activity.isNotBlank()) add(e.activity.trim() to e.score)
                if (e.people.isNotBlank()) add(e.people.trim() to e.score)
                if (e.place.isNotBlank()) add(e.place.trim() to e.score)
            }
        }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, list) -> list.average() to list.size }
            .maxWithOrNull(compareBy<Map.Entry<String, Pair<Double, Int>>> { it.value.first }.thenBy { it.value.second })
            ?.key

        val activeDays = recent7d.map { it.third.toLocalDate() }.distinct().size
        return MoodSummaryMetrics(
            entryCount7d = recent7d.size,
            activeDays7d = activeDays,
            avg7d = avg7d,
            prevAvg7d = prevAvg7d,
            deltaVsPrev7d = delta,
            bestScore7d = bestTriple.first.score,
            bestDayLabel7d = bestDayLabel,
            lowScore7d = lowScore,
            topContext7d = topContext
        )
    }

    private fun generate7DaySummaryInternal(
        entries: List<MoodEntry>,
        isFrench: Boolean,
        nowMillis: Long,
        zone: ZoneId
    ): MoodSummaryResult {
        if (entries.isEmpty()) {
            return MoodSummaryResult(
                tone = MoodSummaryTone.NEUTRAL,
                sentence = if (isFrench) {
                    "Commencez à enregistrer votre humeur pour débloquer votre résumé hebdomadaire ici."
                } else {
                    "Start logging your mood to unlock personalized weekly pattern summaries here."
                }
            )
        }

        val start7d = nowMillis - SEVEN_DAYS_MS
        val start14d = nowMillis - FOURTEEN_DAYS_MS

        val parsed = entries.mapNotNull { entry ->
            runCatching {
                val instant = Instant.parse(entry.date)
                Triple(entry, instant.toEpochMilli(), instant.atZone(zone))
            }.getOrNull()
        }.sortedBy { it.second }

        val recent7d = parsed.filter { it.second in start7d..(nowMillis + 86_400_000L) }
        val prev7d = parsed.filter { it.second in start14d until start7d }

        if (recent7d.isEmpty()) {
            return MoodSummaryResult(
                tone = MoodSummaryTone.NEUTRAL,
                sentence = if (isFrench) {
                    "Aucune humeur saisie ces 7 derniers jours : ajoutez un bilan rapide pour actualiser votre tendance."
                } else {
                    "No moods logged in the past 7 days—record a quick check-in to refresh your weekly pattern."
                }
            )
        }

        // Scenario: Single entry in last 7 days
        if (recent7d.size == 1) {
            val only = recent7d.first().first
            val contextLabel = listOf(only.activity, only.place, only.people)
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
            val ctxEn = if (contextLabel.isNotBlank()) " during $contextLabel" else ""
            val ctxFr = if (contextLabel.isNotBlank()) " ($contextLabel)" else ""

            return when {
                only.score >= 8 -> MoodSummaryResult(
                    tone = MoodSummaryTone.POSITIVE,
                    sentence = if (isFrench) {
                        "Votre unique saisie de la semaine était lumineuse à ${only.score}/10$ctxFr : ajoutez-en d'autres pour révéler votre rythme."
                    } else {
                        "Your single check-in this week was bright at ${only.score}/10$ctxEn—log a few more to reveal your rhythm."
                    }
                )
                only.score >= 5 -> MoodSummaryResult(
                    tone = MoodSummaryTone.BALANCED,
                    sentence = if (isFrench) {
                        "Vous avez saisi une humeur à ${only.score}/10$ctxFr cette semaine ; quelques entrées de plus révéleront votre tendance."
                    } else {
                        "You logged one mood this week at ${only.score}/10$ctxEn; a few more entries will highlight your 7-day trend."
                    }
                )
                else -> MoodSummaryResult(
                    tone = MoodSummaryTone.CHALLENGING,
                    sentence = if (isFrench) {
                        "Votre seule saisie de la semaine était plus difficile à ${only.score}/10$ctxFr : continuez le suivi pour repérer ce qui vous aide."
                    } else {
                        "Your lone check-in this week was tough at ${only.score}/10$ctxEn—keep tracking to spot what helps lift your days."
                    }
                )
            }
        }

        val scores = recent7d.map { it.first.score }
        val avg7d = scores.average()
        val minScore = scores.min()
        val maxScore = scores.max()
        val spread = maxScore - minScore
        val tone = toneForScore(avg7d)

        // Scenario: 2 entries in last 7 days
        if (recent7d.size == 2) {
            val first = scores[0]
            val second = scores[1]
            val diff = second - first
            return when {
                diff >= 2 -> MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Sur 2 saisies cette semaine (moy. ${fmt(avg7d)}/10), votre humeur est nettement remontée de $first à $second."
                    } else {
                        "Across 2 check-ins this week (avg ${fmt(avg7d)}/10), your mood climbed noticeably from $first to $second."
                    }
                )
                diff <= -2 -> MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Sur 2 saisies cette semaine (moy. ${fmt(avg7d)}/10), votre humeur a baissé de $first à $second."
                    } else {
                        "Across 2 check-ins this week (avg ${fmt(avg7d)}/10), your mood eased from $first down to $second."
                    }
                )
                else -> MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Vos 2 saisies de la semaine sont restées stables autour de ${fmt(avg7d)}/10 : continuez pour affiner l'analyse."
                    } else {
                        "Your 2 check-ins this week stayed steady around ${fmt(avg7d)}/10—a few more logs will sharpen your weekly insights."
                    }
                )
            }
        }

        // 3+ entries in last 7 days
        val variance = scores.sumOf { (it - avg7d) * (it - avg7d) } / scores.size
        val stdDev = sqrt(variance)

        val mid = recent7d.size / 2
        val earlyAvg = scores.subList(0, mid).average()
        val lateAvg = scores.subList(mid, scores.size).average()
        val trendDiff = lateAvg - earlyAvg

        val distinctDays = recent7d.map { it.third.toLocalDate() }.distinct().size

        val tagStats = buildList {
            fun collect(kind: TagKind, selector: (MoodEntry) -> String) {
                recent7d.map { it.first }
                    .filter { selector(it).isNotBlank() }
                    .groupBy { selector(it).trim() }
                    .forEach { (label, list) ->
                        add(
                            SummaryTagStat(
                                kind = kind,
                                label = label,
                                avg = list.map { it.score }.average(),
                                count = list.size
                            )
                        )
                    }
            }
            collect(TagKind.ACTIVITY) { it.activity }
            collect(TagKind.PEOPLE) { it.people }
            collect(TagKind.PLACE) { it.place }
        }

        val bestTag = tagStats
            .filter { it.avg >= avg7d + 0.45 && it.avg >= 6.5 }
            .sortedWith(compareByDescending<SummaryTagStat> { it.avg }.thenByDescending { it.count })
            .firstOrNull()

        val lowTag = tagStats
            .filter { it.avg <= avg7d - 0.6 && it.avg <= 5.0 }
            .sortedWith(compareBy<SummaryTagStat> { it.avg }.thenByDescending { it.count })
            .firstOrNull()

        val bestClauseEn = bestTag?.let { ", especially around ${it.label}" }.orEmpty()
        val bestClauseFr = bestTag?.let { ", notamment autour de « ${it.label} »" }.orEmpty()

        val morningScores = mutableListOf<Int>()
        val eveningScores = mutableListOf<Int>()
        val weekdayScores = mutableListOf<Int>()
        val weekendScores = mutableListOf<Int>()

        recent7d.forEach { (entry, _, zdt) ->
            val hr = zdt.hour
            val dow = zdt.dayOfWeek
            if (hr in 5..11) morningScores.add(entry.score)
            if (hr in 17..23) eveningScores.add(entry.score)
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                weekendScores.add(entry.score)
            } else {
                weekdayScores.add(entry.score)
            }
        }

        val morningAvg = if (morningScores.isNotEmpty()) morningScores.average() else null
        val eveningAvg = if (eveningScores.isNotEmpty()) eveningScores.average() else null
        val weekdayAvg = if (weekdayScores.isNotEmpty()) weekdayScores.average() else null
        val weekendAvg = if (weekendScores.isNotEmpty()) weekendScores.average() else null

        val prevAvg = if (prev7d.size >= 2) prev7d.map { it.first.score }.average() else null

        // 1. Strong upward trend
        if (trendDiff >= 1.0) {
            return if (avg7d >= 7.5) {
                MoodSummaryResult(
                    tone = MoodSummaryTone.POSITIVE,
                    sentence = if (isFrench) {
                        "Votre humeur a pris un bel élan ces 7 derniers jours, montant vers ${fmt(lateAvg)}/10$bestClauseFr."
                    } else {
                        "Your mood gained momentum over the last 7 days, rising toward ${fmt(lateAvg)}/10$bestClauseEn."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre humeur s'est améliorée cette semaine, passant de ${fmt(earlyAvg)} à ${fmt(lateAvg)}/10$bestClauseFr."
                    } else {
                        "Your mood trended upward this week, recovering from ${fmt(earlyAvg)} to ${fmt(lateAvg)}/10$bestClauseEn."
                    }
                )
            }
        }

        // 2. Notable downward dip
        if (trendDiff <= -1.0) {
            return if (avg7d >= 6.0) {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Après un début de semaine à ${fmt(earlyAvg)}/10, votre humeur a légèrement fléchi vers ${fmt(lateAvg)}/10$bestClauseFr."
                    } else {
                        "After a strong start around ${fmt(earlyAvg)}/10, your mood cooled slightly to ${fmt(lateAvg)}/10$bestClauseEn."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = MoodSummaryTone.CHALLENGING,
                    sentence = if (isFrench) {
                        "Votre humeur a baissé sur les 7 derniers jours (moy. ${fmt(avg7d)}/10), glissant de ${fmt(earlyAvg)} à ${fmt(lateAvg)}$bestClauseFr."
                    } else {
                        "Your mood dipped across the last 7 days (avg ${fmt(avg7d)}/10), sliding from ${fmt(earlyAvg)} to ${fmt(lateAvg)}$bestClauseEn."
                    }
                )
            }
        }

        // 3. High variability / swings
        if (spread >= 4 && stdDev >= 1.5) {
            return if (bestTag != null) {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre semaine a connu de fortes variations entre $minScore et $maxScore/10, avec vos meilleurs moments lors de « ${bestTag.label} »."
                    } else {
                        "Your week saw wide mood swings between $minScore and $maxScore/10, with brighter moments around ${bestTag.label}."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre humeur a beaucoup varié entre $minScore et $maxScore/10 ces 7 derniers jours (moy. ${fmt(avg7d)}/10)."
                    } else {
                        "Your mood fluctuated widely between $minScore and $maxScore/10 over the last 7 days (avg ${fmt(avg7d)}/10)."
                    }
                )
            }
        }

        // 4. Challenging overall average
        if (avg7d < 4.5) {
            return if (lowTag != null) {
                MoodSummaryResult(
                    tone = MoodSummaryTone.CHALLENGING,
                    sentence = if (isFrench) {
                        "La semaine a été plus exigeante (moy. ${fmt(avg7d)}/10), notamment autour de « ${lowTag.label} » : accordez-vous des moments apaisants."
                    } else {
                        "It has been a heavier week averaging ${fmt(avg7d)}/10, especially around ${lowTag.label}—lean into small restorative habits."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = MoodSummaryTone.CHALLENGING,
                    sentence = if (isFrench) {
                        "Ces 7 derniers jours ont été plus pesants (${fmt(avg7d)}/10 en moyenne) : prenez soin de vous et repérez ce qui vous apaise."
                    } else {
                        "The past 7 days felt heavier at ${fmt(avg7d)}/10 overall—be gentle with yourself and notice small moments of relief."
                    }
                )
            }
        }

        // 5. Consistently bright week
        if (avg7d >= 8.0 && spread <= 2) {
            return if (distinctDays >= 5) {
                MoodSummaryResult(
                    tone = MoodSummaryTone.POSITIVE,
                    sentence = if (isFrench) {
                        "Vous avez gardé un rythme très positif et régulier sur $distinctDays jours cette semaine (${fmt(avg7d)}/10)$bestClauseFr."
                    } else {
                        "You maintained an upbeat, steady rhythm across $distinctDays days this week, averaging ${fmt(avg7d)}/10$bestClauseEn."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = MoodSummaryTone.POSITIVE,
                    sentence = if (isFrench) {
                        "Ces 7 derniers jours ont été régulièrement lumineux avec une moyenne de ${fmt(avg7d)}/10$bestClauseFr."
                    } else {
                        "The past 7 days were consistently bright at ${fmt(avg7d)}/10$bestClauseEn."
                    }
                )
            }
        }

        // 6. Morning vs Evening contrast
        if (morningAvg != null && eveningAvg != null && abs(morningAvg - eveningAvg) >= 1.1) {
            return if (morningAvg > eveningAvg) {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Ces 7 derniers jours (moy. ${fmt(avg7d)}/10), vos matinées ont été plus positives (${fmt(morningAvg)}/10) que vos soirées (${fmt(eveningAvg)}/10)."
                    } else {
                        "Over the last 7 days (avg ${fmt(avg7d)}/10), your mornings felt noticeably brighter (${fmt(morningAvg)}/10) than your evenings (${fmt(eveningAvg)}/10)."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre humeur s'est adoucie au fil de la journée cette semaine (${fmt(eveningAvg)}/10 le soir contre ${fmt(morningAvg)}/10 le matin)."
                    } else {
                        "Your mood warmed up as the day went on this week, averaging ${fmt(eveningAvg)}/10 in the evening vs ${fmt(morningAvg)}/10 in the morning."
                    }
                )
            }
        }

        // 7. Weekend vs Weekday contrast
        if (weekendAvg != null && weekdayAvg != null && abs(weekendAvg - weekdayAvg) >= 1.1) {
            return if (weekendAvg > weekdayAvg) {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre semaine affiche ${fmt(avg7d)}/10 en moyenne, portée par un week-end plus positif à ${fmt(weekendAvg)}/10."
                    } else {
                        "Your week averaged ${fmt(avg7d)}/10 overall, with weekend check-ins lifting your mood to ${fmt(weekendAvg)}/10."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre rythme en semaine est resté solide à ${fmt(weekdayAvg)}/10, légèrement au-dessus du week-end (${fmt(weekendAvg)}/10)."
                    } else {
                        "Your weekday routines kept you upbeat at ${fmt(weekdayAvg)}/10, slightly above your ${fmt(weekendAvg)}/10 weekend average."
                    }
                )
            }
        }

        // 8. Highlight strongest contextual driver
        if (bestTag != null) {
            val sentence = when (bestTag.kind) {
                TagKind.ACTIVITY -> if (isFrench) {
                    "Sur ${recent7d.size} saisies cette semaine (moy. ${fmt(avg7d)}/10), l'activité « ${bestTag.label} » est associée à vos meilleurs scores (${fmt(bestTag.avg)}/10)."
                } else {
                    "Across ${recent7d.size} check-ins this week (avg ${fmt(avg7d)}/10), ${bestTag.label} was linked to your highest moods at ${fmt(bestTag.avg)}/10."
                }
                TagKind.PEOPLE -> if (isFrench) {
                    "Votre humeur sur 7 jours atteint ${fmt(avg7d)}/10 en moyenne, avec des pics à ${fmt(bestTag.avg)}/10 avec « ${bestTag.label} »."
                } else {
                    "Your 7-day mood averaged ${fmt(avg7d)}/10, peaking at ${fmt(bestTag.avg)}/10 during moments with ${bestTag.label}."
                }
                TagKind.PLACE -> if (isFrench) {
                    "Cette semaine atteint ${fmt(avg7d)}/10 sur ${recent7d.size} saisies, avec « ${bestTag.label} » comme lieu le plus favorable (${fmt(bestTag.avg)}/10)."
                } else {
                    "This week averaged ${fmt(avg7d)}/10 across ${recent7d.size} logs, with ${bestTag.label} standing out as your happiest setting (${fmt(bestTag.avg)}/10)."
                }
            }
            return MoodSummaryResult(tone = tone, sentence = sentence)
        }

        // 9. Week-over-week comparison
        if (prevAvg != null && abs(avg7d - prevAvg) >= 0.5) {
            return if (avg7d > prevAvg) {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre moyenne sur 7 jours atteint ${fmt(avg7d)}/10, en hausse par rapport aux ${fmt(prevAvg)}/10 de la semaine précédente."
                    } else {
                        "Your 7-day average sits at ${fmt(avg7d)}/10, up from ${fmt(prevAvg)}/10 the week before across ${recent7d.size} check-ins."
                    }
                )
            } else {
                MoodSummaryResult(
                    tone = tone,
                    sentence = if (isFrench) {
                        "Votre moyenne sur 7 jours s'établit à ${fmt(avg7d)}/10 sur ${recent7d.size} saisies, légèrement sous les ${fmt(prevAvg)}/10 de la semaine passée."
                    } else {
                        "Your 7-day average settled at ${fmt(avg7d)}/10 across ${recent7d.size} entries, slightly below last week's ${fmt(prevAvg)}/10."
                    }
                )
            }
        }

        // 10. Steady / balanced default fallbacks
        return if (avg7d >= 6.5) {
            MoodSummaryResult(
                tone = MoodSummaryTone.POSITIVE,
                sentence = if (isFrench) {
                    "Vous avez gardé un bel équilibre positif ces 7 derniers jours avec une moyenne de ${fmt(avg7d)}/10 sur ${recent7d.size} saisies."
                } else {
                    "You kept a steady, positive balance over the last 7 days with an average of ${fmt(avg7d)}/10 across ${recent7d.size} entries."
                }
            )
        } else {
            MoodSummaryResult(
                tone = MoodSummaryTone.BALANCED,
                sentence = if (isFrench) {
                    "Votre humeur est restée calme et équilibrée ces 7 derniers jours, avec ${fmt(avg7d)}/10 de moyenne sur ${recent7d.size} saisies."
                } else {
                    "Your mood remained calm and balanced over the last 7 days, averaging ${fmt(avg7d)}/10 across ${recent7d.size} check-ins."
                }
            )
        }
    }
}
