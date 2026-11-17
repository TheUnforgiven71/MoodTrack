import React, { useState } from 'react';
import { Language, HtmlMoodEntry, MoodOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Filter, Smile, MapPin, Flame, Brain, Calendar } from 'lucide-react';

interface DashboardScreenProps {
  lang: Language;
  entries: HtmlMoodEntry[];
  moods: MoodOption[];
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({ lang, entries, moods }) => {
  const t = I18N[lang];
  const [timeFilter, setTimeFilter] = useState<'all' | 'today' | 'this_week' | 'this_month' | 'last_30' | 'custom'>('all');
  const [grouping, setGrouping] = useState<'latest' | 'day' | 'week'>('day');
  const [customStart, setCustomStart] = useState<string>('');
  const [customEnd, setCustomEnd] = useState<string>('');

  // Filter entries
  const filteredEntries = entries.filter((e) => {
    const entryDate = new Date(e.date);
    const now = new Date();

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
      if (customStart && entryDate < new Date(customStart)) return false;
      if (customEnd && entryDate > new Date(customEnd + 'T23:59:59')) return false;
      return true;
    }
    return true;
  });

  // Average score
  const avgScore =
    filteredEntries.length > 0
      ? (filteredEntries.reduce((sum, e) => sum + e.score, 0) / filteredEntries.length).toFixed(1)
      : '-';

  // Top place
  const placeCounts: Record<string, number> = {};
  filteredEntries.forEach((e) => {
    if (e.place) placeCounts[e.place] = (placeCounts[e.place] || 0) + 1;
  });
  const topPlace =
    Object.keys(placeCounts).length > 0
      ? Object.keys(placeCounts).reduce((a, b) => (placeCounts[a] > placeCounts[b] ? a : b))
      : '-';

  // Streak calculation
  const uniqueDates = [
    ...new Set(entries.map((e) => new Date(e.date).toISOString().slice(0, 10))),
  ].sort();
  let currentStreak = 0;
  let maxStreak = 0;
  let tempStreak = 0;
  const todayStr = new Date().toISOString().slice(0, 10);
  const yesterdayStr = new Date(Date.now() - 86400000).toISOString().slice(0, 10);

  for (let i = 0; i < uniqueDates.length; i++) {
    if (i === 0) tempStreak = 1;
    else {
      const diff = Math.round(
        (new Date(uniqueDates[i]).getTime() - new Date(uniqueDates[i - 1]).getTime()) / 86400000
      );
      tempStreak = diff === 1 ? tempStreak + 1 : 1;
    }
    if (tempStreak > maxStreak) maxStreak = tempStreak;
  }

  if (uniqueDates.includes(todayStr) || uniqueDates.includes(yesterdayStr)) {
    let check = new Date(uniqueDates.includes(todayStr) ? todayStr : yesterdayStr);
    while (uniqueDates.includes(check.toISOString().slice(0, 10))) {
      currentStreak++;
      check.setDate(check.getDate() - 1);
    }
  }

  // Distribution
  let topCount = 0;
  let posCount = 0;
  let neuCount = 0;
  let diffCount = 0;
  filteredEntries.forEach((e) => {
    if (e.score >= 8) topCount++;
    else if (e.score >= 6) posCount++;
    else if (e.score >= 4) neuCount++;
    else diffCount++;
  });
  const total = filteredEntries.length || 1;

  // Weekdays (Monday = 0, Sunday = 6)
  const weekdaySums = [0, 0, 0, 0, 0, 0, 0];
  const weekdayCounts = [0, 0, 0, 0, 0, 0, 0];
  const weekdayIndexMap = [6, 0, 1, 2, 3, 4, 5]; // Sunday is 6

  filteredEntries.forEach((e) => {
    const idx = weekdayIndexMap[new Date(e.date).getDay()];
    weekdaySums[idx] += e.score;
    weekdayCounts[idx]++;
  });

  // Correlations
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

  const actCorrelations = calcCorrelation('activity');
  const placeCorrelations = calcCorrelation('place');
  const peopleCorrelations = calcCorrelation('people');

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

  const sortedChronological = [...filteredEntries].sort(
    (a, b) => new Date(a.date).getTime() - new Date(b.date).getTime()
  );

  const latestRecorded =
    sortedChronological.length > 0 ? sortedChronological[sortedChronological.length - 1] : null;
  const latestMoodEmoji = latestRecorded
    ? moods.find((m) => m.score === latestRecorded.score)?.emoji || '🙂'
    : '🙂';

  const chartPoints: { label: string; value: number }[] = (() => {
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
  })();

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

  return (
    <div className="flex flex-col gap-4 p-4 pb-24 text-slate-800 dark:text-slate-100">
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

        {/* By Activity */}
        <div className="space-y-1.5">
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
    </div>
  );
};
