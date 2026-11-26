package com.moodtrack.app.data

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ContextTone {
    POSITIVE,
    BALANCED,
    CHALLENGING
}

data class ContextComboStat(
    val key: String,
    val people: String,
    val activity: String,
    val place: String,
    val tagCount: Int,
    val avgScore: Double,
    val count: Int,
    val minScore: Int,
    val maxScore: Int,
    val notes: List<String>,
    val tone: ContextTone,
    val statusLabel: String,
    val phrase: String
)

data class ContextComparison(
    val best: ContextComboStat,
    val contrast: ContextComboStat,
    val sentence: String,
    val isCustom: Boolean
)

data class NoteKeywordCorrelation(
    val normalizedWord: String,
    val displayWord: String,
    val avgScore: Double,
    val count: Int,
    val topContextTags: List<String>,
    val sampleNote: String,
    val tone: ContextTone
)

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
    val notedEntryCount: Int
)

object ContextCorrelationEngine {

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
        isCustom: Boolean = false
    ): ContextComparison {
        val sentence = if (isFrench) {
            "Contexte ${best.phrase} : moyenne de ${fmt(best.avgScore)}/10 (${best.statusLabel}) — contre ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}) ${contrast.phrase}."
        } else {
            val lead = formatContextPhrase(best.people, best.activity, best.place, false, capitalize = true)
            "$lead, mood averaged ${fmt(best.avgScore)}/10 (${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel})."
        }
        return ContextComparison(best = best, contrast = contrast, sentence = sentence, isCustom = isCustom)
    }

    fun analyze(entries: List<MoodEntry>, isFrench: Boolean): ContextAndNoteAnalysis {
        if (entries.isEmpty()) {
            return ContextAndNoteAnalysis(
                combos = emptyList(),
                autoComparison = null,
                noteKeywords = emptyList(),
                brightestNoteSnapshot = null,
                toughestNoteSnapshot = null,
                notedEntryCount = 0
            )
        }

        data class ComboBucket(
            val people: String,
            val activity: String,
            val place: String,
            val tagCount: Int,
            val entries: MutableList<MoodEntry> = mutableListOf()
        )

        val comboBuckets = linkedMapOf<String, ComboBucket>()
        for (entry in entries) {
            val people = entry.people.trim()
            val activity = entry.activity.trim()
            val place = entry.place.trim()
            val tagCount = (if (people.isNotEmpty()) 1 else 0) +
                (if (activity.isNotEmpty()) 1 else 0) +
                (if (place.isNotEmpty()) 1 else 0)
            if (tagCount < 2) continue

            val key = "$people|$activity|$place"
            val bucket = comboBuckets.getOrPut(key) {
                ComboBucket(people = people, activity = activity, place = place, tagCount = tagCount)
            }
            bucket.entries.add(entry)
        }

        val allCombos = comboBuckets.entries.map { (key, bucket) ->
            val scores = bucket.entries.map { it.score }
            val avg = scores.average()
            val sortedEntries = if (avg >= 6.0) {
                bucket.entries.sortedByDescending { it.score }
            } else {
                bucket.entries.sortedBy { it.score }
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
                avgScore = avg,
                count = bucket.entries.size,
                minScore = scores.minOrNull() ?: 0,
                maxScore = scores.maxOrNull() ?: 0,
                notes = uniqueNotes,
                tone = toneForScore(avg),
                statusLabel = statusLabelForScore(avg, isFrench),
                phrase = formatContextPhrase(bucket.people, bucket.activity, bucket.place, isFrench)
            )
        }.sortedWith(
            compareByDescending<ContextComboStat> { it.avgScore }
                .thenByDescending { it.count }
                .thenByDescending { it.tagCount }
        )

        val threeTagCombos = allCombos.filter { it.tagCount == 3 }
        val comparisonPool = if (threeTagCombos.size >= 2) threeTagCombos else allCombos

        val autoComparison = if (comparisonPool.size >= 2) {
            val best = comparisonPool.first()
            val contrast = comparisonPool.last()
            if (best.key != contrast.key && (best.avgScore - contrast.avgScore) >= 0.3) {
                buildComparison(best, contrast, isFrench, isCustom = false)
            } else {
                null
            }
        } else {
            null
        }

        // Offline note keyword & context correlation
        val notedEntries = entries.filter { it.note.trim().isNotEmpty() }
        val overallAvg = entries.map { it.score }.average()

        data class KeywordBucket(
            val displayCounts: MutableMap<String, Int> = mutableMapOf(),
            val scores: MutableList<Int> = mutableListOf(),
            val contextCounts: MutableMap<String, Int> = mutableMapOf(),
            val sampleNotes: MutableList<Pair<String, Int>> = mutableListOf()
        )

        val keywordBuckets = mutableMapOf<String, KeywordBucket>()
        for (entry in notedEntries) {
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
                bucket.scores.add(entry.score)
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
            .filter { it.value.scores.size >= 2 }
            .map { (norm, bucket) ->
                val avg = bucket.scores.average()
                val displayWord = bucket.displayCounts.entries.maxByOrNull { it.value }?.key ?: norm
                val topTags = bucket.contextCounts.entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { it.key }
                val sampleNote = if (avg >= 6.0) {
                    bucket.sampleNotes.maxByOrNull { it.second }?.first.orEmpty()
                } else {
                    bucket.sampleNotes.minByOrNull { it.second }?.first.orEmpty()
                }

                NoteKeywordCorrelation(
                    normalizedWord = norm,
                    displayWord = displayWord,
                    avgScore = avg,
                    count = bucket.scores.size,
                    topContextTags = topTags,
                    sampleNote = sampleNote,
                    tone = toneForScore(avg)
                )
            }
            .sortedWith(
                compareByDescending<NoteKeywordCorrelation> { abs(it.avgScore - overallAvg) }
                    .thenByDescending { it.count }
            )
            .take(6)

        var brightestSnapshot: NoteContextSnapshot? = null
        var toughestSnapshot: NoteContextSnapshot? = null
        if (notedEntries.size >= 2) {
            val sortedByScore = notedEntries.sortedByDescending { it.score }
            val high = sortedByScore.first()
            val low = sortedByScore.last()
            if (high.id != low.id) {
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
            notedEntryCount = notedEntries.size
        )
    }
}
