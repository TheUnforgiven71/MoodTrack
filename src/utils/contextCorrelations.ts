import { HtmlMoodEntry, Language } from '../types';

export type ContextTone = 'positive' | 'balanced' | 'challenging';

export interface ContextComboStat {
  key: string;
  people: string;
  activity: string;
  place: string;
  tagCount: number;
  avgScore: number;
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
}

export interface NoteKeywordCorrelation {
  normalizedWord: string;
  displayWord: string;
  avgScore: number;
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
}

const STOPWORDS = new Set([
  // English grammatical stopwords
  'the', 'and', 'for', 'are', 'but', 'not', 'you', 'all', 'can', 'had', 'her', 'was', 'one',
  'our', 'out', 'day', 'get', 'has', 'him', 'his', 'how', 'its', 'may', 'now', 'see', 'she',
  'too', 'use', 'way', 'who', 'did', 'let', 'put', 'say', 'too', 'also', 'back', 'been',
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
  isCustom = false
): ContextComparison {
  const isFr = lang === 'fr';
  const sentence = isFr
    ? `Contexte ${best.phrase} : moyenne de ${fmt(best.avgScore)}/10 (${best.statusLabel}) — contre ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}) ${contrast.phrase}.`
    : `${formatContextPhrase(best.people, best.activity, best.place, 'en', true)}, mood averaged ${fmt(best.avgScore)}/10 (${best.statusLabel}) — compared to ${contrast.phrase} at ${fmt(contrast.avgScore)}/10 (${contrast.statusLabel}).`;

  return { best, contrast, sentence, isCustom };
}

export function analyzeContextAndNoteCorrelations(
  entries: HtmlMoodEntry[],
  lang: Language
): ContextAndNoteAnalysis {
  if (entries.length === 0) {
    return {
      combos: [],
      autoComparison: null,
      noteKeywords: [],
      noteExtremes: null,
      notedEntryCount: 0,
    };
  }

  // 1. Group by multi-tag context combinations (at least 2 of people / activity / place)
  const comboMap = new Map<
    string,
    {
      people: string;
      activity: string;
      place: string;
      tagCount: number;
      scores: number[];
      entries: HtmlMoodEntry[];
    }
  >();

  entries.forEach((e) => {
    const people = (e.people || '').trim();
    const activity = (e.activity || '').trim();
    const place = (e.place || '').trim();
    const tagCount = (people ? 1 : 0) + (activity ? 1 : 0) + (place ? 1 : 0);
    if (tagCount < 2) return;

    const key = `${people}|${activity}|${place}`;
    const bucket = comboMap.get(key);
    if (bucket) {
      bucket.scores.push(e.score);
      bucket.entries.push(e);
    } else {
      comboMap.set(key, {
        people,
        activity,
        place,
        tagCount,
        scores: [e.score],
        entries: [e],
      });
    }
  });

  const allCombos: ContextComboStat[] = Array.from(comboMap.entries()).map(([key, b]) => {
    const avgScore = b.scores.reduce((s, v) => s + v, 0) / b.scores.length;
    const minScore = Math.min(...b.scores);
    const maxScore = Math.max(...b.scores);
    const sortedEntries = [...b.entries].sort((a, c) =>
      avgScore >= 6 ? c.score - a.score : a.score - c.score
    );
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
      count: b.scores.length,
      minScore,
      maxScore,
      notes: uniqueNotes.slice(0, 3),
      tone: toneForScore(avgScore),
      statusLabel: statusLabelForScore(avgScore, lang),
      phrase: formatContextPhrase(b.people, b.activity, b.place, lang),
    };
  });

  allCombos.sort(
    (a, b) =>
      b.avgScore - a.avgScore ||
      b.count - a.count ||
      b.tagCount - a.tagCount
  );

  // Prefer 3-tag combos for the auto comparison if at least 2 distinct 3-tag combos exist
  const threeTagCombos = allCombos.filter((c) => c.tagCount === 3);
  const comparisonPool = threeTagCombos.length >= 2 ? threeTagCombos : allCombos;

  let autoComparison: ContextComparison | null = null;
  if (comparisonPool.length >= 2) {
    const best = comparisonPool[0];
    const contrast = comparisonPool[comparisonPool.length - 1];
    if (best.key !== contrast.key && best.avgScore - contrast.avgScore >= 0.3) {
      autoComparison = buildContextComparison(best, contrast, lang, false);
    }
  }

  // 2. Analyze notes & their co-occurring context tags (100% offline keyword mining)
  const notedEntries = entries.filter((e) => (e.note || '').trim().length > 0);
  const overallAvg = entries.reduce((s, e) => s + e.score, 0) / entries.length;

  const keywordMap = new Map<
    string,
    {
      displayCounts: Map<string, number>;
      scores: number[];
      contextCounts: Map<string, number>;
      sampleNotes: { note: string; score: number }[];
    }
  >();

  notedEntries.forEach((e) => {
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
          scores: [],
          contextCounts: new Map(),
          sampleNotes: [],
        };
        keywordMap.set(norm, bucket);
      }

      const lowerDisplay = cleanRaw.toLowerCase();
      bucket.displayCounts.set(lowerDisplay, (bucket.displayCounts.get(lowerDisplay) || 0) + 1);
      bucket.scores.push(e.score);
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
    .filter(([, b]) => b.scores.length >= 2)
    .map(([norm, b]) => {
      const avgScore = b.scores.reduce((s, v) => s + v, 0) / b.scores.length;
      const displayWord =
        Array.from(b.displayCounts.entries()).sort((a, c) => c[1] - a[1])[0]?.[0] || norm;
      const topContextTags = Array.from(b.contextCounts.entries())
        .sort((a, c) => c[1] - a[1])
        .slice(0, 3)
        .map(([tag]) => tag);
      const representativeNote =
        [...b.sampleNotes].sort((a, c) =>
          avgScore >= 6 ? c.score - a.score : a.score - c.score
        )[0]?.note || '';

      return {
        normalizedWord: norm,
        displayWord,
        avgScore,
        count: b.scores.length,
        topContextTags,
        sampleNote: representativeNote,
        tone: toneForScore(avgScore),
      };
    })
    .sort(
      (a, b) =>
        Math.abs(b.avgScore - overallAvg) - Math.abs(a.avgScore - overallAvg) ||
        b.count - a.count
    )
    .slice(0, 6);

  // 3. Note extremes linked to context (always insightful even before keywords repeat)
  let noteExtremes: ContextAndNoteAnalysis['noteExtremes'] = null;
  if (notedEntries.length >= 2) {
    const sortedByScore = [...notedEntries].sort((a, b) => b.score - a.score);
    const highest = sortedByScore[0];
    const lowest = sortedByScore[sortedByScore.length - 1];
    if (highest.id !== lowest.id) {
      const makeLabel = (entry: HtmlMoodEntry) =>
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
    notedEntryCount: notedEntries.length,
  };
}
