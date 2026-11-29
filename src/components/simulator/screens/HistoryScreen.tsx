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
      { direction: 'up' | 'down' | 'stable'; prevScore: number }
    >();

    chronoAsc.forEach((entry, idx) => {
      if (idx === 0) return;
      const prevScore = chronoAsc[idx - 1].score;
      const diff = entry.score - prevScore;
      const direction: 'up' | 'down' | 'stable' =
        diff >= 2 ? 'up' : diff <= -2 ? 'down' : 'stable';
      map.set(entry.id, { direction, prevScore });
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

  const moodMap = useMemo(() => new Map(moods.map((m) => [m.score, m])), [moods]);
  const placeIconMap = useMemo(() => new Map(places.map((p) => [p.label, p.icon])), [places]);
  const peopleIconMap = useMemo(() => new Map(people.map((p) => [p.label, p.icon])), [people]);
  const activityIconMap = useMemo(
    () => new Map(activities.map((a) => [a.label, a.icon])),
    [activities]
  );

  const renderCard = (entry: MoodEntry) => {
    const moodObj = moodMap.get(entry.score) || {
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
        ? `Score ${entry.score}/10 vs saisie préc. (${trend.prevScore}/10)`
        : `Score ${entry.score}/10 vs previous entry (${trend.prevScore}/10)`
      : undefined;

    return (
      <div
        key={entry.id}
        className="bg-white dark:bg-[#1E293B] p-3.5 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 flex items-start justify-between gap-3"
      >
        <div className="flex items-start gap-3 min-w-0">
          <div className="flex flex-col items-center gap-1.5 shrink-0 select-none">
            <div className="text-2xl p-2 rounded-2xl bg-[#F1F5F9] dark:bg-[#0F172A] flex flex-col items-center justify-center min-w-[50px]">
              <span>{moodObj.emoji}</span>
              <span className="text-[10px] font-bold text-[#49454F] dark:text-[#94A3B8] mt-0.5 tabular-nums">
                {entry.score}/10
              </span>
            </div>
            {trend && (
              <div
                title={trendTooltip}
                aria-label={trendTooltip}
                className="min-w-[50px] py-1 px-2 rounded-xl bg-[#F1F5F9] dark:bg-[#0F172A] flex items-center justify-center"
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

          <div className="space-y-1.5 min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="font-bold text-xs text-[#1D1B20] dark:text-slate-100">
                {moodObj.label}
              </span>
              <span
                title={isCustomTime ? t.pastEvent : undefined}
                className="inline-flex items-center gap-1 text-[10px] bg-[#F1F5F9] dark:bg-slate-700/60 text-[#49454F] dark:text-slate-300 px-2 py-0.5 rounded-full font-mono tabular-nums"
              >
                {isCustomTime && (
                  <History className="w-3 h-3 text-[#6750A4] dark:text-[#A855F7] shrink-0" />
                )}
                <span>
                  {formattedDate} @ {formattedTime}
                </span>
              </span>
            </div>

            <div className="flex flex-wrap gap-1.5 text-[11px]">
              {entry.place && (
                <span className="inline-flex items-center gap-1 bg-[#EADDFF]/65 dark:bg-[#581C87]/50 text-[#21005D] dark:text-[#F3E8FF] px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(placeIconMap.get(entry.place), 'w-3 h-3')}
                  <span>{entry.place}</span>
                </span>
              )}
              {entry.people && (
                <span className="inline-flex items-center gap-1 bg-blue-50 dark:bg-blue-950/50 text-blue-700 dark:text-blue-300 px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(peopleIconMap.get(entry.people), 'w-3 h-3')}
                  <span>{entry.people}</span>
                </span>
              )}
              {entry.activity && (
                <span className="inline-flex items-center gap-1 bg-emerald-50 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-300 px-2 py-0.5 rounded-md font-medium">
                  {renderTagIcon(activityIconMap.get(entry.activity), 'w-3 h-3')}
                  <span>{entry.activity}</span>
                </span>
              )}
            </div>

            {entry.note && (
              <p className="text-xs text-[#49454F] dark:text-[#94A3B8] italic mt-1 break-words">
                “{entry.note}”
              </p>
            )}
          </div>
        </div>

        <button
          type="button"
          onClick={() => handleDelete(entry.id)}
          className="min-w-[40px] min-h-[40px] flex items-center justify-center text-slate-400 dark:text-slate-500 hover:text-rose-500 dark:hover:text-rose-400 rounded-xl transition shrink-0"
          title={t.deleteEntry}
          aria-label={t.deleteEntry}
        >
          <Trash2 className="w-4 h-4" />
        </button>
      </div>
    );
  };

  // Grouped entries preserving newest-first insertion order via Map
  const groups = useMemo(() => {
    const result = new Map<string, { label: string; items: MoodEntry[] }>();
    if (grouping === 'all') return result;
    sorted.forEach((e) => {
      const d = new Date(entryMillisMap.get(e.id) ?? e.id);
      const isDay = grouping === 'day';
      const key = isDay
        ? `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
        : getWeekKey(d);
      let group = result.get(key);
      if (!group) {
        const label = isDay
          ? d.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-US', {
              weekday: 'long',
              day: 'numeric',
              month: 'long',
            })
          : key;
        group = { label, items: [] };
        result.set(key, group);
      }
      group.items.push(e);
    });
    return result;
  }, [sorted, entryMillisMap, grouping, lang]);

  return (
    <div className="flex flex-col gap-4 p-4 pb-6 text-[#1D1B20] dark:text-[#F8FAFC]">
      {/* Top Header & Grouping Buttons */}
      <div className="flex justify-between items-center px-1 flex-wrap gap-2">
        <div className="flex items-center gap-2">
          <h2 className="text-sm font-semibold text-[#49454F] dark:text-slate-300 uppercase tracking-wider">
            {t.historyTitle}
          </h2>
          <span className="text-xs bg-[#EADDFF] dark:bg-[#1E293B] text-[#21005D] dark:text-slate-300 px-2.5 py-0.5 rounded-full font-medium tabular-nums">
            {entries.length} {t.entries}
          </span>
        </div>

        <div className="flex bg-[#F1F5F9] dark:bg-[#0F172A] p-1 rounded-xl border border-[#CAC4D0]/60 dark:border-slate-700/60 text-xs font-medium">
          <button
            type="button"
            onClick={() => setGrouping('all')}
            className={`min-h-[34px] px-2.5 py-1 rounded-lg transition-all ${
              grouping === 'all'
                ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                : 'text-[#49454F] dark:text-slate-400'
            }`}
          >
            {t.histGroupAll}
          </button>
          <button
            type="button"
            onClick={() => setGrouping('day')}
            className={`min-h-[34px] px-2.5 py-1 rounded-lg transition-all ${
              grouping === 'day'
                ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                : 'text-[#49454F] dark:text-slate-400'
            }`}
          >
            {t.histGroupDay}
          </button>
          <button
            type="button"
            onClick={() => setGrouping('week')}
            className={`min-h-[34px] px-2.5 py-1 rounded-lg transition-all ${
              grouping === 'week'
                ? 'bg-[#6750A4] dark:bg-[#A855F7] text-white shadow-sm font-semibold'
                : 'text-[#49454F] dark:text-slate-400'
            }`}
          >
            {t.histGroupWeek}
          </button>
        </div>
      </div>

      {/* Entries List */}
      {entries.length === 0 ? (
        <div className="text-center py-12 text-[#49454F] dark:text-slate-400">
          <p className="text-sm">{t.noData}</p>
        </div>
      ) : grouping === 'all' ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">{sorted.map(renderCard)}</div>
      ) : (
        <div className="space-y-4">
          {Array.from(groups.entries()).map(([groupKey, group]) => {
            const groupEntries = group.items;
            const groupAvg = (
              groupEntries.reduce((acc, curr) => acc + curr.score, 0) / groupEntries.length
            ).toFixed(1);

            return (
              <div key={groupKey} className="space-y-2.5">
                <div className="flex justify-between items-center pt-2 pb-1 border-b border-[#CAC4D0]/60 dark:border-slate-700/60">
                  <h3 className="text-xs font-bold text-[#6750A4] dark:text-[#A855F7] capitalize flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5" />
                    <span>{group.label}</span>
                  </h3>
                  <span className="text-[11px] font-bold text-[#49454F] dark:text-slate-300 bg-[#F1F5F9] dark:bg-[#1E293B] px-2.5 py-0.5 rounded-md tabular-nums">
                    {t.avgPrefix}: {groupAvg}/10
                  </span>
                </div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
                  {groupEntries.map(renderCard)}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
