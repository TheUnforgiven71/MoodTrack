package com.moodtrack.app.data

import java.text.Normalizer
import java.time.Instant
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ContextTone {
    POSITIVE,
    BALANCED,
    CHALLENGING
}

data class TagCorrelationStat(
    val label: String,
    val avg: Double,
    val weightedAvg: Double,
    val count: Int
) {
    fun activeAvg(weighted: Boolean): Double = if (weighted) weightedAvg else avg
}

data class ContextComboStat(
    val key: String,
    val people: String,
    val activity: String,
    val place: String,
    val tagCount: Int,
    val avgScore: Double,
    val weightedScore: Double,
    val effectiveCount: Double,
    val count: Int,
    val minScore: Int,
    val maxScore: Int,
    val notes: List<String>,
    val tone: ContextTone,
    val statusLabel: String,
    val phrase: String
) {
    fun activeScore(weighted: Boolean): Double = if (weighted) weightedScore else avgScore
}

data class ContextComparison(
    val best: ContextComboStat,
    val contrast: ContextComboStat,
    val sentence: String,
    val isCustom: Boolean,
    val isWeighted: Boolean
)

data class NoteKeywordCorrelation(
    val normalizedWord: String,
    val displayWord: String,
    val avgScore: Double,
    val weightedScore: Double,
    val effectiveCount: Double,
    val count: Int,
    val topContextTags: List<String>,
    val sampleNote: String,
    val tone: ContextTone
) {
    fun activeScore(weighted: Boolean): Double = if (weighted) weightedScore else avgScore
}

data class NoteContextSnapshot(
    val score: Int,
    val note: String,
    val contextLabel: String,
    val tone: ContextTone
)

data class ContextAndNoteAnalysis(
    val combos: List<ContextComboStat>,
    val autoComparison: ContextComparison?,
    val noteKeywords: List<NoteKeywordCorrelation>,
    val brightestNoteSnapshot: NoteContextSnapshot?,
    val toughestNoteSnapshot: NoteContextSnapshot?,
    val notedEntryCount: Int,
    val isWeighted: Boolean,
    val rawBaseline: Double,
    val weightedBaseline: Double
)

object ContextCorrelationEngine {

    private const val PRIOR_WEIGHT_COMBO = 3.0
    private const val PRIOR_WEIGHT_KEYWORD = 2.0
    private const val RECENCY_HALF_LIFE_DAYS = 14.0
    private const val RECENCY_FLOOR = 0.25

    private val stopwords = setOf(
        // English grammatical stopwords
        "the", "and", "for", "are", "but", "not", "you", "all", "can", "had", "her", "was", "one",
        "our", "out", "day", "get", "has", "him", "his", "how", "its", "may", "now", "see", "she",
        "too", "use", "way", "who", "did", "let", "put", "say", "also", "back", "been",
        "from", "have", "here", "into", "just", "like", "make", "more", "much", "must", "only",
        "over", "some", "such", "take", "than", "that", "them", "then", "they", "this", "very",
        "want", "were", "what", "when", "with", "will", "your", "about", "after", "again",
        "being", "could", "doing", "every", "first", "going", "other", "really", "should",
        "still", "there", "these", "thing", "think", "those", "today", "under", "until",
        "where", "which", "while", "would", "little", "bit", "felt", "feel", "feeling",
        // French grammatical stopwords (diacritic-free)
        "les", "des", "une", "est", "sont", "dans", "pour", "avec", "sans", "sous", "sur",
        "par", "pas", "plus", "mais", "donc", "car", "que", "qui", "quoi", "dont", "mon",
        "ton", "son", "mes", "tes", "ses", "nos", "vos", "leur", "leurs", "cette", "cet",
        "ces", "cela", "ceci", "tout", "tous", "toute", "toutes", "tres", "trop", "peu",
        "bien", "aussi", "encore", "deja", "alors", "apres", "avant", "entre", "vers",
        "chez", "etre", "avoir", "faire", "fait", "suis", "etais", "etait", "etaient",
        "ete", "avons", "avez", "ont", "avait", "avaient", "sera", "aux",
        "nous", "vous", "ils", "elles", "lui", "elle", "moi", "toi", "soi",
        "aujourd", "hui", "hier", "demain", "jour", "journee", "moment", "moments",
        "quand", "comme", "meme", "rien", "autre", "autres", "peut", "faut", "fois"
    )

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val splitRegex = Regex("[\\s,.;:!?()\"'’«»/\\\\\\[\\]{}–—-]+")
    private val edgePunctRegex = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")
    private val digitsOnlyRegex = Regex("^\\d+$")

    private fun normalizeToken(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase().trim(), Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
    }

    private fun fmt(v: Double): String {
        val tenths = (v * 10.0).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else String.format(java.util.Locale.US, "%.1f", tenths / 10.0)
    }

    private fun parseEntryMillis(dateIso: String): Long? =
        runCatching { Instant.parse(dateIso).toEpochMilli() }.getOrNull()

    private fun entryRecencyWeight(entryMillis: Long?, referenceMillis: Long?): Double {
        if (entryMillis == null || referenceMillis == null) return 1.0
        val ageDays = (referenceMillis - entryMillis).coerceAtLeast(0L).toDouble() / 86_400_000.0
        return RECENCY_FLOOR + (1.0 - RECENCY_FLOOR) * 0.5.pow(ageDays / RECENCY_HALF_LIFE_DAYS)
    }

    private fun computeWeights(entries: List<MoodEntry>): Pair<List<Double>, Double> {
        if (entries.isEmpty()) return emptyList<Double>() to 0.0
        val timestamps = entries.map { parseEntryMillis(it.date) }
        val referenceMillis = timestamps.filterNotNull().maxOrNull()
        val weights = timestamps.map { ts -> entryRecencyWeight(ts, referenceMillis) }
        var weightedSum = 0.0
        var totalWeight = 0.0
        entries.forEachIndexed { idx, entry ->
            val w = weights[idx]
            weightedSum += entry.score * w
            totalWeight += w
        }
        val weightedAvg = if (totalWeight > 0.0) weightedSum / totalWeight else entries.map { it.score }.average()
        return weights to weightedAvg
    }

    private fun bayesianWeightedScore(
        scoresWithWeights: List<Pair<Int, Double>>,
        priorBaseline: Double,
        priorStrength: Double
    ): Pair<Double, Double> {
        var weightedScoreSum = 0.0
        var effectiveWeight = 0.0
        for ((score, w) in scoresWithWeights) {
            weightedScoreSum += score * w
            effectiveWeight += w
        }
        val denom = effectiveWeight + priorStrength
        val shrunk = if (denom > 0.0) {
            (weightedScoreSum + priorStrength * priorBaseline) / denom
        } else {
            priorBaseline
        }
        return shrunk to effectiveWeight
    }

    fun toneForScore(score: Double): ContextTone = when {
        score >= 6.8 -> ContextTone.POSITIVE
        score >= 4.8 -> ContextTone.BALANCED
        else -> ContextTone.CHALLENGING
    }

    private fun statusLabelForScore(score: Double, isFrench: Boolean): String = when {
        score >= 7.5 -> if (isFrench) "très bien" else "feeling great"
        score >= 6.0 -> if (isFrench) "plutôt bien" else "feeling fine"
        score >= 4.5 -> if (isFrench) "mitigé" else "mixed / neutral"
        else -> if (isFrench) "pas au top" else "not ok"
    }

    fun formatContextPhrase(
        people: String,
        activity: String,
        place: String,
        isFrench: Boolean,
        capitalize: Boolean = false
    ): String {
        val phrase = if (isFrench) {
            buildList {
                if (people.isNotEmpty()) add("avec $people")
                if (activity.isNotEmpty()) add(activity)
                if (place.isNotEmpty()) add("à $place")
            }.joinToString(" · ")
        } else {
            buildList {
                if (people.isNotEmpty()) add("with $people")
                if (activity.isNotEmpty()) add("doing $activity")
                if (place.isNotEmpty()) add("at $place")
            }.joinToString(" ")
        }
        return if (capitalize && phrase.isNotEmpty()) {
            phrase.replaceFirstChar { it.uppercase() }
        } else {
            phrase
        }
    }

    fun buildComparison(
        best: ContextComboStat,
        contrast: ContextComboStat,
        isFrench: Boolean,
        isCustom: Boolean = false,
        weighted: Boolean = false
    ): ContextComparison {
        val sentence = if (weighted) {
            if (isFrench) {
                "Meilleur pondéré (${best.phrase}) : ${fmt(best.weightedScore)}/10 (moy. brute ${fmt(best.avgScore)}/10 · ${best.count}x, ${best.statusLabel}) — contre ${contrast.phrase} à ${fmt(contrast.weightedScore)}/10 (moy. brute ${fmt(contrast.avgScore)}/10 · ${contrast.count}x, ${contrast.statusLabel})."
            } else {
                val lead = formatContextPhrase(best.people, best.activity, best.place, false, capitalize = true)
                "Weighted best: $lead scored ${fmt(best.weightedScore)}/10 (raw avg ${fmt(best.avgScore)}/10 · ${best.count}x, ${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.weightedScore)}/10 (raw avg ${fmt(contrast.avgScore)}/10 · ${contrast.count}x, ${contrast.statusLabel})."
            }
        } else {
            if (isFrench) {
                "Contexte ${best.phrase} : moyenne de ${fmt(best.avgScore)}/10 (${best.statusLabel}) — contre ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}) ${contrast.phrase}."
            } else {
                val lead = formatContextPhrase(best.people, best.activity, best.place, false, capitalize = true)
                "$lead, mood averaged ${fmt(best.avgScore)}/10 (${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel})."
            }
        }
        return ContextComparison(
            best = best,
            contrast = contrast,
            sentence = sentence,
            isCustom = isCustom,
            isWeighted = weighted
        )
    }

    fun computeTagCorrelations(
        entries: List<MoodEntry>,
        weighted: Boolean,
        selector: (MoodEntry) -> String
    ): List<TagCorrelationStat> {
        if (entries.isEmpty()) return emptyList()
        val (weights, weightedBaseline) = computeWeights(entries)
        val buckets = linkedMapOf<String, MutableList<Pair<Int, Double>>>()

        entries.forEachIndexed { idx, entry ->
            val label = selector(entry).trim()
            if (label.isNotEmpty()) {
                buckets.getOrPut(label) { mutableListOf() }.add(entry.score to weights[idx])
            }
        }

        return buckets.entries.map { (label, items) ->
            val rawAvg = items.map { it.first }.average()
            val (weightedAvg, _) = bayesianWeightedScore(items, weightedBaseline, PRIOR_WEIGHT_COMBO)
            TagCorrelationStat(
                label = label,
                avg = rawAvg,
                weightedAvg = weightedAvg,
                count = items.size
            )
        }.sortedWith(
            if (weighted) {
                compareByDescending<TagCorrelationStat> { it.weightedAvg }
                    .thenByDescending { it.count }
            } else {
                compareByDescending<TagCorrelationStat> { it.avg }
                    .thenByDescending { it.count }
            }
        )
    }

    fun analyze(
        entries: List<MoodEntry>,
        isFrench: Boolean,
        weighted: Boolean = false
    ): ContextAndNoteAnalysis {
        if (entries.isEmpty()) {
            return ContextAndNoteAnalysis(
                combos = emptyList(),
                autoComparison = null,
                noteKeywords = emptyList(),
                brightestNoteSnapshot = null,
                toughestNoteSnapshot = null,
                notedEntryCount = 0,
                isWeighted = weighted,
                rawBaseline = 0.0,
                weightedBaseline = 0.0
            )
        }

        val overallAvg = entries.map { it.score }.average()
        val (entryWeights, weightedBaseline) = computeWeights(entries)

        data class ComboBucket(
            val people: String,
            val activity: String,
            val place: String,
            val tagCount: Int,
            val items: MutableList<Pair<MoodEntry, Double>> = mutableListOf()
        )

        val comboBuckets = linkedMapOf<String, ComboBucket>()
        entries.forEachIndexed { idx, entry ->
            val people = entry.people.trim()
            val activity = entry.activity.trim()
            val place = entry.place.trim()
            val tagCount = (if (people.isNotEmpty()) 1 else 0) +
                (if (activity.isNotEmpty()) 1 else 0) +
                (if (place.isNotEmpty()) 1 else 0)
            if (tagCount < 2) return@forEachIndexed

            val key = "$people|$activity|$place"
            val bucket = comboBuckets.getOrPut(key) {
                ComboBucket(people = people, activity = activity, place = place, tagCount = tagCount)
            }
            bucket.items.add(entry to entryWeights[idx])
        }

        val allCombos = comboBuckets.entries.map { (key, bucket) ->
            val scores = bucket.items.map { it.first.score }
            val rawAvg = scores.average()
            val (weightedScore, effectiveCount) = bayesianWeightedScore(
                bucket.items.map { it.first.score to it.second },
                weightedBaseline,
                PRIOR_WEIGHT_COMBO
            )
            val displayScore = if (weighted) weightedScore else rawAvg

            val sortedEntries = if (displayScore >= 6.0) {
                bucket.items.map { it.first }.sortedByDescending { it.score }
            } else {
                bucket.items.map { it.first }.sortedBy { it.score }
            }
            val uniqueNotes = sortedEntries
                .map { it.note.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(3)

            ContextComboStat(
                key = key,
                people = bucket.people,
                activity = bucket.activity,
                place = bucket.place,
                tagCount = bucket.tagCount,
                avgScore = rawAvg,
                weightedScore = weightedScore,
                effectiveCount = effectiveCount,
                count = bucket.items.size,
                minScore = scores.minOrNull() ?: 0,
                maxScore = scores.maxOrNull() ?: 0,
                notes = uniqueNotes,
                tone = toneForScore(displayScore),
                statusLabel = statusLabelForScore(displayScore, isFrench),
                phrase = formatContextPhrase(bucket.people, bucket.activity, bucket.place, isFrench)
            )
        }.sortedWith(
            if (weighted) {
                compareByDescending<ContextComboStat> { it.weightedScore }
                    .thenByDescending { it.effectiveCount }
                    .thenByDescending { it.tagCount }
            } else {
                compareByDescending<ContextComboStat> { it.avgScore }
                    .thenByDescending { it.count }
                    .thenByDescending { it.tagCount }
            }
        )

        val threeTagCombos = allCombos.filter { it.tagCount == 3 }
        val comparisonPool = if (threeTagCombos.size >= 2) threeTagCombos else allCombos

        val minDiff = if (weighted) 0.15 else 0.3
        val autoComparison = if (comparisonPool.size >= 2) {
            val best = comparisonPool.first()
            val contrast = comparisonPool.last()
            val delta = best.activeScore(weighted) - contrast.activeScore(weighted)
            if (best.key != contrast.key && delta >= minDiff) {
                buildComparison(best, contrast, isFrench, isCustom = false, weighted = weighted)
            } else {
                null
            }
        } else {
            null
        }

        // Offline note keyword & context correlation
        val notedIndexed = entries.mapIndexedNotNull { idx, e ->
            if (e.note.trim().isNotEmpty()) e to entryWeights[idx] else null
        }

        data class KeywordBucket(
            val displayCounts: MutableMap<String, Int> = mutableMapOf(),
            val scoresWithWeights: MutableList<Pair<Int, Double>> = mutableListOf(),
            val contextCounts: MutableMap<String, Int> = mutableMapOf(),
            val sampleNotes: MutableList<Pair<String, Int>> = mutableListOf()
        )

        val keywordBuckets = mutableMapOf<String, KeywordBucket>()
        for ((entry, weight) in notedIndexed) {
            val note = entry.note.trim()
            val tokens = note.split(splitRegex).filter { it.isNotEmpty() }
            val seenInEntry = mutableSetOf<String>()

            for (raw in tokens) {
                val cleanRaw = edgePunctRegex.replace(raw, "")
                val norm = normalizeToken(cleanRaw)
                if (norm.length < 3 || digitsOnlyRegex.matches(norm) || norm in stopwords) continue
                if (!seenInEntry.add(norm)) continue

                val bucket = keywordBuckets.getOrPut(norm) { KeywordBucket() }
                val lowerDisplay = cleanRaw.lowercase()
                bucket.displayCounts[lowerDisplay] = (bucket.displayCounts[lowerDisplay] ?: 0) + 1
                bucket.scoresWithWeights.add(entry.score to weight)
                bucket.sampleNotes.add(note to entry.score)

                listOf(entry.people, entry.activity, entry.place).forEach { rawTag ->
                    val tag = rawTag.trim()
                    if (tag.isNotEmpty()) {
                        bucket.contextCounts[tag] = (bucket.contextCounts[tag] ?: 0) + 1
                    }
                }
            }
        }

        val noteKeywords = keywordBuckets.entries
            .filter { it.value.scoresWithWeights.size >= 2 }
            .map { (norm, bucket) ->
                val rawAvg = bucket.scoresWithWeights.map { it.first }.average()
                val (weightedScore, effectiveCount) = bayesianWeightedScore(
                    bucket.scoresWithWeights,
                    weightedBaseline,
                    PRIOR_WEIGHT_KEYWORD
                )
                val displayScore = if (weighted) weightedScore else rawAvg

                val displayWord = bucket.displayCounts.entries.maxByOrNull { it.value }?.key ?: norm
                val topTags = bucket.contextCounts.entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { it.key }
                val sampleNote = if (displayScore >= 6.0) {
                    bucket.sampleNotes.maxByOrNull { it.second }?.first.orEmpty()
                } else {
                    bucket.sampleNotes.minByOrNull { it.second }?.first.orEmpty()
                }

                NoteKeywordCorrelation(
                    normalizedWord = norm,
                    displayWord = displayWord,
                    avgScore = rawAvg,
                    weightedScore = weightedScore,
                    effectiveCount = effectiveCount,
                    count = bucket.scoresWithWeights.size,
                    topContextTags = topTags,
                    sampleNote = sampleNote,
                    tone = toneForScore(displayScore)
                )
            }
            .sortedWith(
                if (weighted) {
                    compareByDescending<NoteKeywordCorrelation> { abs(it.weightedScore - weightedBaseline) }
                        .thenByDescending { it.effectiveCount }
                } else {
                    compareByDescending<NoteKeywordCorrelation> { abs(it.avgScore - overallAvg) }
                        .thenByDescending { it.count }
                }
            )
            .take(6)

        var brightestSnapshot: NoteContextSnapshot? = null
        var toughestSnapshot: NoteContextSnapshot? = null
        if (notedIndexed.size >= 2) {
            val notedEntries = notedIndexed.map { it.first }
            val sortedByScore = notedEntries.sortedByDescending { it.score }
            val high = sortedByScore.first()
            val low = sortedByScore.last()
            if (high.id != low.id && high.score > low.score) {
                fun makeLabel(e: MoodEntry): String =
                    listOf(e.people, e.activity, e.place)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" · ")

                brightestSnapshot = NoteContextSnapshot(
                    score = high.score,
                    note = high.note.trim(),
                    contextLabel = makeLabel(high),
                    tone = toneForScore(high.score.toDouble())
                )
                toughestSnapshot = NoteContextSnapshot(
                    score = low.score,
                    note = low.note.trim(),
                    contextLabel = makeLabel(low),
                    tone = toneForScore(low.score.toDouble())
                )
            }
        }

        return ContextAndNoteAnalysis(
            combos = allCombos,
            autoComparison = autoComparison,
            noteKeywords = noteKeywords,
            brightestNoteSnapshot = brightestSnapshot,
            toughestNoteSnapshot = toughestSnapshot,
            notedEntryCount = notedIndexed.size,
            isWeighted = weighted,
            rawBaseline = overallAvg,
            weightedBaseline = weightedBaseline
        )
    }
}
