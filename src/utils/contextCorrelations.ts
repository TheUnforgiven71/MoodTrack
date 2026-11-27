import { MoodEntry, Language } from '../types';

export type ContextTone = 'positive' | 'balanced' | 'challenging';

export interface TagCorrelationStat {
  label: string;
  avg: number;
  weightedAvg: number;
  count: number;
}

export interface ContextComboStat {
  key: string;
  people: string;
  activity: string;
  place: string;
  tagCount: number;
  avgScore: number;
  weightedScore: number;
  effectiveCount: number;
  count: number;
  minScore: number;
  maxScore: number;
  notes: string[];
  tone: ContextTone;
  statusLabel: string;
  phrase: string;
}

export interface ContextComparison {
  best: ContextComboStat;
  contrast: ContextComboStat;
  sentence: string;
  isCustom: boolean;
  isWeighted: boolean;
}

export interface NoteKeywordCorrelation {
  normalizedWord: string;
  displayWord: string;
  avgScore: number;
  weightedScore: number;
  effectiveCount: number;
  count: number;
  topContextTags: string[];
  sampleNote: string;
  tone: ContextTone;
}

export interface NoteContextSnapshot {
  score: number;
  note: string;
  contextLabel: string;
  tone: ContextTone;
}

export interface ContextAndNoteAnalysis {
  combos: ContextComboStat[];
  autoComparison: ContextComparison | null;
  noteKeywords: NoteKeywordCorrelation[];
  noteExtremes: {
    brightest: NoteContextSnapshot;
    toughest: NoteContextSnapshot;
  } | null;
  notedEntryCount: number;
  isWeighted: boolean;
  rawBaseline: number;
  weightedBaseline: number;
}

const PRIOR_WEIGHT_COMBO = 3.0;
const PRIOR_WEIGHT_KEYWORD = 2.0;
const RECENCY_HALF_LIFE_DAYS = 14.0;
const RECENCY_FLOOR = 0.25;

const STOPWORDS = new Set([
  // English grammatical stopwords
  'the', 'and', 'for', 'are', 'but', 'not', 'you', 'all', 'can', 'had', 'her', 'was', 'one',
  'our', 'out', 'day', 'get', 'has', 'him', 'his', 'how', 'its', 'may', 'now', 'see', 'she',
  'too', 'use', 'way', 'who', 'did', 'let', 'put', 'say', 'also', 'back', 'been',
  'from', 'have', 'here', 'into', 'just', 'like', 'make', 'more', 'much', 'must', 'only',
  'over', 'some', 'such', 'take', 'than', 'that', 'them', 'then', 'they', 'this', 'very',
  'want', 'were', 'what', 'when', 'with', 'will', 'your', 'about', 'after', 'again',
  'being', 'could', 'doing', 'every', 'first', 'going', 'other', 'really', 'should',
  'still', 'there', 'these', 'thing', 'think', 'those', 'today', 'under', 'until',
  'where', 'which', 'while', 'would', 'little', 'bit', 'felt', 'feel', 'feeling',
  // French grammatical stopwords (normalized without accents)
  'les', 'des', 'une', 'est', 'sont', 'dans', 'pour', 'avec', 'sans', 'sous', 'sur',
  'par', 'pas', 'plus', 'mais', 'donc', 'car', 'que', 'qui', 'quoi', 'dont', 'mon',
  'ton', 'son', 'mes', 'tes', 'ses', 'nos', 'vos', 'leur', 'leurs', 'cette', 'cet',
  'ces', 'cela', 'ceci', 'tout', 'tous', 'toute', 'toutes', 'tres', 'trop', 'peu',
  'bien', 'aussi', 'encore', 'deja', 'alors', 'apres', 'avant', 'entre', 'vers',
  'chez', 'etre', 'avoir', 'faire', 'fait', 'suis', 'etais', 'etait', 'etaient',
  'ete', 'ai', 'as', 'avons', 'avez', 'ont', 'avait', 'avaient', 'sera', 'et', 'ou',
  'au', 'aux', 'du', 'de', 'la', 'le', 'un', 'en', 'ce', 'se', 'ne', 'me', 'te',
  'nous', 'vous', 'ils', 'elles', 'lui', 'elle', 'moi', 'toi', 'soi', 'y', 'a',
  'aujourd', 'hui', 'hier', 'demain', 'jour', 'journee', 'moment', 'moments',
  'quand', 'comme', 'meme', 'rien', 'autre', 'autres', 'peut', 'faut', 'fois',
]);

function normalizeToken(raw: string): string {
  return raw
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .trim();
}

function fmt(n: number): string {
  const tenths = Math.round(n * 10);
  return tenths % 10 === 0 ? `${tenths / 10}` : (tenths / 10).toFixed(1);
}

function parseEntryMillis(dateIso: string): number | null {
  const ms = Date.parse(dateIso);
  return Number.isFinite(ms) ? ms : null;
}

function entryRecencyWeight(entryMillis: number | null, referenceMillis: number | null): number {
  if (entryMillis === null || referenceMillis === null) return 1.0;
  const ageDays = Math.max(0, referenceMillis - entryMillis) / 86_400_000;
  return RECENCY_FLOOR + (1 - RECENCY_FLOOR) * Math.pow(0.5, ageDays / RECENCY_HALF_LIFE_DAYS);
}

function computeWeights(entries: MoodEntry[]): { weights: number[]; weightedAvg: number } {
  if (entries.length === 0) return { weights: [], weightedAvg: 0 };
  const timestamps = entries.map((e) => parseEntryMillis(e.date));
  const validTs = timestamps.filter((t): t is number => t !== null);
  const referenceMillis = validTs.length > 0 ? Math.max(...validTs) : null;
  const weights = timestamps.map((ts) => entryRecencyWeight(ts, referenceMillis));

  let weightedSum = 0;
  let totalWeight = 0;
  entries.forEach((entry, idx) => {
    const w = weights[idx];
    weightedSum += entry.score * w;
    totalWeight += w;
  });
  const weightedAvg =
    totalWeight > 0
      ? weightedSum / totalWeight
      : entries.reduce((sum, e) => sum + e.score, 0) / entries.length;
  return { weights, weightedAvg };
}

function bayesianWeightedScore(
  items: { score: number; weight: number }[],
  priorBaseline: number,
  priorStrength: number
): { weightedScore: number; effectiveCount: number } {
  let weightedScoreSum = 0;
  let effectiveWeight = 0;
  for (const item of items) {
    weightedScoreSum += item.score * item.weight;
    effectiveWeight += item.weight;
  }
  const denom = effectiveWeight + priorStrength;
  const weightedScore =
    denom > 0 ? (weightedScoreSum + priorStrength * priorBaseline) / denom : priorBaseline;
  return { weightedScore, effectiveCount: effectiveWeight };
}

export function toneForScore(score: number): ContextTone {
  if (score >= 6.8) return 'positive';
  if (score >= 4.8) return 'balanced';
  return 'challenging';
}

function statusLabelForScore(score: number, lang: Language): string {
  const isFr = lang === 'fr';
  if (score >= 7.5) return isFr ? 'très bien' : 'feeling great';
  if (score >= 6.0) return isFr ? 'plutôt bien' : 'feeling fine';
  if (score >= 4.5) return isFr ? 'mitigé' : 'mixed / neutral';
  return isFr ? 'pas au top' : 'not ok';
}

export function formatContextPhrase(
  people: string,
  activity: string,
  place: string,
  lang: Language,
  capitalize = false
): string {
  let phrase = '';
  if (lang === 'fr') {
    const parts: string[] = [];
    if (people) parts.push(`avec ${people}`);
    if (activity) parts.push(activity);
    if (place) parts.push(`à ${place}`);
    phrase = parts.join(' · ');
  } else {
    const parts: string[] = [];
    if (people) parts.push(`with ${people}`);
    if (activity) parts.push(`doing ${activity}`);
    if (place) parts.push(`at ${place}`);
    phrase = parts.join(' ');
  }
  if (capitalize && phrase.length > 0) {
    return phrase.charAt(0).toUpperCase() + phrase.slice(1);
  }
  return phrase;
}

export function buildContextComparison(
  best: ContextComboStat,
  contrast: ContextComboStat,
  lang: Language,
  isCustom = false,
  weighted = false
): ContextComparison {
  const isFr = lang === 'fr';
  const sentence = weighted
    ? isFr
      ? `Meilleur pondéré (${best.phrase}) : ${fmt(best.weightedScore)}/10 (moy. brute ${fmt(best.avgScore)}/10 · ${best.count}x, ${best.statusLabel}) — contre ${contrast.phrase} à ${fmt(contrast.weightedScore)}/10 (moy. brute ${fmt(contrast.avgScore)}/10 · ${contrast.count}x, ${contrast.statusLabel}).`
      : `Weighted best: ${formatContextPhrase(best.people, best.activity, best.place, 'en', true)} scored ${fmt(best.weightedScore)}/10 (raw avg ${fmt(best.avgScore)}/10 · ${best.count}x, ${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.weightedScore)}/10 (raw avg ${fmt(contrast.avgScore)}/10 · ${contrast.count}x, ${contrast.statusLabel}).`
    : isFr
    ? `Contexte ${best.phrase} : moyenne de ${fmt(best.avgScore)}/10 (${best.statusLabel}) — contre ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}) ${contrast.phrase}.`
    : `${formatContextPhrase(best.people, best.activity, best.place, 'en', true)}, mood averaged ${fmt(best.avgScore)}/10 (${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}).`;

  return { best, contrast, sentence, isCustom, isWeighted: weighted };
}

export function computeTagCorrelations(
  entries: MoodEntry[],
  weighted: boolean,
  selector: (e: MoodEntry) => string | undefined
): TagCorrelationStat[] {
  if (entries.length === 0) return [];
  const { weights, weightedAvg: weightedBaseline } = computeWeights(entries);
  const buckets = new Map<string, { score: number; weight: number }[]>();

  entries.forEach((entry, idx) => {
    const label = (selector(entry) || '').trim();
    if (!label) return;
    const list = buckets.get(label);
    if (list) {
      list.push({ score: entry.score, weight: weights[idx] });
    } else {
      buckets.set(label, [{ score: entry.score, weight: weights[idx] }]);
    }
  });

  return Array.from(buckets.entries())
    .map(([label, items]) => {
      const avg = items.reduce((s, it) => s + it.score, 0) / items.length;
      const { weightedScore: weightedAvg } = bayesianWeightedScore(
        items,
        weightedBaseline,
        PRIOR_WEIGHT_COMBO
      );
      return {
        label,
        avg,
        weightedAvg,
        count: items.length,
      };
    })
    .sort((a, b) =>
      weighted
        ? b.weightedAvg - a.weightedAvg || b.count - a.count
        : b.avg - a.avg || b.count - a.count
    );
}

export function analyzeContextAndNoteCorrelations(
  entries: MoodEntry[],
  lang: Language,
  weighted = false
): ContextAndNoteAnalysis {
  if (entries.length === 0) {
    return {
      combos: [],
      autoComparison: null,
      noteKeywords: [],
      noteExtremes: null,
      notedEntryCount: 0,
      isWeighted: weighted,
      rawBaseline: 0,
      weightedBaseline: 0,
    };
  }

  const overallAvg = entries.reduce((s, e) => s + e.score, 0) / entries.length;
  const { weights: entryWeights, weightedAvg: weightedBaseline } = computeWeights(entries);

  // 1. Group by multi-tag context combinations (at least 2 of people / activity / place)
  const comboMap = new Map<
    string,
    {
      people: string;
      activity: string;
      place: string;
      tagCount: number;
      items: { entry: MoodEntry; weight: number }[];
    }
  >();

  entries.forEach((e, idx) => {
    const people = (e.people || '').trim();
    const activity = (e.activity || '').trim();
    const place = (e.place || '').trim();
    const tagCount = (people ? 1 : 0) + (activity ? 1 : 0) + (place ? 1 : 0);
    if (tagCount < 2) return;

    const key = `${people}|${activity}|${place}`;
    const bucket = comboMap.get(key);
    const w = entryWeights[idx];
    if (bucket) {
      bucket.items.push({ entry: e, weight: w });
    } else {
      comboMap.set(key, {
        people,
        activity,
        place,
        tagCount,
        items: [{ entry: e, weight: w }],
      });
    }
  });

  const allCombos: ContextComboStat[] = Array.from(comboMap.entries()).map(([key, b]) => {
    const scores = b.items.map((it) => it.entry.score);
    const avgScore = scores.reduce((s, v) => s + v, 0) / scores.length;
    const { weightedScore, effectiveCount } = bayesianWeightedScore(
      b.items.map((it) => ({ score: it.entry.score, weight: it.weight })),
      weightedBaseline,
      PRIOR_WEIGHT_COMBO
    );
    const displayScore = weighted ? weightedScore : avgScore;

    const minScore = Math.min(...scores);
    const maxScore = Math.max(...scores);
    const sortedEntries = b.items
      .map((it) => it.entry)
      .sort((a, c) => (displayScore >= 6 ? c.score - a.score : a.score - c.score));
    const uniqueNotes: string[] = [];
    sortedEntries.forEach((entry) => {
      const n = (entry.note || '').trim();
      if (n && !uniqueNotes.includes(n)) {
        uniqueNotes.push(n);
      }
    });

    return {
      key,
      people: b.people,
      activity: b.activity,
      place: b.place,
      tagCount: b.tagCount,
      avgScore,
      weightedScore,
      effectiveCount,
      count: scores.length,
      minScore,
      maxScore,
      notes: uniqueNotes.slice(0, 3),
      tone: toneForScore(displayScore),
      statusLabel: statusLabelForScore(displayScore, lang),
      phrase: formatContextPhrase(b.people, b.activity, b.place, lang),
    };
  });

  allCombos.sort((a, b) =>
    weighted
      ? b.weightedScore - a.weightedScore ||
        b.effectiveCount - a.effectiveCount ||
        b.tagCount - a.tagCount
      : b.avgScore - a.avgScore || b.count - a.count || b.tagCount - a.tagCount
  );

  // Prefer 3-tag combos for the auto comparison if at least 2 distinct 3-tag combos exist
  const threeTagCombos = allCombos.filter((c) => c.tagCount === 3);
  const comparisonPool = threeTagCombos.length >= 2 ? threeTagCombos : allCombos;

  const minDiff = weighted ? 0.15 : 0.3;
  let autoComparison: ContextComparison | null = null;
  if (comparisonPool.length >= 2) {
    const best = comparisonPool[0];
    const contrast = comparisonPool[comparisonPool.length - 1];
    const bestScore = weighted ? best.weightedScore : best.avgScore;
    const contrastScore = weighted ? contrast.weightedScore : contrast.avgScore;
    if (best.key !== contrast.key && bestScore - contrastScore >= minDiff) {
      autoComparison = buildContextComparison(best, contrast, lang, false, weighted);
    }
  }

  // 2. Analyze notes & their co-occurring context tags (100% offline keyword mining)
  const notedIndexed = entries
    .map((e, idx) => ({ entry: e, weight: entryWeights[idx] }))
    .filter((it) => (it.entry.note || '').trim().length > 0);

  const keywordMap = new Map<
    string,
    {
      displayCounts: Map<string, number>;
      scoresWithWeights: { score: number; weight: number }[];
      contextCounts: Map<string, number>;
      sampleNotes: { note: string; score: number }[];
    }
  >();

  notedIndexed.forEach(({ entry: e, weight }) => {
    const note = (e.note || '').trim();
    const rawTokens = note.split(/[\s,.;:!?()"'’«»/\\[\]{}–—-]+/).filter(Boolean);
    const seenInThisEntry = new Set<string>();

    rawTokens.forEach((raw) => {
      const cleanRaw = raw.replace(/^[^a-zA-ZÀ-ÿ0-9]+|[^a-zA-ZÀ-ÿ0-9]+$/g, '');
      const norm = normalizeToken(cleanRaw);
      if (norm.length < 3 || /^\d+$/.test(norm) || STOPWORDS.has(norm)) return;
      if (seenInThisEntry.has(norm)) return;
      seenInThisEntry.add(norm);

      let bucket = keywordMap.get(norm);
      if (!bucket) {
        bucket = {
          displayCounts: new Map(),
          scoresWithWeights: [],
          contextCounts: new Map(),
          sampleNotes: [],
        };
        keywordMap.set(norm, bucket);
      }

      const lowerDisplay = cleanRaw.toLowerCase();
      bucket.displayCounts.set(lowerDisplay, (bucket.displayCounts.get(lowerDisplay) || 0) + 1);
      bucket.scoresWithWeights.push({ score: e.score, weight });
      bucket.sampleNotes.push({ note, score: e.score });

      [e.people, e.activity, e.place].forEach((tag) => {
        const t = (tag || '').trim();
        if (t) {
          bucket!.contextCounts.set(t, (bucket!.contextCounts.get(t) || 0) + 1);
        }
      });
    });
  });

  const noteKeywords: NoteKeywordCorrelation[] = Array.from(keywordMap.entries())
    .filter(([, b]) => b.scoresWithWeights.length >= 2)
    .map(([norm, b]) => {
      const avgScore =
        b.scoresWithWeights.reduce((s, v) => s + v.score, 0) / b.scoresWithWeights.length;
      const { weightedScore, effectiveCount } = bayesianWeightedScore(
        b.scoresWithWeights,
        weightedBaseline,
        PRIOR_WEIGHT_KEYWORD
      );
      const displayScore = weighted ? weightedScore : avgScore;

      const displayWord =
        Array.from(b.displayCounts.entries()).sort((a, c) => c[1] - a[1])[0]?.[0] || norm;
      const topContextTags = Array.from(b.contextCounts.entries())
        .sort((a, c) => c[1] - a[1])
        .slice(0, 3)
        .map(([tag]) => tag);
      const representativeNote =
        [...b.sampleNotes].sort((a, c) =>
          displayScore >= 6 ? c.score - a.score : a.score - c.score
        )[0]?.note || '';

      return {
        normalizedWord: norm,
        displayWord,
        avgScore,
        weightedScore,
        effectiveCount,
        count: b.scoresWithWeights.length,
        topContextTags,
        sampleNote: representativeNote,
        tone: toneForScore(displayScore),
      };
    })
    .sort((a, b) =>
      weighted
        ? Math.abs(b.weightedScore - weightedBaseline) -
            Math.abs(a.weightedScore - weightedBaseline) ||
          b.effectiveCount - a.effectiveCount
        : Math.abs(b.avgScore - overallAvg) - Math.abs(a.avgScore - overallAvg) ||
          b.count - a.count
    )
    .slice(0, 6);

  // 3. Note extremes linked to context (always insightful even before keywords repeat)
  let noteExtremes: ContextAndNoteAnalysis['noteExtremes'] = null;
  if (notedIndexed.length >= 2) {
    const notedEntries = notedIndexed.map((it) => it.entry);
    const sortedByScore = [...notedEntries].sort((a, b) => b.score - a.score);
    const highest = sortedByScore[0];
    const lowest = sortedByScore[sortedByScore.length - 1];
    if (highest.id !== lowest.id && highest.score > lowest.score) {
      const makeLabel = (entry: MoodEntry) =>
        [entry.people, entry.activity, entry.place]
          .map((v) => (v || '').trim())
          .filter(Boolean)
          .join(' · ');

      noteExtremes = {
        brightest: {
          score: highest.score,
          note: (highest.note || '').trim(),
          contextLabel: makeLabel(highest),
          tone: toneForScore(highest.score),
        },
        toughest: {
          score: lowest.score,
          note: (lowest.note || '').trim(),
          contextLabel: makeLabel(lowest),
          tone: toneForScore(lowest.score),
        },
      };
    }
  }

  return {
    combos: allCombos,
    autoComparison,
    noteKeywords,
    noteExtremes,
    notedEntryCount: notedIndexed.length,
    isWeighted: weighted,
    rawBaseline: overallAvg,
    weightedBaseline,
  };
}
