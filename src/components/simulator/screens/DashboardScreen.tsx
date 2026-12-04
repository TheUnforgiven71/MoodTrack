import React, { useMemo, useState } from 'react';
import { Language, MoodEntry, MoodOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Filter, Smile, MapPin, Brain, Calendar, Radar, BarChart3, Sparkles, GitCompare, MessageSquareText, RotateCcw, Info, ChevronUp, TrendingDown, AlertTriangle, CheckCircle2 } from 'lucide-react';
import { DailyActivityHeatmap } from '../charts/DailyActivityHeatmap';
import { MoodCalendarView } from '../charts/MoodCalendarView';
import { MoodSpiderChart } from '../charts/MoodSpiderChart';
import { generate7DayMoodSummary } from '../../../utils/moodSummary';
import {
  analyzeContextAndNoteCorrelations,
  buildContextComparison,
  computeTagCorrelations,
} from '../../../utils/contextCorrelations';
import { analyzeMoodPredictions } from '../../../utils/moodPredictions';

interface DashboardScreenProps {
  lang: Language;
  entries: MoodEntry[];
  moods: MoodOption[];
}

function toLocalDateInput(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({ lang, entries, moods }) => {
  const t = I18N[lang];
  const summary7d = useMemo(() => generate7DayMoodSummary(entries, lang), [entries, lang]);
  const [timeFilter, setTimeFilter] = useState<'all' | 'today' | 'this_week' | 'this_month' | 'last_30' | 'custom'>('all');
  const [grouping, setGrouping] = useState<'latest' | 'day' | 'week'>('latest');
  const [statsTab, setStatsTab] = useState<'radar' | 'bars' | 'correlations' | 'calendar' | 'predictions'>('radar');
  const [customStart, setCustomStart] = useState<string>(() => {
    const d = new Date();
    d.setDate(d.getDate() - 7);
    return toLocalDateInput(d);
  });
  const [customEnd, setCustomEnd] = useState<string>(() => toLocalDateInput(new Date()));
  const [selectedContrastKey, setSelectedContrastKey] = useState<string | null>(null);
  const [showAllCombos, setShowAllCombos] = useState<boolean>(false);
  const [weightedMode, setWeightedMode] = useState<boolean>(false);
  const [showWeightingInfo, setShowWeightingInfo] = useState<boolean>(false);
  const [selectedPredictionIso, setSelectedPredictionIso] = useState<string | null>(null);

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
  const latestMoodEmoji = useMemo(() => {
    if (!latestRecorded) return '🙂';
    return moods.find((m) => m.score === latestRecorded.score)?.emoji || '🙂';
  }, [latestRecorded, moods]);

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
    const groups = new Map<string, { label: string; sum: number; count: number }>();
    sortedChronological.forEach((e) => {
      const d = new Date(e.date);
      const isDay = grouping === 'day';
      const key = isDay
        ? `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
        : getWeekKey(d);
      let bucket = groups.get(key);
      if (!bucket) {
        const label = isDay
          ? d.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-US', {
              weekday: 'short',
              day: 'numeric',
            })
          : key;
        bucket = { label, sum: 0, count: 0 };
        groups.set(key, bucket);
      }
      bucket.sum += e.score;
      bucket.count++;
    });
    return Array.from(groups.values()).map((bucket) => ({
      label: bucket.label,
      value: Number((bucket.sum / bucket.count).toFixed(1)),
    }));
  }, [sortedChronological, grouping, lang]);

  const chartSvg = useMemo(() => {
    const w = 300;
    const h = 136;
    const padLeft = 24;
    const padRight = 10;
    const padY = 12;
    const cw = w - padLeft - padRight;
    const ch = h - padY * 2;
    const coords = chartPoints.map((pt, idx) => ({
      x: chartPoints.length === 1 ? padLeft + cw / 2 : padLeft + (idx / (chartPoints.length - 1)) * cw,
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
    return { w, h, padLeft, padRight, padY, ch, coords, linePath, areaPath };
  }, [chartPoints]);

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
      card: 'bg-white dark:bg-[#1E293B] border-[#CAC4D0]/50 dark:border-slate-700/60',
      iconWrap: 'bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF]',
      label: 'text-[#6750A4] dark:text-[#A855F7]',
    },
  }[summary7d.tone];

  return (
    <div className="flex flex-col gap-4 p-4 pb-6 text-[#1D1B20] dark:text-[#F8FAFC]">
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
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-2.5">
        <div className="flex justify-between items-center gap-2">
          <label className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider flex items-center gap-1.5">
            <Filter className="w-3.5 h-3.5 text-[#6750A4] dark:text-[#A855F7]" />
            <span>{t.filterPeriod}</span>
          </label>
          <select
            value={timeFilter}
            onChange={(e) => setTimeFilter(e.target.value as typeof timeFilter)}
            className="min-h-[36px] px-2.5 py-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] rounded-xl text-xs font-medium border border-[#CAC4D0]/70 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-[#6750A4] dark:focus:ring-[#A855F7]"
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
          <div className="grid grid-cols-2 gap-2 pt-2 border-t border-[#CAC4D0]/40 dark:border-slate-700/60">
            <div>
              <label className="block text-[10px] font-medium text-[#49454F] dark:text-[#94A3B8] mb-0.5">
                {t.from}
              </label>
              <input
                type="date"
                value={customStart}
                onChange={(e) => {
                  const val = e.target.value;
                  setCustomStart(val);
                  if (val && customEnd && val > customEnd) {
                    setCustomEnd(val);
                  }
                }}
                className="w-full min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] rounded-xl text-xs border border-[#CAC4D0]/70 dark:border-slate-700 font-mono [color-scheme:light] dark:[color-scheme:dark]"
              />
            </div>
            <div>
              <label className="block text-[10px] font-medium text-[#49454F] dark:text-[#94A3B8] mb-0.5">
                {t.to}
              </label>
              <input
                type="date"
                value={customEnd}
                onChange={(e) => {
                  const val = e.target.value;
                  setCustomEnd(val);
                  if (val && customStart && val < customStart) {
                    setCustomStart(val);
                  }
                }}
                className="w-full min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] rounded-xl text-xs border border-[#CAC4D0]/70 dark:border-slate-700 font-mono [color-scheme:light] dark:[color-scheme:dark]"
              />
            </div>
          </div>
        )}
      </div>

      {/* 1.5 Evolution Line Chart (Latest / By Day / By Week) */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3">
        <div className="space-y-2">
          <div className="flex justify-between items-center gap-2 flex-wrap">
            <div>
              <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider">
                {t.chartEvolution}
              </h2>
              <p className="text-[10px] text-slate-400">{t.scoreOver10}</p>
            </div>
            {latestRecorded && (
              <span className="text-[11px] font-semibold px-2.5 py-1 rounded-full bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] font-mono tabular-nums">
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
          <div className="inline-flex bg-[#F1F5F9] dark:bg-[#0F172A] p-1 rounded-xl border border-[#CAC4D0]/60 dark:border-slate-700/60 text-[11px] font-medium">
            <button
              type="button"
              onClick={() => setGrouping('latest')}
              className={`min-h-[32px] px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'latest'
                  ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                  : 'text-[#49454F] dark:text-slate-400'
              }`}
            >
              {t.evoLatest}
            </button>
            <button
              type="button"
              onClick={() => setGrouping('day')}
              className={`min-h-[32px] px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'day'
                  ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                  : 'text-[#49454F] dark:text-slate-400'
              }`}
            >
              {t.byDay}
            </button>
            <button
              type="button"
              onClick={() => setGrouping('week')}
              className={`min-h-[32px] px-2.5 py-1 rounded-lg transition-all ${
                grouping === 'week'
                  ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                  : 'text-[#49454F] dark:text-slate-400'
              }`}
            >
              {t.byWeek}
            </button>
          </div>
        </div>

        {chartPoints.length === 0 ? (
          <p className="text-xs text-slate-400 py-6 text-center">{t.noData}</p>
        ) : (
          <div className="text-[#6750A4] dark:text-[#A855F7]">
            <svg viewBox={`0 0 ${chartSvg.w} ${chartSvg.h}`} className="w-full h-36 md:h-44 overflow-visible">
              <defs>
                <linearGradient id="moodEvoFill" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="currentColor" stopOpacity="0.32" />
                  <stop offset="100%" stopColor="currentColor" stopOpacity="0" />
                </linearGradient>
              </defs>
              {[10, 8, 6, 4, 2, 0].map((val) => {
                const y = chartSvg.padY + (1 - val / 10) * chartSvg.ch;
                return (
                  <g key={val}>
                    <line
                      x1={chartSvg.padLeft}
                      x2={chartSvg.w - chartSvg.padRight}
                      y1={y}
                      y2={y}
                      stroke="currentColor"
                      className="text-slate-200 dark:text-slate-700"
                      strokeWidth="1"
                    />
                    <text
                      x={chartSvg.padLeft - 6}
                      y={y}
                      textAnchor="end"
                      dominantBaseline="middle"
                      fontSize="9"
                      fill="currentColor"
                      className="text-slate-400 dark:text-slate-500 font-mono tabular-nums"
                    >
                      {val}
                    </text>
                  </g>
                );
              })}
              {chartSvg.areaPath && <path d={chartSvg.areaPath} fill="url(#moodEvoFill)" />}
              {chartSvg.linePath && (
                <path
                  d={chartSvg.linePath}
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                />
              )}
              {chartSvg.coords.map((pt, idx) => (
                <g key={idx}>
                  <circle cx={pt.x} cy={pt.y} r="4.5" fill="#ffffff" />
                  <circle cx={pt.x} cy={pt.y} r="3" fill="currentColor" />
                </g>
              ))}
            </svg>
            <div className="flex justify-between text-[10px] text-slate-400 font-mono mt-1 pl-5 pr-1">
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

      {/* 3.5 Sub-navigation Tabs: Radar & Activity, Bar Charts, Calendar, Predictions + Correlations */}
      <div
        role="tablist"
        aria-label="Statistics view"
        className="grid grid-cols-2 md:grid-cols-5 gap-1.5 bg-white dark:bg-[#1E293B] p-1.5 rounded-2xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 text-xs font-medium"
      >
        {[
          { id: 'radar' as const, label: t.statsTabRadar, Icon: Radar, fullWidth: false },
          { id: 'bars' as const, label: t.statsTabBars, Icon: BarChart3, fullWidth: false },
          { id: 'calendar' as const, label: t.statsTabCalendar, Icon: Calendar, fullWidth: false },
          { id: 'predictions' as const, label: t.statsTabPredictions, Icon: TrendingDown, fullWidth: false },
          { id: 'correlations' as const, label: t.correlationsTitle, Icon: Brain, fullWidth: true },
        ].map(({ id, label, Icon, fullWidth }) => {
          const isSelected = statsTab === id;
          return (
            <button
              key={id}
              type="button"
              role="tab"
              aria-selected={isSelected}
              onClick={() => setStatsTab(id)}
              className={`min-h-[40px] flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl transition-all ${
                fullWidth ? 'col-span-2 md:col-span-1' : ''
              } ${
                isSelected
                  ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                  : 'text-[#49454F] dark:text-slate-400 hover:text-[#1D1B20] dark:hover:text-slate-200'
              }`}
            >
              <Icon className="w-3.5 h-3.5 shrink-0" />
              <span className="truncate">{label}</span>
            </button>
          );
        })}
      </div>

      {statsTab === 'radar' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 items-start">
          {/* Tab 1 (Default): Mood Balance Spider / Radar Diagram + Daily Activity Heat Map */}
          <MoodSpiderChart entries={filteredEntries} lang={lang} />
          <DailyActivityHeatmap entries={filteredEntries} lang={lang} />
        </div>
      )}

      {statsTab === 'bars' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 items-start">
          {/* Tab 2: Bar Charts (Distribution Donut + Breakdown, Weekdays) */}
          <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
            <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider mb-3">
              {t.chartDistribution}
            </h2>
            <div className="flex items-center gap-4">
              <MoodDonutChart
                slices={[
                  { count: topCount, color: '#10B981' },
                  { count: posCount, color: '#3B82F6' },
                  { count: neuCount, color: '#F59E0B' },
                  { count: diffCount, color: '#EF4444' },
                ]}
                hasEntries={filteredEntries.length > 0}
              />

              <div className="flex-1 space-y-2 text-xs min-w-0">
                {[
                  { label: t.distTop, count: topCount, color: 'bg-emerald-500', barColor: '#10B981' },
                  { label: t.distPos, count: posCount, color: 'bg-blue-500', barColor: '#3B82F6' },
                  { label: t.distNeu, count: neuCount, color: 'bg-amber-500', barColor: '#F59E0B' },
                  { label: t.distDiff, count: diffCount, color: 'bg-rose-500', barColor: '#EF4444' },
                ].map((item) => {
                  const pct = filteredEntries.length === 0 ? 0 : Math.round((item.count / total) * 100);
                  return (
                    <div key={item.label} className="space-y-1">
                      <div className="flex justify-between text-[11px] font-medium text-[#1D1B20] dark:text-slate-300 gap-2">
                        <span className="flex items-center gap-1.5 min-w-0">
                          <span className={`w-2 h-2 rounded-full shrink-0 ${item.color}`} />
                          <span className="truncate">{item.label}</span>
                        </span>
                        <span className="shrink-0 font-mono tabular-nums font-bold">
                          {item.count}x ({pct}%)
                        </span>
                      </div>
                      <div className="w-full h-1.5 bg-[#F1F5F9] dark:bg-slate-700 rounded-full overflow-hidden">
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
          </div>

          {/* 5. Weekday Analysis */}
          <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-2.5">
            <div className="flex items-center gap-2 text-[#6750A4] dark:text-[#A855F7]">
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
                    ? 'bg-[#6750A4] dark:bg-[#A855F7]'
                    : 'bg-amber-500'
                  : 'bg-[#F1F5F9] dark:bg-slate-700';

                return (
                  <div key={dayName} className="space-y-1">
                    <div className="flex justify-between text-[11px] font-medium text-[#1D1B20] dark:text-slate-300">
                      <span>{dayName}</span>
                      <span className="font-mono tabular-nums">
                        {avg ? `${avg}/10 (${count}x)` : t.noData}
                      </span>
                    </div>
                    <div className="w-full h-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] rounded-full overflow-hidden">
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
        </div>
      )}

      {statsTab === 'correlations' && (
        <CorrelationsTabPanel
          lang={lang}
          filteredEntries={filteredEntries}
          avgScore={avgScore}
          weightedMode={weightedMode}
          setWeightedMode={setWeightedMode}
          showWeightingInfo={showWeightingInfo}
          setShowWeightingInfo={setShowWeightingInfo}
          selectedContrastKey={selectedContrastKey}
          setSelectedContrastKey={setSelectedContrastKey}
          showAllCombos={showAllCombos}
          setShowAllCombos={setShowAllCombos}
        />
      )}

      {statsTab === 'calendar' && (
        /* Tab 3: Monthly Mood Calendar Overview */
        <MoodCalendarView entries={entries} moods={moods} lang={lang} />
      )}

      {statsTab === 'predictions' && (
        <PredictionsTabPanel
          lang={lang}
          entries={entries}
          selectedPredictionIso={selectedPredictionIso}
          setSelectedPredictionIso={setSelectedPredictionIso}
        />
      )}
    </div>
  );
};

interface MoodDonutChartProps {
  slices: { count: number; color: string }[];
  hasEntries: boolean;
}

const MoodDonutChart: React.FC<MoodDonutChartProps> = ({ slices, hasEntries }) => {
  const size = 110;
  const strokeWidth = 18;
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;
  const total = slices.reduce((sum, s) => sum + s.count, 0);

  let cumulativeOffset = 0;

  return (
    <svg
      width={size}
      height={size}
      viewBox={`0 0 ${size} ${size}`}
      className="shrink-0 -rotate-90"
      aria-hidden="true"
    >
      <circle
        cx={size / 2}
        cy={size / 2}
        r={radius}
        fill="none"
        stroke="currentColor"
        strokeWidth={strokeWidth}
        className="text-[#F1F5F9] dark:text-slate-700"
      />
      {hasEntries &&
        total > 0 &&
        slices.map((slice, idx) => {
          if (slice.count <= 0) return null;
          const dashLen = (slice.count / total) * circumference;
          const offset = cumulativeOffset;
          cumulativeOffset += dashLen;
          return (
            <circle
              key={idx}
              cx={size / 2}
              cy={size / 2}
              r={radius}
              fill="none"
              stroke={slice.color}
              strokeWidth={strokeWidth}
              strokeDasharray={`${dashLen} ${circumference}`}
              strokeDashoffset={-offset}
              strokeLinecap="butt"
            />
          );
        })}
    </svg>
  );
};

interface CorrelationsTabPanelProps {
  lang: Language;
  filteredEntries: MoodEntry[];
  avgScore: string;
  weightedMode: boolean;
  setWeightedMode: React.Dispatch<React.SetStateAction<boolean>>;
  showWeightingInfo: boolean;
  setShowWeightingInfo: React.Dispatch<React.SetStateAction<boolean>>;
  selectedContrastKey: string | null;
  setSelectedContrastKey: React.Dispatch<React.SetStateAction<string | null>>;
  showAllCombos: boolean;
  setShowAllCombos: React.Dispatch<React.SetStateAction<boolean>>;
}

const CorrelationsTabPanel: React.FC<CorrelationsTabPanelProps> = ({
  lang,
  filteredEntries,
  avgScore,
  weightedMode,
  setWeightedMode,
  showWeightingInfo,
  setShowWeightingInfo,
  selectedContrastKey,
  setSelectedContrastKey,
  showAllCombos,
  setShowAllCombos,
}) => {
  const t = I18N[lang];

  const { actCorrelations, placeCorrelations, peopleCorrelations } = useMemo(
    () => ({
      actCorrelations: computeTagCorrelations(filteredEntries, weightedMode, (e) => e.activity),
      placeCorrelations: computeTagCorrelations(filteredEntries, weightedMode, (e) => e.place),
      peopleCorrelations: computeTagCorrelations(filteredEntries, weightedMode, (e) => e.people),
    }),
    [filteredEntries, weightedMode]
  );

  const contextAnalysis = useMemo(
    () => analyzeContextAndNoteCorrelations(filteredEntries, lang, weightedMode),
    [filteredEntries, lang, weightedMode]
  );

  const activeComparison = useMemo(() => {
    const auto = contextAnalysis.autoComparison;
    const combos = contextAnalysis.combos;
    if (combos.length < 2) return auto;

    const topCombo = auto ? auto.best : combos[0];
    if (selectedContrastKey && selectedContrastKey !== topCombo.key) {
      const target = combos.find((c) => c.key === selectedContrastKey);
      if (target) {
        return buildContextComparison(topCombo, target, lang, true, weightedMode);
      }
    }
    return auto;
  }, [contextAnalysis, selectedContrastKey, lang, weightedMode]);

  return (
        <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center space-x-2 text-amber-600 dark:text-amber-400">
            <Brain className="w-4 h-4 shrink-0" />
            <h2 className="text-xs font-semibold uppercase tracking-wider">
              {t.correlationsTitle}
            </h2>
          </div>
          <button
            type="button"
            onClick={() => setShowWeightingInfo((v) => !v)}
            aria-expanded={showWeightingInfo}
            className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-semibold transition-colors shrink-0 ${
              showWeightingInfo
                ? 'bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-200'
                : 'bg-slate-100 dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
            }`}
          >
            {showWeightingInfo ? (
              <ChevronUp className="w-3 h-3" />
            ) : (
              <Info className="w-3 h-3" />
            )}
            <span>{showWeightingInfo ? t.correlationsHideInfo : t.correlationsLearnMore}</span>
          </button>
        </div>

        {/* Absolute vs Weighted (Pondéré) Toggle */}
        <div className="space-y-1.5">
          <div className="grid grid-cols-2 gap-1 bg-slate-100 dark:bg-slate-900 p-1 rounded-xl border border-slate-200/60 dark:border-slate-700/60 text-[11px] font-medium">
            <button
              type="button"
              onClick={() => {
                if (weightedMode) {
                  setWeightedMode(false);
                  setSelectedContrastKey(null);
                }
              }}
              className={`px-2.5 py-1.5 rounded-lg transition-all ${
                !weightedMode
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
              }`}
            >
              {t.correlationsModeAbsolute}
            </button>
            <button
              type="button"
              onClick={() => {
                if (!weightedMode) {
                  setWeightedMode(true);
                  setSelectedContrastKey(null);
                }
              }}
              className={`px-2.5 py-1.5 rounded-lg transition-all ${
                weightedMode
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
              }`}
            >
              {t.correlationsModeWeighted}
            </button>
          </div>
          <p className="text-[10px] text-slate-400 leading-snug">
            {weightedMode ? t.correlationsModeHintWeighted : t.correlationsModeHintAbsolute}
          </p>

          {showWeightingInfo && (
            <div className="mt-1 p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/80 border border-slate-200/80 dark:border-slate-700/60 space-y-2">
              <div className="flex items-center gap-1.5 text-[11px] font-bold text-slate-800 dark:text-slate-100">
                <Info className="w-3.5 h-3.5 text-purple-600 dark:text-purple-400 shrink-0" />
                <span>{t.correlationsInfoTitle}</span>
              </div>
              <div className="space-y-0.5">
                <p className="text-[10px] font-bold text-slate-700 dark:text-slate-200">
                  {t.correlationsInfoAbsTitle}
                </p>
                <p className="text-[11px] leading-relaxed text-slate-600 dark:text-slate-300">
                  {t.correlationsInfoAbsBody}
                </p>
              </div>
              <div className="space-y-0.5">
                <p className="text-[10px] font-bold text-purple-700 dark:text-purple-300">
                  {t.correlationsInfoWgtTitle}
                </p>
                <p className="text-[11px] leading-relaxed text-slate-600 dark:text-slate-300">
                  {t.correlationsInfoWgtBody}
                </p>
              </div>
              <div className="p-2 rounded-xl bg-purple-50 dark:bg-purple-950/40 border border-purple-200/60 dark:border-purple-900/50 text-[10px] font-medium text-purple-900 dark:text-purple-200 leading-snug">
                {t.correlationsInfoExample}
              </div>
            </div>
          )}
        </div>

        <div className="p-2.5 bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-900/50 rounded-2xl text-xs text-amber-900 dark:text-amber-200">
          {filteredEntries.length > 0 ? (
            weightedMode ? (
              <span>
                {t.correlationsWeightedBaseline}:{' '}
                <b>{contextAnalysis.weightedBaseline.toFixed(1)}/10</b> ({t.correlationsRawShort}{' '}
                {contextAnalysis.rawBaseline.toFixed(1)}/10)
              </span>
            ) : (
              <span>
                {t.metricAverage}: <b>{avgScore}/10</b>
              </span>
            )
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
              {activeComparison && (() => {
                const bestShown = weightedMode
                  ? activeComparison.best.weightedScore
                  : activeComparison.best.avgScore;
                const contrastShown = weightedMode
                  ? activeComparison.contrast.weightedScore
                  : activeComparison.contrast.avgScore;
                const compareHeading = activeComparison.isWeighted
                  ? activeComparison.isCustom
                    ? t.correlationsWeightedCompareCustom
                    : t.correlationsWeightedCompareLabel
                  : activeComparison.isCustom
                  ? t.contextCompareCustom
                  : t.contextCompareLabel;
                return (
                  <div className="p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/70 border border-slate-200/80 dark:border-slate-700/60 space-y-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[10px] font-bold uppercase tracking-wider text-purple-600 dark:text-purple-400">
                        {compareHeading}
                      </span>
                      <span className="text-[10px] font-mono font-bold text-slate-500 dark:text-slate-400">
                        Δ {(bestShown - contrastShown).toFixed(1)} pts
                      </span>
                    </div>

                    <p className="text-[11px] leading-relaxed text-slate-700 dark:text-slate-200 font-medium">
                      {activeComparison.sentence}
                    </p>

                    <div className="grid grid-cols-1 gap-2">
                      {[
                        {
                          combo: activeComparison.best,
                          shownScore: bestShown,
                          wrapClass:
                            'bg-emerald-50/90 dark:bg-emerald-950/35 border-emerald-200/80 dark:border-emerald-800/60',
                          badgeClass:
                            'bg-emerald-100 dark:bg-emerald-900/60 text-emerald-700 dark:text-emerald-300',
                        },
                        {
                          combo: activeComparison.contrast,
                          shownScore: contrastShown,
                          wrapClass:
                            contrastShown < 5.5
                              ? 'bg-rose-50/90 dark:bg-rose-950/30 border-rose-200/80 dark:border-rose-800/60'
                              : 'bg-amber-50/90 dark:bg-amber-950/30 border-amber-200/80 dark:border-amber-800/60',
                          badgeClass:
                            contrastShown < 5.5
                              ? 'bg-rose-100 dark:bg-rose-900/60 text-rose-700 dark:text-rose-300'
                              : 'bg-amber-100 dark:bg-amber-900/60 text-amber-700 dark:text-amber-300',
                        },
                      ].map(({ combo, shownScore, wrapClass, badgeClass }) => (
                        <div key={combo.key} className={`p-2.5 rounded-xl border ${wrapClass} space-y-1`}>
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-[11px] font-bold text-slate-800 dark:text-slate-100 truncate">
                              {[combo.people, combo.activity, combo.place].filter(Boolean).join(' · ')}
                            </span>
                            <span className={`text-[10px] font-mono font-bold px-2 py-0.5 rounded-full shrink-0 ${badgeClass}`}>
                              {weightedMode
                                ? `${shownScore.toFixed(1)}/10 (${t.correlationsRawShort} ${combo.avgScore.toFixed(1)} · ${combo.count}x)`
                                : `${shownScore.toFixed(1)}/10 · ${combo.count}x`}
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
                );
              })()}

              <p className="text-[10px] text-slate-400">{t.contextCompareHint}</p>

              <div className="space-y-1.5">
                {(showAllCombos ? contextAnalysis.combos : contextAnalysis.combos.slice(0, 5)).map((combo) => {
                  const isBest = activeComparison?.best.key === combo.key;
                  const isContrast = activeComparison?.contrast.key === combo.key;
                  const shownScore = weightedMode ? combo.weightedScore : combo.avgScore;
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
                          {weightedMode
                            ? `${shownScore.toFixed(1)}/10 (${t.correlationsRawShort} ${combo.avgScore.toFixed(1)} · ${combo.count}x)`
                            : `${shownScore.toFixed(1)}/10 (${combo.count}x)`}
                        </span>
                      </div>
                      <div className="w-full h-1.5 bg-slate-200/70 dark:bg-slate-700 rounded-full overflow-hidden">
                        <div
                          className={`h-full ${barColor} rounded-full`}
                          style={{ width: `${Math.min(100, Math.max(0, (shownScore / 10) * 100))}%` }}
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
                const shownScore = weightedMode ? kw.weightedScore : kw.avgScore;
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
                        {weightedMode
                          ? `${shownScore.toFixed(1)}/10 (${t.correlationsRawShort} ${kw.avgScore.toFixed(1)} · ${kw.count}x)`
                          : `${shownScore.toFixed(1)}/10 · ${kw.count}x`}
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
            actCorrelations.map((a) => {
              const shown = weightedMode ? a.weightedAvg : a.avg;
              return (
                <div key={a.label} className="space-y-0.5">
                  <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300 gap-2">
                    <span className="truncate">{a.label}</span>
                    <span className="shrink-0 font-mono">
                      {weightedMode
                        ? `${shown.toFixed(1)}/10 (${t.correlationsRawShort} ${a.avg.toFixed(1)} · ${a.count}x)`
                        : `${shown.toFixed(1)}/10 (${a.count}x)`}
                    </span>
                  </div>
                  <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-purple-500 rounded-full"
                      style={{ width: `${(shown / 10) * 100}%` }}
                    />
                  </div>
                </div>
              );
            })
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
            placeCorrelations.map((p) => {
              const shown = weightedMode ? p.weightedAvg : p.avg;
              return (
                <div key={p.label} className="space-y-0.5">
                  <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300 gap-2">
                    <span className="truncate">{p.label}</span>
                    <span className="shrink-0 font-mono">
                      {weightedMode
                        ? `${shown.toFixed(1)}/10 (${t.correlationsRawShort} ${p.avg.toFixed(1)} · ${p.count}x)`
                        : `${shown.toFixed(1)}/10 (${p.count}x)`}
                    </span>
                  </div>
                  <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-blue-500 rounded-full"
                      style={{ width: `${(shown / 10) * 100}%` }}
                    />
                  </div>
                </div>
              );
            })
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
            peopleCorrelations.map((p) => {
              const shown = weightedMode ? p.weightedAvg : p.avg;
              return (
                <div key={p.label} className="space-y-0.5">
                  <div className="flex justify-between text-[11px] font-medium text-slate-700 dark:text-slate-300 gap-2">
                    <span className="truncate">{p.label}</span>
                    <span className="shrink-0 font-mono">
                      {weightedMode
                        ? `${shown.toFixed(1)}/10 (${t.correlationsRawShort} ${p.avg.toFixed(1)} · ${p.count}x)`
                        : `${shown.toFixed(1)}/10 (${p.count}x)`}
                    </span>
                  </div>
                  <div className="w-full h-1.5 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-emerald-500 rounded-full"
                      style={{ width: `${(shown / 10) * 100}%` }}
                    />
                  </div>
                </div>
              );
            })
          )}
        </div>
        </div>
  );
};

interface PredictionsTabPanelProps {
  lang: Language;
  entries: MoodEntry[];
  selectedPredictionIso: string | null;
  setSelectedPredictionIso: React.Dispatch<React.SetStateAction<string | null>>;
}

const PredictionsTabPanel: React.FC<PredictionsTabPanelProps> = ({
  lang,
  entries,
  selectedPredictionIso,
  setSelectedPredictionIso,
}) => {
  const t = I18N[lang];
  const predictionAnalysis = useMemo(
    () => analyzeMoodPredictions(entries, lang),
    [entries, lang]
  );

  return (
        <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <div className="flex items-start justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-xl bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400 flex items-center justify-center shrink-0">
              <TrendingDown className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h2 className="text-xs font-bold text-slate-800 dark:text-slate-100">
                {t.predictionsTitle}
              </h2>
              <p className="text-[10px] text-slate-500 dark:text-slate-400">
                {t.predictionsSubtitle}
              </p>
            </div>
          </div>
          <span className="shrink-0 text-[10px] font-semibold px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-700 text-slate-600 dark:text-slate-300">
            {t.predictionsOfflineBadge}
          </span>
        </div>

        {!predictionAnalysis.hasEnoughData ? (
          <div className="p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/50 border border-slate-200/80 dark:border-slate-700/60 space-y-2">
            <p className="text-[11px] text-slate-600 dark:text-slate-300 leading-relaxed">
              {t.predictionsNeedMore}
            </p>
            <div className="flex items-center gap-2">
              <div className="flex-1 h-1.5 bg-slate-200 dark:bg-slate-700 rounded-full overflow-hidden">
                <div
                  className="h-full bg-purple-600 rounded-full transition-all"
                  style={{ width: `${Math.min(100, (predictionAnalysis.analyzedCount / 5) * 100)}%` }}
                />
              </div>
              <span className="text-[10px] font-bold text-purple-700 dark:text-purple-400 shrink-0">
                {Math.min(5, predictionAnalysis.analyzedCount)}/5 {t.predictionsLoggedShort}
              </span>
            </div>
          </div>
        ) : (
          <div className="space-y-3">
            {/* 7-day outlook strip */}
            <div className="space-y-1.5">
              <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                {t.predictionsStripLabel}
              </p>
              <div className="grid grid-cols-7 gap-1">
                {predictionAnalysis.upcomingDays.map((day) => {
                  const isSelected = selectedPredictionIso === day.dateIsoDay;
                  const hasData = day.weekdayAvg !== null;
                  const tileClasses = day.isLowRisk
                    ? isSelected
                      ? 'bg-rose-100 dark:bg-rose-950/60 border-rose-500'
                      : 'bg-rose-50/90 dark:bg-rose-950/35 border-rose-200 dark:border-rose-800/60'
                    : hasData && day.predictedScore >= 7.0
                    ? isSelected
                      ? 'bg-emerald-100 dark:bg-emerald-950/60 border-purple-500'
                      : 'bg-emerald-50/80 dark:bg-emerald-950/25 border-emerald-200/70 dark:border-emerald-800/40'
                    : isSelected
                    ? 'bg-slate-200/80 dark:bg-slate-700 border-purple-500'
                    : 'bg-slate-50 dark:bg-slate-900/40 border-slate-200/70 dark:border-slate-700/60';

                  return (
                    <button
                      key={day.dateIsoDay}
                      type="button"
                      onClick={() =>
                        setSelectedPredictionIso(isSelected ? null : day.dateIsoDay)
                      }
                      className={`p-1.5 rounded-xl border text-center transition-all flex flex-col items-center gap-0.5 ${tileClasses}`}
                    >
                      <span
                        className={`text-[10px] font-bold ${
                          day.isLowRisk
                            ? 'text-rose-600 dark:text-rose-400'
                            : 'text-slate-700 dark:text-slate-200'
                        }`}
                      >
                        {day.dayLabelShort}
                      </span>
                      <span className="text-[8px] text-slate-400 dark:text-slate-500">
                        {day.dateLabel}
                      </span>
                      <span
                        className={`text-[10px] font-extrabold font-mono ${
                          !hasData
                            ? 'text-slate-400'
                            : day.isLowRisk
                            ? 'text-rose-600 dark:text-rose-400'
                            : day.predictedScore >= 7.0
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : 'text-purple-600 dark:text-purple-400'
                        }`}
                      >
                        {hasData ? `~${day.predictedScore.toFixed(1)}` : '–'}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>

            {(() => {
              const selectedDay = predictionAnalysis.upcomingDays.find(
                (d) => d.dateIsoDay === selectedPredictionIso
              );
              const renderWatchCard = (day: (typeof predictionAnalysis.upcomingDays)[number]) => {
                const isSevere = day.predictedScore <= 4.8;
                const confLabel =
                  day.confidence === 'high'
                    ? t.predictionsConfHigh
                    : day.confidence === 'medium'
                    ? t.predictionsConfMed
                    : t.predictionsConfLow;

                return (
                  <div
                    key={day.dateIsoDay}
                    className={`p-3 rounded-2xl border space-y-2 ${
                      isSevere
                        ? 'bg-rose-50/80 dark:bg-rose-950/30 border-rose-200 dark:border-rose-800/60'
                        : 'bg-amber-50/80 dark:bg-amber-950/30 border-amber-200 dark:border-amber-800/60'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2 flex-wrap">
                      <div className="flex items-center gap-1.5">
                        <AlertTriangle
                          className={`w-3.5 h-3.5 shrink-0 ${
                            isSevere
                              ? 'text-rose-600 dark:text-rose-400'
                              : 'text-amber-600 dark:text-amber-400'
                          }`}
                        />
                        <span className="text-xs font-bold text-slate-800 dark:text-slate-100">
                          {day.dayLabelFull} · {day.dateLabel}
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5">
                        <span
                          className={`text-[10px] font-extrabold font-mono px-2 py-0.5 rounded-full ${
                            isSevere
                              ? 'bg-rose-100 dark:bg-rose-900/50 text-rose-700 dark:text-rose-300'
                              : 'bg-amber-100 dark:bg-amber-900/50 text-amber-700 dark:text-amber-300'
                          }`}
                        >
                          ~{day.predictedScore.toFixed(1)}/10
                        </span>
                        <span className="text-[10px] font-medium px-2 py-0.5 rounded-full bg-white/80 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                          {confLabel}
                        </span>
                      </div>
                    </div>

                    {day.explanation && (
                      <p className="text-[11px] text-slate-700 dark:text-slate-200 leading-relaxed">
                        {day.explanation}
                      </p>
                    )}

                    {day.drivers.length > 0 && (
                      <div className="space-y-1">
                        <p className="text-[10px] font-semibold text-slate-500 dark:text-slate-400">
                          {t.predictionsDriversLabel}
                        </p>
                        <div className="flex flex-wrap gap-1.5">
                          {day.drivers.map((drv) => (
                            <span
                              key={drv.tagsLine}
                              className={`text-[10px] font-semibold px-2 py-0.5 rounded-lg bg-white dark:bg-slate-800 border ${
                                isSevere
                                  ? 'border-rose-200 dark:border-rose-800/60 text-rose-700 dark:text-rose-300'
                                  : 'border-amber-200 dark:border-amber-800/60 text-amber-700 dark:text-amber-300'
                              }`}
                            >
                              {drv.tagsLine} · {drv.avgScore.toFixed(1)}/10 ({drv.count}x)
                            </span>
                          ))}
                        </div>
                      </div>
                    )}

                    {day.counterbalance && (
                      <p className="text-[10px] font-semibold text-emerald-700 dark:text-emerald-400">
                        {t.predictionsHelpsMost}: {day.counterbalance.tagsLine} (
                        {day.counterbalance.avgScore.toFixed(1)}/10 · {day.counterbalance.count}x)
                      </p>
                    )}
                  </div>
                );
              };

              if (selectedDay) {
                if (selectedDay.isLowRisk) return renderWatchCard(selectedDay);
                return (
                  <div className="p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/50 border border-slate-200/80 dark:border-slate-700/60 space-y-1.5">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-slate-800 dark:text-slate-100">
                        {selectedDay.dayLabelFull} · {selectedDay.dateLabel}
                      </span>
                      {selectedDay.weekdayAvg !== null && (
                        <span className="text-[11px] font-bold font-mono text-emerald-600 dark:text-emerald-400">
                          ~{selectedDay.predictedScore.toFixed(1)}/10
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-slate-600 dark:text-slate-300">
                      {selectedDay.weekdayAvg === null
                        ? t.predictionsDayNoData
                        : `${t.predictionsDaySteady} (${selectedDay.weekdayAvg.toFixed(1)}/10 · ${selectedDay.weekdayCount}x).`}
                    </p>
                    {selectedDay.counterbalance && (
                      <p className="text-[10px] font-semibold text-emerald-700 dark:text-emerald-400">
                        {t.predictionsHelpsMost}: {selectedDay.counterbalance.tagsLine} (
                        {selectedDay.counterbalance.avgScore.toFixed(1)}/10)
                      </p>
                    )}
                  </div>
                );
              }

              if (predictionAnalysis.lowRiskDays.length > 0) {
                return (
                  <div className="space-y-2">
                    <p className="text-[10px] font-bold uppercase tracking-wider text-rose-600 dark:text-rose-400">
                      {t.predictionsWatchHeader}
                    </p>
                    <div className="space-y-2">
                      {predictionAnalysis.lowRiskDays.map((day) => renderWatchCard(day))}
                    </div>
                  </div>
                );
              }

              const topAnchor = predictionAnalysis.upcomingDays.find((d) => d.counterbalance)?.counterbalance;
              return (
                <div className="p-3 rounded-2xl bg-emerald-50/70 dark:bg-emerald-950/25 border border-emerald-200/70 dark:border-emerald-800/40 flex items-start gap-2.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0 mt-0.5" />
                  <div className="space-y-1">
                    <p className="text-xs font-bold text-emerald-700 dark:text-emerald-300">
                      {t.predictionsSteadyTitle}
                    </p>
                    <p className="text-[11px] text-slate-600 dark:text-slate-300 leading-relaxed">
                      {t.predictionsSteadyBody}
                    </p>
                    {topAnchor && (
                      <p className="text-[10px] font-semibold text-emerald-700 dark:text-emerald-400">
                        {t.predictionsHelpsMost}: {topAnchor.tagsLine} ({topAnchor.avgScore.toFixed(1)}/10)
                      </p>
                    )}
                  </div>
                </div>
              );
            })()}
          </div>
        )}
        </div>
  );
};
