import { Language, MoodEntry } from '../types';
import { formatContextPhrase } from './contextCorrelations';

export type PredictionConfidence = 'low' | 'medium' | 'high';

export interface ContextDriver {
  phrase: string;
  tagsLine: string;
  avgScore: number;
  count: number;
  isWeekdaySpecific: boolean;
}

export interface DayPrediction {
  dateIsoDay: string;
  dayOfWeekIndex: number; // 0 = Mon .. 6 = Sun
  dayLabelShort: string;
  dayLabelFull: string;
  dateLabel: string;
  predictedScore: number;
  weekdayAvg: number | null;
  weekdayCount: number;
  lowRate: number;
  isLowRisk: boolean;
  confidence: PredictionConfidence;
  drivers: ContextDriver[];
  counterbalance: ContextDriver | null;
  explanation: string;
}

export interface MoodPredictionAnalysis {
  upcomingDays: DayPrediction[];
  lowRiskDays: DayPrediction[];
  hasEnoughData: boolean;
  globalAvg: number;
  analyzedCount: number;
}

const MIN_ENTRIES_FOR_PREDICTIONS = 5;
const RECENCY_HALF_LIFE_DAYS = 21.0;
const RECENCY_FLOOR = 0.25;
const PRIOR_WEIGHT_WEEKDAY = 2.0;
const PRIOR_WEIGHT_COMBO = 2.0;

function fmt(n: number): string {
  const tenths = Math.round(n * 10);
  return tenths % 10 === 0 ? `${tenths / 10}` : (tenths / 10).toFixed(1);
}

function recencyWeight(entryMillis: number, referenceMillis: number): number {
  const ageDays = Math.max(0, referenceMillis - entryMillis) / 86_400_000;
  return RECENCY_FLOOR + (1 - RECENCY_FLOOR) * Math.pow(0.5, ageDays / RECENCY_HALF_LIFE_DAYS);
}

function getMondayBasedDow(date: Date): number {
  // JS getDay(): 0=Sun..6=Sat -> 0=Mon..6=Sun
  return (date.getDay() + 6) % 7;
}

function toIsoLocalDate(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function capitalize(str: string): string {
  return str.length > 0 ? str.charAt(0).toUpperCase() + str.slice(1) : str;
}

interface ParsedEntry {
  entry: MoodEntry;
  millis: number;
  dowIndex: number;
}

export function analyzeMoodPredictions(
  entries: MoodEntry[],
  lang: Language,
  referenceNow: Date = new Date()
): MoodPredictionAnalysis {
  const isFr = lang === 'fr';
  const parsed: ParsedEntry[] = [];

  for (const entry of entries) {
    const d = new Date(entry.date);
    const ms = d.getTime();
    if (!Number.isFinite(ms)) continue;
    parsed.push({
      entry,
      millis: ms,
      dowIndex: getMondayBasedDow(d),
    });
  }

  if (parsed.length < MIN_ENTRIES_FOR_PREDICTIONS) {
    return {
      upcomingDays: [],
      lowRiskDays: [],
      hasEnoughData: false,
      globalAvg:
        parsed.length === 0
          ? 0
          : parsed.reduce((sum, p) => sum + p.entry.score, 0) / parsed.length,
      analyzedCount: parsed.length,
    };
  }

  const referenceMillis = Math.max(...parsed.map((p) => p.millis));
  const weights = parsed.map((p) => recencyWeight(p.millis, referenceMillis));

  let globalWSum = 0;
  let globalWTot = 0;
  parsed.forEach((p, idx) => {
    const w = weights[idx];
    globalWSum += p.entry.score * w;
    globalWTot += w;
  });
  const globalAvg =
    globalWTot > 0
      ? globalWSum / globalWTot
      : parsed.reduce((sum, p) => sum + p.entry.score, 0) / parsed.length;

  // Global multi-tag context aggregates (tagCount >= 2)
  const globalComboMap = new Map<string, { item: ParsedEntry; weight: number }[]>();
  parsed.forEach((item, idx) => {
    const people = (item.entry.people || '').trim();
    const activity = (item.entry.activity || '').trim();
    const place = (item.entry.place || '').trim();
    const tagCount = (people ? 1 : 0) + (activity ? 1 : 0) + (place ? 1 : 0);
    if (tagCount >= 2) {
      const key = `${people}|${activity}|${place}`;
      const list = globalComboMap.get(key);
      if (list) list.push({ item, weight: weights[idx] });
      else globalComboMap.set(key, [{ item, weight: weights[idx] }]);
    }
  });

  const globalCombos = new Map<
    string,
    {
      key: string;
      people: string;
      activity: string;
      place: string;
      avgScore: number;
      weightedScore: number;
      count: number;
    }
  >();

  globalComboMap.forEach((list, key) => {
    const sample = list[0].item.entry;
    const people = (sample.people || '').trim();
    const activity = (sample.activity || '').trim();
    const place = (sample.place || '').trim();
    const avgScore = list.reduce((s, x) => s + x.item.entry.score, 0) / list.length;
    let wSum = 0;
    let wTot = 0;
    list.forEach(({ item, weight }) => {
      wSum += item.entry.score * weight;
      wTot += weight;
    });
    const weightedScore =
      (wSum + PRIOR_WEIGHT_COMBO * globalAvg) / (wTot + PRIOR_WEIGHT_COMBO);
    globalCombos.set(key, {
      key,
      people,
      activity,
      place,
      avgScore,
      weightedScore,
      count: list.length,
    });
  });

  let bestCounterbalance: ContextDriver | null = null;
  let bestCounterScore = -Infinity;
  globalCombos.forEach((combo) => {
    if (combo.count >= 2 && combo.avgScore >= 6.8 && combo.weightedScore > bestCounterScore) {
      bestCounterScore = combo.weightedScore;
      bestCounterbalance = {
        phrase: formatContextPhrase(combo.people, combo.activity, combo.place, lang),
        tagsLine: [combo.people, combo.activity, combo.place].filter(Boolean).join(' · '),
        avgScore: combo.avgScore,
        count: combo.count,
        isWeekdaySpecific: false,
      };
    }
  });

  const indexedByDow: { item: ParsedEntry; weight: number }[][] = Array.from(
    { length: 7 },
    () => []
  );
  parsed.forEach((item, idx) => {
    indexedByDow[item.dowIndex].push({ item, weight: weights[idx] });
  });

  const localeTag = isFr ? 'fr-FR' : 'en-US';
  const upcomingDays: DayPrediction[] = [];

  for (let offset = 1; offset <= 7; offset++) {
    const targetDate = new Date(
      referenceNow.getFullYear(),
      referenceNow.getMonth(),
      referenceNow.getDate() + offset
    );
    const dow = getMondayBasedDow(targetDate);
    const dayShort = capitalize(
      targetDate.toLocaleDateString(localeTag, { weekday: 'short' }).replace(/\.$/, '')
    );
    const dayFull = capitalize(
      targetDate.toLocaleDateString(localeTag, { weekday: 'long' })
    );
    const dateLabel = `${String(targetDate.getDate()).padStart(2, '0')}/${String(
      targetDate.getMonth() + 1
    ).padStart(2, '0')}`;
    const dateIsoDay = toIsoLocalDate(targetDate);

    const dowItems = indexedByDow[dow];
    const dowCount = dowItems.length;

    if (dowCount === 0) {
      upcomingDays.push({
        dateIsoDay,
        dayOfWeekIndex: dow,
        dayLabelShort: dayShort,
        dayLabelFull: dayFull,
        dateLabel,
        predictedScore: globalAvg,
        weekdayAvg: null,
        weekdayCount: 0,
        lowRate: 0,
        isLowRisk: false,
        confidence: 'low',
        drivers: [],
        counterbalance: bestCounterbalance,
        explanation: '',
      });
      continue;
    }

    let dowWSum = 0;
    let dowWTot = 0;
    dowItems.forEach(({ item, weight }) => {
      dowWSum += item.entry.score * weight;
      dowWTot += weight;
    });
    const rawDowAvg = dowItems.reduce((s, x) => s + x.item.entry.score, 0) / dowCount;
    const weightedDowAvg = dowWTot > 0 ? dowWSum / dowWTot : rawDowAvg;
    const smoothedDowAvg =
      (dowWTot * weightedDowAvg + PRIOR_WEIGHT_WEEKDAY * globalAvg) /
      (dowWTot + PRIOR_WEIGHT_WEEKDAY);
    const lowRate = dowItems.filter((x) => x.item.entry.score <= 5).length / dowCount;

    // Multi-tag combos on this weekday
    const dowComboMap = new Map<string, ParsedEntry[]>();
    dowItems.forEach(({ item }) => {
      const p = (item.entry.people || '').trim();
      const a = (item.entry.activity || '').trim();
      const pl = (item.entry.place || '').trim();
      const tagCount = (p ? 1 : 0) + (a ? 1 : 0) + (pl ? 1 : 0);
      if (tagCount >= 2) {
        const key = `${p}|${a}|${pl}`;
        const list = dowComboMap.get(key);
        if (list) list.push(item);
        else dowComboMap.set(key, [item]);
      }
    });

    const comboDrivers: ContextDriver[] = [];
    dowComboMap.forEach((list, key) => {
      const globalMatch = globalCombos.get(key);
      const dowComboAvg = list.reduce((s, x) => s + x.entry.score, 0) / list.length;
      const dowComboCount = list.length;
      const globalComboCount = globalMatch?.count ?? dowComboCount;
      const globalComboAvg = globalMatch?.avgScore ?? dowComboAvg;

      const isRecurringHere = dowComboCount >= 2;
      const isGloballyRecurring = globalComboCount >= 2;
      const effectiveAvg = isRecurringHere
        ? dowComboAvg
        : (dowComboAvg + globalComboAvg) / 2.0;
      const isLowLeaning = effectiveAvg < 6.0 || effectiveAvg <= globalAvg - 0.6;

      if ((isRecurringHere || isGloballyRecurring) && isLowLeaning) {
        const sample = list[0].entry;
        const p = (sample.people || '').trim();
        const a = (sample.activity || '').trim();
        const pl = (sample.place || '').trim();
        comboDrivers.push({
          phrase: formatContextPhrase(p, a, pl, lang),
          tagsLine: [p, a, pl].filter(Boolean).join(' · '),
          avgScore: isRecurringHere ? dowComboAvg : globalComboAvg,
          count: isRecurringHere ? dowComboCount : globalComboCount,
          isWeekdaySpecific: isRecurringHere,
        });
      }
    });

    comboDrivers.sort(
      (a, b) =>
        Number(b.isWeekdaySpecific) - Number(a.isWeekdaySpecific) ||
        a.avgScore - b.avgScore ||
        b.count - a.count
    );

    let finalDrivers = comboDrivers.slice(0, 2);

    if (finalDrivers.length === 0) {
      const singleTagMap = new Map<string, number[]>();
      dowItems.forEach(({ item }) => {
        [item.entry.people, item.entry.activity, item.entry.place]
          .map((v) => (v || '').trim())
          .filter(Boolean)
          .forEach((tag) => {
            const arr = singleTagMap.get(tag);
            if (arr) arr.push(item.entry.score);
            else singleTagMap.set(tag, [item.entry.score]);
          });
      });

      const singleDrivers: ContextDriver[] = [];
      singleTagMap.forEach((scores, tag) => {
        const avg = scores.reduce((s, v) => s + v, 0) / scores.length;
        if (scores.length >= 2 && (avg < 6.0 || avg <= globalAvg - 0.6)) {
          singleDrivers.push({
            phrase: tag,
            tagsLine: tag,
            avgScore: avg,
            count: scores.length,
            isWeekdaySpecific: true,
          });
        }
      });
      singleDrivers.sort((a, b) => a.avgScore - b.avgScore || b.count - a.count);
      finalDrivers = singleDrivers.slice(0, 2);
    }

    const predictedScore =
      finalDrivers.length > 0
        ? Math.min(
            10,
            Math.max(
              1,
              0.65 * smoothedDowAvg +
                0.35 *
                  (finalDrivers.reduce((s, d) => s + d.avgScore, 0) /
                    finalDrivers.length)
            )
          )
        : Math.min(10, Math.max(1, smoothedDowAvg));

    const hasGlobalLowCombo = finalDrivers.some(
      (d) => !d.isWeekdaySpecific && d.count >= 2 && d.avgScore <= 5.5
    );
    const eligibleSample = dowCount >= 2 || (dowCount === 1 && hasGlobalLowCombo);
    const isLowRisk =
      eligibleSample &&
      (predictedScore <= 5.8 ||
        (globalAvg - predictedScore >= 0.75 && predictedScore < 6.8) ||
        (lowRate >= 0.5 && dowCount >= 2 && predictedScore < 6.5) ||
        (finalDrivers.length > 0 &&
          predictedScore < 6.2 &&
          finalDrivers[0].avgScore <= 5.5));

    const confidence: PredictionConfidence =
      dowCount >= 4 && finalDrivers.some((d) => d.count >= 2)
        ? 'high'
        : dowCount >= 2
        ? 'medium'
        : 'low';

    let explanation = '';
    if (finalDrivers.length > 0) {
      const lead = finalDrivers[0];
      explanation = isFr
        ? `Les ${dayFull.toLowerCase()}s tournent autour de ${fmt(rawDowAvg)}/10 (${dowCount}x) — souvent lié à ${lead.tagsLine} (${fmt(lead.avgScore)}/10 · ${lead.count}x).`
        : `${dayFull}s average ${fmt(rawDowAvg)}/10 (${dowCount}x) — recurring pattern: ${lead.phrase} (${fmt(lead.avgScore)}/10 · ${lead.count}x).`;
    } else {
      const pctLow = Math.round(lowRate * 100);
      explanation = isFr
        ? `Les ${dayFull.toLowerCase()}s sont souvent plus bas (${fmt(rawDowAvg)}/10 sur ${dowCount} saisie(s), ${pctLow}% d'humeurs basses).`
        : `${dayFull}s tend to dip (${fmt(rawDowAvg)}/10 across ${dowCount} entries, ${pctLow}% low moods).`;
    }

    upcomingDays.push({
      dateIsoDay,
      dayOfWeekIndex: dow,
      dayLabelShort: dayShort,
      dayLabelFull: dayFull,
      dateLabel,
      predictedScore,
      weekdayAvg: rawDowAvg,
      weekdayCount: dowCount,
      lowRate,
      isLowRisk,
      confidence,
      drivers: finalDrivers,
      counterbalance: bestCounterbalance,
      explanation,
    });
  }

  const lowRiskDays = upcomingDays
    .filter((d) => d.isLowRisk)
    .sort((a, b) => a.predictedScore - b.predictedScore);

  return {
    upcomingDays,
    lowRiskDays,
    hasEnoughData: true,
    globalAvg,
    analyzedCount: parsed.length,
  };
}
