import React, { useMemo, useState } from 'react';
import { Language, MoodEntry, MoodOption, TagOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Trash2, Calendar, History, ArrowUp, ArrowDown, ArrowRight } from 'lucide-react';
import { renderTagIcon } from '../tagIcons';

interface HistoryScreenProps {
  lang: Language;
  entries: MoodEntry[];
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  onDeleteEntry: (id: number) => void;
  onShowToast: (msg: string) => void;
}

export const HistoryScreen: React.FC<HistoryScreenProps> = ({
  lang,
  entries,
  moods,
  places,
  people,
  activities,
  onDeleteEntry,
  onShowToast,
}) => {
  const t = I18N[lang];
  const [grouping, setGrouping] = useState<'all' | 'day' | 'week'>('all');

  const entryMillisMap = useMemo(() => {
    const map = new Map<number, number>();
    entries.forEach((e) => {
      const ms = Date.parse(e.date);
      map.set(e.id, Number.isFinite(ms) ? ms : e.id);
    });
    return map;
  }, [entries]);

  const sorted = useMemo(
    () =>
      [...entries].sort((a, b) => {
        const ta = entryMillisMap.get(a.id) ?? a.id;
        const tb = entryMillisMap.get(b.id) ?? b.id;
        return tb - ta || b.id - a.id;
      }),
    [entries, entryMillisMap]
  );

  const entryTrends = useMemo(() => {
    const chronoAsc = [...entries].sort((a, b) => {
      const ta = entryMillisMap.get(a.id) ?? a.id;
      const tb = entryMillisMap.get(b.id) ?? b.id;
      return ta - tb || a.id - b.id;
    });

    const map = new Map<
      number,
      { direction: 'up' | 'down' | 'stable'; prevAvg: number; count: number }
    >();

    chronoAsc.forEach((entry, idx) => {
      if (idx === 0) return;
      const prev = chronoAsc.slice(Math.max(0, idx - 3), idx);
      const prevAvg = prev.reduce((sum, item) => sum + item.score, 0) / prev.length;
      const diff = entry.score - prevAvg;
      const direction: 'up' | 'down' | 'stable' =
        diff >= 0.5 ? 'up' : diff <= -0.5 ? 'down' : 'stable';
      map.set(entry.id, { direction, prevAvg, count: prev.length });
    });

    return map;
  }, [entries, entryMillisMap]);

  const handleDelete = (id: number) => {
    onDeleteEntry(id);
    onShowToast(t.toastDeleted);
  };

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

  const renderCard = (entry: MoodEntry) => {
    const moodObj = moods.find((m) => m.score === entry.score) || {
      emoji: '😐',
      label: `Score: ${entry.score}`,
      score: entry.score,
    };
    const eventMs = entryMillisMap.get(entry.id) ?? entry.id;
    const dateObj = new Date(eventMs);
    const formattedDate = dateObj.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-US', {
      weekday: 'short',
      day: 'numeric',
      month: 'short',
    });
    const formattedTime = dateObj.toLocaleTimeString(lang === 'fr' ? 'fr-FR' : 'en-US', {
      hour: '2-digit',
      minute: '2-digit',
    });

    const isCustomTime = Math.abs(eventMs - entry.id) > 60000;
    const trend = entryTrends.get(entry.id);
    const trendTooltip = trend
      ? lang === 'fr'
        ? `Score ${entry.score}/10 vs moy. ${trend.count} préc. (${trend.prevAvg.toFixed(1)}/10)`
        : `Score ${entry.score}/10 vs last ${trend.count} avg (${trend.prevAvg.toFixed(1)}/10)`
      : undefined;

    return (
      <div
        key={entry.id}
        className="bg-white dark:bg-slate-800 p-3.5 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700/60 flex items-start justify-between gap-3"
      >
        <div className="flex items-start gap-3">
          <div className="flex flex-col items-center gap-1.5 shrink-0 select-none">
            <div className="text-2xl p-2 rounded-2xl bg-slate-50 dark:bg-slate-900 flex flex-col items-center justify-center min-w-[48px]">
              <span>{moodObj.emoji}</span>
              <span className="text-[10px] font-bold text-slate-500 dark:text-slate-400 mt-0.5">
                {entry.score}/10
              </span>
            </div>
            {trend && (
              <div
                title={trendTooltip}
                aria-label={trendTooltip}
                className="min-w-[48px] py-1 px-2 rounded-xl bg-slate-50 dark:bg-slate-900 flex items-center justify-center"
              >
                {trend.direction === 'up' ? (
                  <ArrowUp className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
                ) : trend.direction === 'down' ? (
                  <ArrowDown className="w-3.5 h-3.5 text-rose-600 dark:text-rose-400" />
                ) : (
                  <ArrowRight className="w-3.5 h-3.5 text-slate-500 dark:text-slate-400" />
                )}
              </div>
            )}
          </div>

          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <span className="font-bold text-xs text-slate-800 dark:text-slate-100">
                {moodObj.label}
              </span>
              <span
                title={isCustomTime ? t.pastEvent : undefined}
                className="inline-flex items-center gap-1 text-[10px] bg-slate-100 dark:bg-slate-700/60 text-slate-500 dark:text-slate-400 px-2 py-0.5 rounded-full font-mono"
              >
                {isCustomTime && (
                  <History className="w-3 h-3 text-purple-600 dark:text-purple-400 shrink-0" />
                )}
                <span>{formattedDate} @ {formattedTime}</span>
              </span>
            </div>

            <div className="flex flex-wrap gap-1 text-[11px]">
              {entry.place && (
                <span className="inline-flex items-center gap-1 bg-purple-50 dark:bg-purple-950/50 text-purple-700 dark:text-purple-300 px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(places.find((p) => p.label === entry.place)?.icon, 'w-3 h-3')}
                  <span>{entry.place}</span>
                </span>
              )}
              {entry.people && (
                <span className="inline-flex items-center gap-1 bg-blue-50 dark:bg-blue-950/50 text-blue-700 dark:text-blue-300 px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(people.find((p) => p.label === entry.people)?.icon, 'w-3 h-3')}
                  <span>{entry.people}</span>
                </span>
              )}
              {entry.activity && (
                <span className="inline-flex items-center gap-1 bg-emerald-50 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-300 px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(activities.find((a) => a.label === entry.activity)?.icon, 'w-3 h-3')}
                  <span>{entry.activity}</span>
                </span>
              )}
            </div>

            {entry.note && (
              <p className="text-xs text-slate-500 dark:text-slate-400 italic mt-1">
                "{entry.note}"
              </p>
            )}
          </div>
        </div>

        <button
          onClick={() => handleDelete(entry.id)}
          className="text-slate-300 dark:text-slate-600 hover:text-rose-500 p-1 transition"
          title="Delete entry"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      </div>
    );
  };

  // Grouped entries if day or week
  const groups = useMemo(() => {
    const result: Record<string, MoodEntry[]> = {};
    if (grouping === 'all') return result;
    sorted.forEach((e) => {
      const d = new Date(entryMillisMap.get(e.id) ?? e.id);
      const key =
        grouping === 'day'
          ? d.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-US', {
              weekday: 'long',
              day: 'numeric',
              month: 'long',
            })
          : getWeekKey(d);
      if (!result[key]) result[key] = [];
      result[key].push(e);
    });
    return result;
  }, [sorted, entryMillisMap, grouping, lang]);

  return (
    <div className="flex flex-col gap-4 p-4 pb-24 text-slate-800 dark:text-slate-100">
      {/* Top Header & Grouping Buttons */}
      <div className="flex justify-between items-center px-1 flex-wrap gap-2">
        <div className="flex items-center space-x-2">
          <h2 className="text-sm font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
            {t.historyTitle}
          </h2>
          <span className="text-xs bg-purple-100 dark:bg-slate-800 text-purple-700 dark:text-slate-300 px-2.5 py-0.5 rounded-full font-medium">
            {entries.length} {t.entries}
          </span>
        </div>

        <div className="flex bg-slate-100 dark:bg-slate-900 p-1 rounded-xl border border-slate-200/60 dark:border-slate-700/60 text-xs font-medium">
          <button
            onClick={() => setGrouping('all')}
            className={`px-2 py-0.5 rounded-lg transition-all ${
              grouping === 'all'
                ? 'bg-purple-700 text-white shadow-sm font-semibold'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.histGroupAll}
          </button>
          <button
            onClick={() => setGrouping('day')}
            className={`px-2 py-0.5 rounded-lg transition-all ${
              grouping === 'day'
                ? 'bg-purple-700 text-white shadow-sm font-semibold'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.histGroupDay}
          </button>
          <button
            onClick={() => setGrouping('week')}
            className={`px-2 py-0.5 rounded-lg transition-all ${
              grouping === 'week'
                ? 'bg-purple-700 text-white shadow-sm font-semibold'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.histGroupWeek}
          </button>
        </div>
      </div>

      {/* Entries List */}
      {entries.length === 0 ? (
        <div className="text-center py-12 text-slate-400">
          <p className="text-sm">{t.noData}</p>
        </div>
      ) : grouping === 'all' ? (
        <div className="space-y-2.5">{sorted.map(renderCard)}</div>
      ) : (
        <div className="space-y-4">
          {Object.keys(groups).map((groupKey) => {
            const groupEntries = groups[groupKey];
            const groupAvg = (
              groupEntries.reduce((acc, curr) => acc + curr.score, 0) / groupEntries.length
            ).toFixed(1);

            return (
              <div key={groupKey} className="space-y-2">
                <div className="flex justify-between items-center pt-2 pb-1 border-b border-slate-200/60 dark:border-slate-700/60">
                  <h3 className="text-xs font-bold text-purple-600 dark:text-purple-400 capitalize flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5" />
                    <span>{groupKey}</span>
                  </h3>
                  <span className="text-[10px] font-bold text-slate-500 dark:text-slate-400 bg-slate-100 dark:bg-slate-800 px-2 py-0.5 rounded-md">
                    Avg: {groupAvg}/10
                  </span>
                </div>
                <div className="space-y-2">{groupEntries.map(renderCard)}</div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
