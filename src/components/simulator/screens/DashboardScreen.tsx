import React, { useMemo, useState } from 'react';
import { Language, HtmlMoodEntry, MoodOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Filter, Smile, MapPin, Flame, Brain, Calendar, Radar, BarChart3, Sparkles, GitCompare, MessageSquareText, RotateCcw } from 'lucide-react';
import { DailyActivityHeatmap } from '../charts/DailyActivityHeatmap';
import { MoodCalendarView } from '../charts/MoodCalendarView';
import { MoodSpiderChart } from '../charts/MoodSpiderChart';
import { generate7DayMoodSummary } from '../../../utils/moodSummary';
import {
  analyzeContextAndNoteCorrelations,
  buildContextComparison,
} from '../../../utils/contextCorrelations';

interface DashboardScreenProps {
  lang: Language;
  entries: HtmlMoodEntry[];
  moods: MoodOption[];
}

function toLocalDateKey(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function dateKeyToUtcDayNumber(dateKey: string): number {
  const [y, m, d] = dateKey.split('-').map(Number);
  return Math.floor(Date.UTC(y, m - 1, d) / 86400000);
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({ lang, entries, moods }) => {
  const t = I18N[lang];
  const summary7d = useMemo(() => generate7DayMoodSummary(entries, lang), [entries, lang]);
  const [timeFilter, setTimeFilter] = useState<'all' | 'today' | 'this_week' | 'this_month' | 'last_30' | 'custom'>('all');
  const [grouping, setGrouping] = useState<'latest' | 'day' | 'week'>('latest');
  const [statsTab, setStatsTab] = useState<'radar' | 'bars'>('radar');
  const [customStart, setCustomStart] = useState<string>('');
  const [customEnd, setCustomEnd] = useState<string>('');
  const [selectedContrastKey, setSelectedContrastKey] = useState<string | null>(null);
  const [showAllCombos, setShowAllCombos] = useState<boolean>(false);

  // Filter entries using local calendar boundaries
  const filteredEntries = useMemo(() => {
    const now = new Date();
    return entries.filter((e) => {
      const entryDate = new Date(e.date);
      if (Number.isNaN(entryDate.getTime())) return false;

      if (timeFilter === 'today') {
        const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
        return entryDate >= startOfToday;
      }
      if (timeFilter === 'this_week') {
        const startOfWeek = new Date(now);
        const day = startOfWeek.getDay();
        startOfWeek.setDate(startOfWeek.getDate() - day + (day === 0 ? -6 : 1));
        startOfWeek.setHours(0, 0, 0, 0);
        return entryDate >= startOfWeek;
      }
      if (timeFilter === 'this_month') {
        return entryDate >= new Date(now.getFullYear(), now.getMonth(), 1);
      }
      if (timeFilter === 'last_30') {
        return entryDate >= new Date(now.getTime() - 30 * 86400000);
      }
      if (timeFilter === 'custom') {
        if (customStart && entryDate < new Date(`${customStart}T00:00:00`)) return false;
        if (customEnd && entryDate > new Date(`${customEnd}T23:59:59.999`)) return false;
        return true;
      }
      return true;
    });
  }, [entries, timeFilter, customStart, customEnd]);

  // Average score & Top place
  const avgScore = useMemo(
    () =>
      filteredEntries.length > 0
        ? (filteredEntries.reduce((sum, e) => sum + e.score, 0) / filteredEntries.length).toFixed(1)
        : '-',
    [filteredEntries]
  );

  const topPlace = useMemo(() => {
    const placeCounts: Record<string, number> = {};
    filteredEntries.forEach((e) => {
      if (e.place) placeCounts[e.place] = (placeCounts[e.place] || 0) + 1;
    });
    const keys = Object.keys(placeCounts);
    return keys.length > 0
      ? keys.reduce((a, b) => (placeCounts[a] > placeCounts[b] ? a : b))
      : '-';
  }, [filteredEntries]);

  // Streak calculation using local calendar dates & DST-safe day diffs
  const { currentStreak, maxStreak } = useMemo(() => {
    const uniqueSet = new Set<string>();
    entries.forEach((e) => {
      const d = new Date(e.date);
      if (!Number.isNaN(d.getTime())) {
        uniqueSet.add(toLocalDateKey(d));
      }
    });
    const uniqueDates = [...uniqueSet].sort();
    let best = 0;
    let temp = 0;

    for (let i = 0; i < uniqueDates.length; i++) {
      if (i === 0) {
        temp = 1;
      } else {
        const diff = dateKeyToUtcDayNumber(uniqueDates[i]) - dateKeyToUtcDayNumber(uniqueDates[i - 1]);
        temp = diff === 1 ? temp + 1 : 1;
      }
      if (temp > best) best = temp;
    }

    const now = new Date();
    const todayStr = toLocalDateKey(now);
    const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1);
    const yesterdayStr = toLocalDateKey(yesterday);

    let current = 0;
    if (uniqueSet.has(todayStr) || uniqueSet.has(yesterdayStr)) {
      const cursor = uniqueSet.has(todayStr)
        ? new Date(now.getFullYear(), now.getMonth(), now.getDate())
        : yesterday;
      while (uniqueSet.has(toLocalDateKey(cursor))) {
        current++;
        cursor.setDate(cursor.getDate() - 1);
      }
    }

    return { currentStreak: current, maxStreak: best };
  }, [entries]);

  // Distribution
  const { topCount, posCount, neuCount, diffCount, total } = useMemo(() => {
    let top = 0;
    let pos = 0;
    let neu = 0;
    let diff = 0;
    filteredEntries.forEach((e) => {
      if (e.score >= 8) top++;
      else if (e.score >= 6) pos++;
      else if (e.score >= 4) neu++;
      else diff++;
    });
    return {
      topCount: top,
      posCount: pos,
      neuCount: neu,
      diffCount: diff,
      total: filteredEntries.length || 1,
    };
  }, [filteredEntries]);

  // Weekdays (Monday = 0, Sunday = 6)
  const { weekdaySums, weekdayCounts } = useMemo(() => {
    const sums = [0, 0, 0, 0, 0, 0, 0];
    const counts = [0, 0, 0, 0, 0, 0, 0];
    const weekdayIndexMap = [6, 0, 1, 2, 3, 4, 5]; // Sunday is 6

    filteredEntries.forEach((e) => {
      const idx = weekdayIndexMap[new Date(e.date).getDay()];
      sums[idx] += e.score;
      counts[idx]++;
    });
    return { weekdaySums: sums, weekdayCounts: counts };
  }, [filteredEntries]);

  // Correlations
  const { actCorrelations, placeCorrelations, peopleCorrelations } = useMemo(() => {
    const calcCorrelation = (key: 'activity' | 'place' | 'people') => {
      const sums: Record<string, number> = {};
      const counts: Record<string, number> = {};
      filteredEntries.forEach((e) => {
        const val = e[key];
        if (val) {
          sums[val] = (sums[val] || 0) + e.score;
          counts[val] = (counts[val] || 0) + 1;
        }
      });
      return Object.keys(sums)
        .map((item) => ({
          label: item,
          avg: (sums[item] / counts[item]).toFixed(1),
          count: counts[item],
        }))
        .sort((a, b) => Number(b.avg) - Number(a.avg));
    };

    return {
      actCorrelations: calcCorrelation('activity'),
      placeCorrelations: calcCorrelation('place'),
      peopleCorrelations: calcCorrelation('people'),
    };
  }, [filteredEntries]);

  const contextAnalysis = useMemo(
    () => analyzeContextAndNoteCorrelations(filteredEntries, lang),
    [filteredEntries, lang]
  );

  const activeComparison = useMemo(() => {
    const auto = contextAnalysis.autoComparison;
    const combos = contextAnalysis.combos;
    if (combos.length < 2) return auto;

    const topCombo = auto ? auto.best : combos[0];
    if (selectedContrastKey && selectedContrastKey !== topCombo.key) {
      const target = combos.find((c) => c.key === selectedContrastKey);
      if (target) {
        return buildContextComparison(topCombo, target, lang, true);
      }
    }
    return auto;
  }, [contextAnalysis, selectedContrastKey, lang]);

  // Evolution Chart Data (By Day / By Week)
  const getWeekKey = (d: Date) => {
    const date = new Date(d.getTime());
    date.setHours(0, 0, 0, 0);
    date.setDate(date.getDate() + 3 - ((date.getDay() + 6) % 7));
    const week1 = new Date(date.getFullYear(), 0, 4);
    const weekNum =
      1 +
      Math.round(
        ((date.getTime() - week1.getTime()) / 86400000 - 3 + ((week1.getDay() + 6) % 7)) / 7
      );
    return `W${weekNum} ${date.getFullYear()}`;
  };

  const sortedChronological = useMemo(
    () => [...filteredEntries].sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime()),
    [filteredEntries]
  );

  const latestRecorded =
    sortedChronological.length > 0 ? sortedChronological[sortedChronological.length - 1] : null;
  const latestMoodEmoji = latestRecorded
    ? moods.find((m) => m.score === latestRecorded.score)?.emoji || '🙂'
    : '🙂';

  const chartPoints: { label: string; value: number }[] = useMemo(() => {
    if (sortedChronological.length === 0) return [];
    if (grouping === 'latest') {
      const todayKey = new Date().toDateString();
      return sortedChronological.slice(-14).map((e) => {
        const d = new Date(e.date);
        const label =
          d.toDateString() === todayKey
            ? d.toLocaleTimeString(lang === 'fr' ? 'fr-FR' : 'en-US', {
                hour: '2-digit',
                minute: '2-digit',
              })
            : d.toLocaleString(lang === 'fr' ? 'fr-FR' : 'en-US', {
                day: '2-digit',
                month: '2-digit',
                hour: '2-digit',
                minute: '2-digit',
              });
        return { label, value: e.score };
      });
    }
    const groups: Record<string, { sum: number; count: number }> = {};
    sortedChronological.forEach((e) => {
      const d = new Date(e.date);
      const key =
        grouping === 'day'
          ? d.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-US', {
              weekday: 'short',
              day: 'numeric',
            })
          : getWeekKey(d);
      if (!groups[key]) groups[key] = { sum: 0, count: 0 };
      groups[key].sum += e.score;
      groups[key].count++;
    });
    return Object.keys(groups).map((k) => ({
      label: k,
      value: Number((groups[k].sum / groups[k].count).toFixed(1)),
    }));
  }, [sortedChronological, grouping, lang]);

  const chartSvg = (() => {
    const w = 300;
    const h = 130;
    const padX = 14;
    const padY = 12;
    const cw = w - padX * 2;
    const ch = h - padY * 2;
    const coords = chartPoints.map((pt, idx) => ({
      x: chartPoints.length === 1 ? w / 2 : padX + (idx / (chartPoints.length - 1)) * cw,
      y: padY + (1 - Math.min(Math.max(pt.value / 10, 0), 1)) * ch,
      value: pt.value,
      label: pt.label,
    }));

    let linePath = '';
    let areaPath = '';
    if (coords.length >= 2) {
      linePath = `M ${coords[0].x} ${coords[0].y}`;
      for (let i = 1; i < coords.length; i++) {
        const prev = coords[i - 1];
        const curr = coords[i];
        const cx = (prev.x + curr.x) / 2;
        linePath += ` C ${cx} ${prev.y}, ${cx} ${curr.y}, ${curr.x} ${curr.y}`;
      }
      areaPath = `${linePath} L ${coords[coords.length - 1].x} ${h - padY} L ${coords[0].x} ${h - padY} Z`;
    }
    return { w, h, padX, padY, ch, coords, linePath, areaPath };
  })();

  const summaryToneStyles = {
    positive: {
      card: 'bg-emerald-50/80 dark:bg-emerald-950/30 border-emerald-200/80 dark:border-emerald-900/50',
      iconWrap: 'bg-emerald-100 dark:bg-emerald-900/60 text-emerald-700 dark:text-emerald-300',
      label: 'text-emerald-700 dark:text-emerald-300',
    },
    balanced: {
      card: 'bg-blue-50/80 dark:bg-blue-950/30 border-blue-200/80 dark:border-blue-900/50',
      iconWrap: 'bg-blue-100 dark:bg-blue-900/60 text-blue-700 dark:text-blue-300',
      label: 'text-blue-700 dark:text-blue-300',
    },
    challenging: {
      card: 'bg-amber-50/85 dark:bg-amber-950/30 border-amber-200/80 dark:border-amber-900/50',
      iconWrap: 'bg-amber-100 dark:bg-amber-900/60 text-amber-700 dark:text-amber-300',
      label: 'text-amber-700 dark:text-amber-300',
    },
    neutral: {
      card: 'bg-white dark:bg-slate-800 border-slate-100 dark:border-slate-700/60',
      iconWrap: 'bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-300',
      label: 'text-purple-700 dark:text-purple-300',
    },
  }[summary7d.tone];

  return (
    <div className="flex flex-col gap-4 p-4 pb-24 text-slate-800 dark:text-slate-100">
      {/* 0. Compact 7-Day Offline Pattern Summary Card */}
      <div className={`px-3.5 py-3 rounded-2xl shadow-sm border flex items-start gap-2.5 ${summaryToneStyles.card}`}>
        <div className={`w-7 h-7 rounded-xl flex items-center justify-center shrink-0 mt-0.5 ${summaryToneStyles.iconWrap}`}>
          <Sparkles className="w-3.5 h-3.5" />
        </div>
        <div className="min-w-0 space-y-0.5">
          <p className={`text-[10px] font-bold uppercase tracking-wider ${summaryToneStyles.label}`}>
            {t.summary7dTitle}
          </p>
          <p className="text-xs leading-relaxed text-slate-700 dark:text-slate-200 font-medium">
            {summary7d.sentence}
          </p>
        </div>
      </div>

      {/* 1. Timeframe Filter */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-2.5">
        <div className="flex justify-between items-center">
          <label className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
            <Filter className="w-3.5 h-3.5 text-purple-600 dark:text-purple-400" />
            <span>{t.filterPeriod}</span>
          </label>
          <select
            value={timeFilter}
            onChange={(e) => setTimeFilter(e.target.value as typeof timeFilter)}
            className="p-1.5 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 rounded-xl text-xs font-medium border border-slate-200 dark:border-slate-700 focus:outline-none"
          >
            <option value="all">{t.optAllTime}</option>
            <option value="today">{t.optToday}</option>
            <option value="this_week">{t.optThisWeek}</option>
            <option value="this_month">{t.optThisMonth}</option>
            <option value="last_30">{t.optLast30}</option>
            <option value="custom">{t.optCustomRange}</option>
          </select>
        </div>

        {timeFilter === 'custom' && (
          <div className="grid grid-cols-2 gap-2 pt-2 border-t border-slate-100 dark:border-slate-700/60">
            <div>
              <label className="block text-[10px] text-slate-500 dark:text-slate-400 mb-0.5">
                {t.from}
              </label>
              <input
                type="date"
                value={customStart}
                onChange={(e) => setCustomStart(e.target.value)}
                className="w-full p-1.5 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 rounded-xl text-xs border border-slate-200 dark:border-slate-700"
              />
            </div>
            <div>
              <label className="block text-[10px] text-slate-500 dark:text-slate-400 mb-0.5">
                {t.to}
              </label>
              <input
                type="date"
                value={customEnd}
                onChange={(e) => setCustomEnd(e.target.value)}
                className="w-full p-1.5 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 rounded-xl text-xs border border-slate-200 dark:border-slate-700"
              />
            </div>
          </div>
        )}
      </div>

      {/* 1.5 Evolution Line Chart (Latest / By Day / By Week) */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <div className="space-y-2">
          <div className="flex justify-between items-center gap-2 flex-wrap">
            <div>
              <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
                {t.chartEvolution}
              </h2>
              <p className="text-[10px] text-slate-400">{t.scoreOver10}</p>
            </div>
            {latestRecorded && (
              <span className="text-[10px] font-semibold px-2.5 py-1 rounded-full bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-200 font-mono">
                {t.latestLabel}: {latestMoodEmoji} {latestRecorded.score}/10 ·{' '}
                {new Date(latestRecorded.date).toLocaleString(lang === 'fr' ? 'fr-FR' : 'en-US', {
                  day: '2-digit',
                  month: '2-digit',
                  hour: '2-digit',
                  minute: '2-digit',
                })}
              </span>
            )}
          </div>
          <div className="inline-flex bg-slate-100 dark:bg-slate-900 p-1 rounded-xl border border-slate-200/60 dark:border-slate-700/60 text-[11px] font-medium">
            <button
              onClick={() => setGrouping('latest')}
              className={`px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'latest'
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              {t.evoLatest}
            </button>
            <button
              onClick={() => setGrouping('day')}
              className={`px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'day'
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              {t.byDay}
            </button>
            <button
              onClick={() => setGrouping('week')}
              className={`px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'week'
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              {t.byWeek}
            </button>
          </div>
        </div>

        {chartPoints.length === 0 ? (
          <p className="text-xs text-slate-400 py-6 text-center">{t.noData}</p>
        ) : (
          <div>
            <svg viewBox={`0 0 ${chartSvg.w} ${chartSvg.h}`} className="w-full h-36 overflow-visible">
              <defs>
                <linearGradient id="moodEvoFill" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#A855F7" stopOpacity="0.38" />
                  <stop offset="100%" stopColor="#A855F7" stopOpacity="0" />
                </linearGradient>
              </defs>
              {[0, 0.25, 0.5, 0.75, 1].map((step) => {
                const y = chartSvg.padY + step * chartSvg.ch;
                return (
                  <line
                    key={step}
                    x1={chartSvg.padX}
                    x2={chartSvg.w - chartSvg.padX}
                    y1={y}
                    y2={y}
                    stroke="currentColor"
                    className="text-slate-200 dark:text-slate-700"
                    strokeWidth="1"
                  />
                );
              })}
              {chartSvg.areaPath && <path d={chartSvg.areaPath} fill="url(#moodEvoFill)" />}
              {chartSvg.linePath && (
                <path
                  d={chartSvg.linePath}
                  fill="none"
                  stroke="#A855F7"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                />
              )}
              {chartSvg.coords.map((pt, idx) => (
                <g key={idx}>
                  <circle cx={pt.x} cy={pt.y} r="4.5" fill="#ffffff" />
                  <circle cx={pt.x} cy={pt.y} r="3" fill="#A855F7" />
                </g>
              ))}
            </svg>
            <div className="flex justify-between text-[10px] text-slate-400 font-mono mt-1 px-1">
              {(chartPoints.length <= 4
                ? chartPoints
                : [chartPoints[0], chartPoints[Math.floor(chartPoints.length / 2)], chartPoints[chartPoints.length - 1]]
              ).map((pt, i) => (
                <span key={`${pt.label}-${i}`}>{pt.label}</span>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* 2. Top Metrics (Average & Top Place) */}
      <div className="grid grid-cols-2 gap-3">
        <div className="bg-purple-50 dark:bg-purple-950/40 p-4 rounded-3xl border border-purple-100 dark:border-purple-900/50">
          <div className="flex items-center space-x-1.5 text-purple-700 dark:text-purple-300 mb-1">
            <Smile className="w-4 h-4" />
            <span className="text-xs font-semibold uppercase">{t.metricAverage}</span>
          </div>
          <p className="text-xl font-bold text-slate-800 dark:text-slate-100 font-mono">
            {avgScore} / 10
          </p>
          <p className="text-[10px] text-slate-500 dark:text-slate-400 mt-1">
            {t.overallLevel}
          </p>
        </div>

        <div className="bg-emerald-50 dark:bg-emerald-950/40 p-4 rounded-3xl border border-emerald-100 dark:border-emerald-900/50">
          <div className="flex items-center space-x-1.5 text-emerald-700 dark:text-emerald-300 mb-1">
            <MapPin className="w-4 h-4" />
            <span className="text-xs font-semibold uppercase">{t.metricTopPlace}</span>
          </div>
          <p className="text-base font-bold text-slate-800 dark:text-slate-100 truncate">
            {topPlace}
          </p>
          <p className="text-[10px] text-slate-500 dark:text-slate-400 mt-1">
            {t.mostFrequent}
          </p>
        </div>
      </div>

      {/* 3. Streak & Regularity Banner */}
      <div className="bg-gradient-to-r from-amber-500 to-orange-500 text-white p-4 rounded-3xl shadow-sm flex items-center justify-between">
        <div className="space-y-0.5">
          <div className="flex items-center space-x-1.5 text-xs font-semibold uppercase tracking-wider text-amber-100">
            <Flame className="w-4 h-4 text-amber-200 animate-pulse" />
            <span>{t.streakTitle}</span>
          </div>
          <p className="text-xl font-black">
            {currentStreak} {t.daysInARow}
          </p>
          <p className="text-[11px] text-amber-100">
            {t.record} : {maxStreak}
          </p>
        </div>
        <div className="w-11 h-11 rounded-2xl bg-white/20 backdrop-blur-md flex items-center justify-center text-2xl select-none">
          🔥
        </div>
      </div>

      {/* 3.25 Monthly Mood Calendar Overview */}
      <MoodCalendarView entries={entries} moods={moods} lang={lang} />

      {/* 3.5 Sub-navigation Tabs: Spider & Activity Heat Map (default) vs Bar Charts */}
      <div
        role="tablist"
        aria-label="Statistics view"
        className="grid grid-cols-2 gap-1 bg-white dark:bg-slate-800 p-1.5 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700/60 text-xs font-medium"
      >
        <button
          role="tab"
          aria-selected={statsTab === 'radar'}
          onClick={() => setStatsTab('radar')}
          className={`flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl transition-all ${
            statsTab === 'radar'
              ? 'bg-purple-700 text-white shadow-sm font-semibold'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
          }`}
        >
          <Radar className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">{t.statsTabRadar}</span>
        </button>
        <button
          role="tab"
          aria-selected={statsTab === 'bars'}
          onClick={() => setStatsTab('bars')}
          className={`flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl transition-all ${
            statsTab === 'bars'
              ? 'bg-purple-700 text-white shadow-sm font-semibold'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
          }`}
        >
          <BarChart3 className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">{t.statsTabBars}</span>
        </button>
      </div>

      {statsTab === 'radar' ? (
        <>
          {/* Tab 1 (Default): Mood Balance Spider / Radar Diagram + Daily Activity Heat Map */}
          <MoodSpiderChart entries={filteredEntries} lang={lang} />
          <DailyActivityHeatmap entries={filteredEntries} lang={lang} />
        </>
      ) : (
        <>
          {/* Tab 2: Bar Charts (Distribution, Weekdays, Correlations) */}
          {/* 4. Mood Distribution Breakdown */}
          <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
            <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider mb-3">
              {t.chartDistribution}
            </h2>
            <div className="space-y-2 text-xs">
              {[
                { label: t.distTop, count: topCount, color: 'bg-emerald-500', barColor: '#10B981' },
                { label: t.distPos, count: posCount, color: 'bg-blue-500', barColor: '#3B82F6' },
                { label: t.distNeu, count: neuCount, color: 'bg-amber-500', barColor: '#F59E0B' },
                { label: t.distDiff, count: diffCount, color: 'bg-rose-500', barColor: '#EF4444' },
              ].map((item) => {
                const pct = Math.round((item.count / total) * 100);
                return (
                  <div key={item.label} className="space-y-1">
                    <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300">
                      <span className="flex items-center gap-1.5">
                        <span className={`w-2 h-2 rounded-full ${item.color}`} />
                        {item.label}
                      </span>
                      <span>{item.count}x ({pct}%)</span>
                    </div>
                    <div className="w-full h-2 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all duration-500"
                        style={{ width: `${pct}%`, backgroundColor: item.barColor }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* 5. Weekday Analysis */}
          <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-2.5">
            <div className="flex items-center space-x-2 text-purple-600 dark:text-purple-400">
              <Calendar className="w-4 h-4" />
              <h2 className="text-xs font-semibold uppercase tracking-wider">
                {t.weekdayAnalysis}
              </h2>
            </div>

            <div className="space-y-2">
              {t.weekdays.map((dayName, idx) => {
                const count = weekdayCounts[idx];
                const avg = count > 0 ? (weekdaySums[idx] / count).toFixed(1) : null;
                const pct = avg ? (parseFloat(avg) / 10) * 100 : 0;
                const colorClass = avg
                  ? parseFloat(avg) >= 7.5
                    ? 'bg-emerald-500'
                    : parseFloat(avg) >= 5.5
                    ? 'bg-purple-500'
                    : 'bg-amber-500'
                  : 'bg-slate-300 dark:bg-slate-700';

                return (
                  <div key={dayName} className="space-y-1">
                    <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300">
                      <span>{dayName}</span>
                      <span>{avg ? `${avg}/10 (${count}x)` : t.noData}</span>
                    </div>
                    <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-900 rounded-full overflow-hidden">
                      <div
                        className={`h-full ${colorClass} rounded-full transition-all duration-500`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* 6. Correlations & Insights */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <div className="flex items-center space-x-2 text-amber-600 dark:text-amber-400">
          <Brain className="w-4 h-4" />
          <h2 className="text-xs font-semibold uppercase tracking-wider">
            {t.correlationsTitle}
          </h2>
        </div>

        <div className="p-2.5 bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-900/50 rounded-2xl text-xs text-amber-900 dark:text-amber-200">
          {filteredEntries.length > 0 ? (
            <span>
              {t.metricAverage}: <b>{avgScore}/10</b>
            </span>
          ) : (
            <span>{t.noData}</span>
          )}
        </div>

        {/* Combined Contexts (Who · What · Where) + Comparison */}
        <div className="space-y-2.5 pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-xs font-bold text-slate-700 dark:text-slate-200 flex items-center gap-1.5">
              <GitCompare className="w-3.5 h-3.5 text-purple-600 dark:text-purple-400" />
              <span>{t.contextCombosTitle}</span>
            </h3>
            {activeComparison?.isCustom && (
              <button
                type="button"
                onClick={() => setSelectedContrastKey(null)}
                className="inline-flex items-center gap-1 text-[10px] font-semibold text-purple-600 dark:text-purple-400 hover:underline"
              >
                <RotateCcw className="w-3 h-3" />
                <span>{t.contextCompareReset}</span>
              </button>
            )}
          </div>

          {contextAnalysis.combos.length < 2 ? (
            <p className="text-[11px] text-slate-400">{t.contextNeedMore}</p>
          ) : (
            <div className="space-y-2.5">
              {activeComparison && (
                <div className="p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/70 border border-slate-200/80 dark:border-slate-700/60 space-y-2.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[10px] font-bold uppercase tracking-wider text-purple-600 dark:text-purple-400">
                      {activeComparison.isCustom ? t.contextCompareCustom : t.contextCompareLabel}
                    </span>
                    <span className="text-[10px] font-mono font-bold text-slate-500 dark:text-slate-400">
                      Δ {(activeComparison.best.avgScore - activeComparison.contrast.avgScore).toFixed(1)} pts
                    </span>
                  </div>

                  <p className="text-[11px] leading-relaxed text-slate-700 dark:text-slate-200 font-medium">
                    {activeComparison.sentence}
                  </p>

                  <div className="grid grid-cols-1 gap-2">
                    {[
                      {
                        combo: activeComparison.best,
                        wrapClass:
                          'bg-emerald-50/90 dark:bg-emerald-950/35 border-emerald-200/80 dark:border-emerald-800/60',
                        badgeClass:
                          'bg-emerald-100 dark:bg-emerald-900/60 text-emerald-700 dark:text-emerald-300',
                      },
                      {
                        combo: activeComparison.contrast,
                        wrapClass:
                          activeComparison.contrast.avgScore < 5.5
                            ? 'bg-rose-50/90 dark:bg-rose-950/30 border-rose-200/80 dark:border-rose-800/60'
                            : 'bg-amber-50/90 dark:bg-amber-950/30 border-amber-200/80 dark:border-amber-800/60',
                        badgeClass:
                          activeComparison.contrast.avgScore < 5.5
                            ? 'bg-rose-100 dark:bg-rose-900/60 text-rose-700 dark:text-rose-300'
                            : 'bg-amber-100 dark:bg-amber-900/60 text-amber-700 dark:text-amber-300',
                      },
                    ].map(({ combo, wrapClass, badgeClass }) => (
                      <div key={combo.key} className={`p-2.5 rounded-xl border ${wrapClass} space-y-1`}>
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-[11px] font-bold text-slate-800 dark:text-slate-100 truncate">
                            {[combo.people, combo.activity, combo.place].filter(Boolean).join(' · ')}
                          </span>
                          <span className={`text-[10px] font-mono font-bold px-2 py-0.5 rounded-full shrink-0 ${badgeClass}`}>
                            {combo.avgScore.toFixed(1)}/10 · {combo.count}x
                          </span>
                        </div>
                        {combo.notes.length > 0 && (
                          <p className="text-[10px] italic text-slate-600 dark:text-slate-300 leading-snug">
                            “{combo.notes[0]}”
                          </p>
                        )}
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <p className="text-[10px] text-slate-400">{t.contextCompareHint}</p>

              <div className="space-y-1.5">
                {(showAllCombos ? contextAnalysis.combos : contextAnalysis.combos.slice(0, 5)).map((combo) => {
                  const isBest = activeComparison?.best.key === combo.key;
                  const isContrast = activeComparison?.contrast.key === combo.key;
                  const barColor =
                    combo.tone === 'positive'
                      ? 'bg-emerald-500'
                      : combo.tone === 'balanced'
                      ? 'bg-blue-500'
                      : 'bg-rose-500';
                  return (
                    <button
                      key={combo.key}
                      type="button"
                      onClick={() => {
                        if (!isBest) {
                          setSelectedContrastKey((prev) => (prev === combo.key ? null : combo.key));
                        }
                      }}
                      className={`w-full text-left p-2 rounded-xl border transition-all space-y-1 ${
                        isContrast
                          ? 'bg-purple-50/70 dark:bg-purple-950/30 border-purple-300 dark:border-purple-700'
                          : 'bg-slate-50/60 dark:bg-slate-900/40 border-slate-200/60 dark:border-slate-700/50 hover:border-purple-300 dark:hover:border-purple-700'
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2 text-[11px] font-medium text-slate-700 dark:text-slate-200">
                        <span className="truncate font-semibold">
                          {[combo.people, combo.activity, combo.place].filter(Boolean).join(' · ')}
                        </span>
                        <span className="font-mono shrink-0">
                          {combo.avgScore.toFixed(1)}/10 ({combo.count}x)
                        </span>
                      </div>
                      <div className="w-full h-1.5 bg-slate-200/70 dark:bg-slate-700 rounded-full overflow-hidden">
                        <div
                          className={`h-full ${barColor} rounded-full`}
                          style={{ width: `${Math.min(100, Math.max(0, (combo.avgScore / 10) * 100))}%` }}
                        />
                      </div>
                      {combo.notes.length > 0 && (
                        <p className="text-[10px] text-slate-500 dark:text-slate-400 italic truncate">
                          “{combo.notes[0]}”
                        </p>
                      )}
                    </button>
                  );
                })}
              </div>

              {contextAnalysis.combos.length > 5 && (
                <button
                  type="button"
                  onClick={() => setShowAllCombos((v) => !v)}
                  className="text-[11px] font-semibold text-purple-600 dark:text-purple-400 hover:underline"
                >
                  {showAllCombos
                    ? t.contextShowLess
                    : `${t.contextShowAll} (${contextAnalysis.combos.length})`}
                </button>
              )}
            </div>
          )}
        </div>

        {/* Notes & Context Correlations (100% Offline) */}
        <div className="space-y-2 pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-200 flex items-center gap-1.5">
            <MessageSquareText className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
            <span>{t.notesCorrelationsTitle}</span>
          </h3>

          {contextAnalysis.notedEntryCount === 0 ? (
            <p className="text-[11px] text-slate-400">{t.notesAddMoreHint}</p>
          ) : contextAnalysis.noteKeywords.length > 0 ? (
            <div className="space-y-2">
              {contextAnalysis.noteKeywords.map((kw) => {
                const badgeClass =
                  kw.tone === 'positive'
                    ? 'bg-emerald-100 dark:bg-emerald-900/60 text-emerald-700 dark:text-emerald-300'
                    : kw.tone === 'balanced'
                    ? 'bg-blue-100 dark:bg-blue-900/60 text-blue-700 dark:text-blue-300'
                    : 'bg-rose-100 dark:bg-rose-900/60 text-rose-700 dark:text-rose-300';
                return (
                  <div
                    key={kw.normalizedWord}
                    className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-900/60 border border-slate-200/70 dark:border-slate-700/60 space-y-1"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-slate-800 dark:text-slate-100">
                        “{kw.displayWord}”
                      </span>
                      <span className={`text-[10px] font-mono font-bold px-2 py-0.5 rounded-full ${badgeClass}`}>
                        {kw.avgScore.toFixed(1)}/10 · {kw.count}x
                      </span>
                    </div>
                    {kw.topContextTags.length > 0 && (
                      <p className="text-[10px] text-slate-500 dark:text-slate-400">
                        {t.notesOftenWith}: <span className="font-semibold text-slate-700 dark:text-slate-200">{kw.topContextTags.join(' · ')}</span>
                      </p>
                    )}
                    {kw.sampleNote && (
                      <p className="text-[10px] italic text-slate-500 dark:text-slate-400 truncate">
                        “{kw.sampleNote}”
                      </p>
                    )}
                  </div>
                );
              })}
            </div>
          ) : (
            <div className="space-y-2">
              {contextAnalysis.noteExtremes && (
                <div className="grid grid-cols-1 gap-1.5">
                  <div className="p-2.5 rounded-xl bg-emerald-50/80 dark:bg-emerald-950/30 border border-emerald-200/70 dark:border-emerald-800/50 space-y-0.5">
                    <div className="flex items-center justify-between text-[10px] font-bold text-emerald-700 dark:text-emerald-300">
                      <span>{t.notesBrightestLabel}</span>
                      <span className="font-mono">{contextAnalysis.noteExtremes.brightest.score}/10</span>
                    </div>
                    {contextAnalysis.noteExtremes.brightest.contextLabel && (
                      <p className="text-[10px] font-semibold text-slate-700 dark:text-slate-200">
                        {contextAnalysis.noteExtremes.brightest.contextLabel}
                      </p>
                    )}
                    <p className="text-[11px] italic text-slate-600 dark:text-slate-300">
                      “{contextAnalysis.noteExtremes.brightest.note}”
                    </p>
                  </div>
                  <div className="p-2.5 rounded-xl bg-amber-50/80 dark:bg-amber-950/30 border border-amber-200/70 dark:border-amber-800/50 space-y-0.5">
                    <div className="flex items-center justify-between text-[10px] font-bold text-amber-700 dark:text-amber-300">
                      <span>{t.notesToughestLabel}</span>
                      <span className="font-mono">{contextAnalysis.noteExtremes.toughest.score}/10</span>
                    </div>
                    {contextAnalysis.noteExtremes.toughest.contextLabel && (
                      <p className="text-[10px] font-semibold text-slate-700 dark:text-slate-200">
                        {contextAnalysis.noteExtremes.toughest.contextLabel}
                      </p>
                    )}
                    <p className="text-[11px] italic text-slate-600 dark:text-slate-300">
                      “{contextAnalysis.noteExtremes.toughest.note}”
                    </p>
                  </div>
                </div>
              )}
              <p className="text-[10px] text-slate-400">{t.notesRecurringEmpty}</p>
            </div>
          )}
        </div>

        {/* By Activity */}
        <div className="space-y-1.5 pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.avgByActivity}
          </h3>
          {actCorrelations.length === 0 ? (
            <p className="text-[11px] text-slate-400">{t.noData}</p>
          ) : (
            actCorrelations.map((a) => (
              <div key={a.label} className="space-y-0.5">
                <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300">
                  <span>{a.label}</span>
                  <span>{a.avg}/10 ({a.count}x)</span>
                </div>
                <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-purple-500 rounded-full"
                    style={{ width: `${(Number(a.avg) / 10) * 100}%` }}
                  />
                </div>
              </div>
            ))
          )}
        </div>

        {/* By Place */}
        <div className="space-y-1.5 pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.avgByPlace}
          </h3>
          {placeCorrelations.length === 0 ? (
            <p className="text-[11px] text-slate-400">{t.noData}</p>
          ) : (
            placeCorrelations.map((p) => (
              <div key={p.label} className="space-y-0.5">
                <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300">
                  <span>{p.label}</span>
                  <span>{p.avg}/10 ({p.count}x)</span>
                </div>
                <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-blue-500 rounded-full"
                    style={{ width: `${(Number(p.avg) / 10) * 100}%` }}
                  />
                </div>
              </div>
            ))
          )}
        </div>

        {/* By Companion */}
        <div className="space-y-1.5 pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.avgByPeople}
          </h3>
          {peopleCorrelations.length === 0 ? (
            <p className="text-[11px] text-slate-400">{t.noData}</p>
          ) : (
            peopleCorrelations.map((p) => (
              <div key={p.label} className="space-y-0.5">
                <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300">
                  <span>{p.label}</span>
                  <span>{p.avg}/10 ({p.count}x)</span>
                </div>
                <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-emerald-500 rounded-full"
                    style={{ width: `${(Number(p.avg) / 10) * 100}%` }}
                  />
                </div>
              </div>
            ))
          )}
        </div>
      </div>
        </>
      )}
    </div>
  );
};
