import React, { useMemo, useState } from 'react';
import { CalendarDays, ChevronLeft, ChevronRight, Clock, X } from 'lucide-react';
import { HtmlMoodEntry, Language, MoodOption } from '../../../types';
import { I18N } from '../../../data/initialData';

interface MoodCalendarViewProps {
  entries: HtmlMoodEntry[];
  moods: MoodOption[];
  lang: Language;
}

interface DayEntryDetail {
  id: number;
  timeStr: string;
  score: number;
  emoji: string;
  label: string;
  place: string;
  people: string;
  activity: string;
  note: string;
}

interface DaySummary {
  dateKey: string;
  day: number;
  primaryScore: number;
  avgScore: number;
  count: number;
  emoji: string;
  label: string;
  entries: DayEntryDetail[];
}

function getScoreBadgeClasses(score: number): {
  bg: string;
  border: string;
  text: string;
  dot: string;
  pillBg: string;
  pillText: string;
} {
  if (score >= 8) {
    return {
      bg: 'bg-emerald-500/90 dark:bg-emerald-600/90',
      border: 'border-emerald-600 dark:border-emerald-400/60',
      text: 'text-white',
      dot: 'bg-emerald-500',
      pillBg: 'bg-emerald-100 dark:bg-emerald-900/50',
      pillText: 'text-emerald-700 dark:text-emerald-300',
    };
  }
  if (score >= 6) {
    return {
      bg: 'bg-blue-500/90 dark:bg-blue-600/90',
      border: 'border-blue-600 dark:border-blue-400/60',
      text: 'text-white',
      dot: 'bg-blue-500',
      pillBg: 'bg-blue-100 dark:bg-blue-900/50',
      pillText: 'text-blue-700 dark:text-blue-300',
    };
  }
  if (score >= 4) {
    return {
      bg: 'bg-amber-500/90 dark:bg-amber-600/90',
      border: 'border-amber-600 dark:border-amber-400/60',
      text: 'text-white',
      dot: 'bg-amber-500',
      pillBg: 'bg-amber-100 dark:bg-amber-900/50',
      pillText: 'text-amber-700 dark:text-amber-300',
    };
  }
  return {
    bg: 'bg-rose-500/90 dark:bg-rose-600/90',
    border: 'border-rose-600 dark:border-rose-400/60',
    text: 'text-white',
    dot: 'bg-rose-500',
    pillBg: 'bg-rose-100 dark:bg-rose-900/50',
    pillText: 'text-rose-700 dark:text-rose-300',
  };
}

function toLocalDateKey(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export const MoodCalendarView: React.FC<MoodCalendarViewProps> = ({ entries, moods, lang }) => {
  const t = I18N[lang];
  const today = useMemo(() => new Date(), []);
  const todayKey = toLocalDateKey(today);

  const [viewYear, setViewYear] = useState<number>(today.getFullYear());
  const [viewMonth, setViewMonth] = useState<number>(today.getMonth()); // 0..11
  const [selectedDateKey, setSelectedDateKey] = useState<string | null>(null);

  const isCurrentMonth = viewYear === today.getFullYear() && viewMonth === today.getMonth();

  const monthTitle = useMemo(() => {
    const raw = new Date(viewYear, viewMonth, 1).toLocaleDateString(
      lang === 'fr' ? 'fr-FR' : 'en-US',
      { month: 'long', year: 'numeric' }
    );
    return raw.charAt(0).toUpperCase() + raw.slice(1);
  }, [viewYear, viewMonth, lang]);

  const resolveMood = (score: number): MoodOption | undefined =>
    moods.find((m) => m.score === score) ||
    moods.reduce<MoodOption | undefined>((closest, curr) => {
      if (!closest) return curr;
      return Math.abs(curr.score - score) < Math.abs(closest.score - score) ? curr : closest;
    }, undefined);

  // Group all entries by local YYYY-MM-DD and compute primary mood + individual entries
  const dayMap = useMemo(() => {
    const grouped: Record<string, { entry: HtmlMoodEntry; dateObj: Date; time: number }[]> = {};

    entries.forEach((e) => {
      const d = new Date(e.date);
      if (Number.isNaN(d.getTime())) return;
      if (d.getFullYear() !== viewYear || d.getMonth() !== viewMonth) return;
      const key = toLocalDateKey(d);
      if (!grouped[key]) grouped[key] = [];
      grouped[key].push({ entry: e, dateObj: d, time: d.getTime() });
    });

    const result: Record<string, DaySummary> = {};

    Object.entries(grouped).forEach(([key, list]) => {
      list.sort((a, b) => b.time - a.time); // newest first

      const freq = new Map<number, number>();
      let sum = 0;
      list.forEach(({ entry }) => {
        freq.set(entry.score, (freq.get(entry.score) || 0) + 1);
        sum += entry.score;
      });

      // Primary mood: most frequent score recorded that day (ties broken by latest entry)
      let primaryScore = list[0].entry.score;
      let bestCount = -1;
      for (const { entry } of list) {
        const count = freq.get(entry.score) || 0;
        if (count > bestCount) {
          bestCount = count;
          primaryScore = entry.score;
        }
      }

      const matchedPrimary = resolveMood(primaryScore);

      const detailedEntries: DayEntryDetail[] = list.map(({ entry, dateObj }) => {
        const m = resolveMood(entry.score);
        return {
          id: entry.id,
          timeStr: dateObj.toLocaleTimeString(lang === 'fr' ? 'fr-FR' : 'en-US', {
            hour: '2-digit',
            minute: '2-digit',
          }),
          score: entry.score,
          emoji: m?.emoji || '🙂',
          label: m?.label || `${entry.score}/10`,
          place: entry.place || '',
          people: entry.people || '',
          activity: entry.activity || '',
          note: entry.note || '',
        };
      });

      result[key] = {
        dateKey: key,
        day: Number(key.slice(8, 10)),
        primaryScore,
        avgScore: Number((sum / list.length).toFixed(1)),
        count: list.length,
        emoji: matchedPrimary?.emoji || '🙂',
        label: matchedPrimary?.label || `${primaryScore}/10`,
        entries: detailedEntries,
      };
    });

    return result;
  }, [entries, moods, viewYear, viewMonth, lang]);

  const monthSummaryStats = useMemo(() => {
    const days = Object.values(dayMap);
    if (days.length === 0) return { loggedDays: 0, avg: null as string | null };
    const totalAvg = days.reduce((acc, d) => acc + d.avgScore, 0) / days.length;
    return {
      loggedDays: days.length,
      avg: totalAvg.toFixed(1),
    };
  }, [dayMap]);

  const calendarCells = useMemo(() => {
    const firstDay = new Date(viewYear, viewMonth, 1);
    const daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate();
    const startOffset = (firstDay.getDay() + 6) % 7;

    const cells: Array<{
      key: string;
      day: number | null;
      dateKey: string | null;
      isFuture: boolean;
    }> = [];

    for (let i = 0; i < startOffset; i++) {
      cells.push({ key: `empty-start-${i}`, day: null, dateKey: null, isFuture: false });
    }

    for (let d = 1; d <= daysInMonth; d++) {
      const cellDate = new Date(viewYear, viewMonth, d);
      const dateKey = toLocalDateKey(cellDate);
      const isFuture = dateKey > todayKey;
      cells.push({ key: dateKey, day: d, dateKey, isFuture });
    }

    while (cells.length % 7 !== 0) {
      cells.push({ key: `empty-end-${cells.length}`, day: null, dateKey: null, isFuture: false });
    }

    return cells;
  }, [viewYear, viewMonth, todayKey]);

  const activeDaySummary = selectedDateKey ? dayMap[selectedDateKey] || null : null;
  const selectedDayNumber = selectedDateKey ? Number(selectedDateKey.slice(8, 10)) : null;

  const handlePrevMonth = () => {
    setSelectedDateKey(null);
    if (viewMonth === 0) {
      setViewYear((y) => y - 1);
      setViewMonth(11);
    } else {
      setViewMonth((m) => m - 1);
    }
  };

  const handleNextMonth = () => {
    if (isCurrentMonth) return;
    setSelectedDateKey(null);
    if (viewMonth === 11) {
      setViewYear((y) => y + 1);
      setViewMonth(0);
    } else {
      setViewMonth((m) => m + 1);
    }
  };

  return (
    <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
      {/* Header */}
      <div className="flex items-start justify-between gap-2">
        <div className="space-y-0.5">
          <div className="flex items-center gap-1.5 text-purple-600 dark:text-purple-400">
            <CalendarDays className="w-4 h-4 shrink-0" />
            <h2 className="text-xs font-semibold uppercase tracking-wider">
              {t.calendarTitle}
            </h2>
          </div>
          <p className="text-[10px] text-slate-400">{t.calendarSubtitle}</p>
        </div>

        {monthSummaryStats.loggedDays > 0 && (
          <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-purple-50 dark:bg-purple-950/60 text-purple-700 dark:text-purple-300 border border-purple-200/70 dark:border-purple-800/60 shrink-0 font-mono">
            {monthSummaryStats.loggedDays} {t.calendarLoggedDays} · {monthSummaryStats.avg}/10
          </span>
        )}
      </div>

      {/* Month Switcher */}
      <div className="flex items-center justify-between bg-slate-50 dark:bg-slate-900/70 px-2 py-1.5 rounded-2xl border border-slate-200/60 dark:border-slate-700/50">
        <button
          type="button"
          onClick={handlePrevMonth}
          className="p-1.5 rounded-xl text-slate-600 dark:text-slate-300 hover:bg-white dark:hover:bg-slate-800 transition active:scale-95"
          aria-label="Previous month"
        >
          <ChevronLeft className="w-4 h-4" />
        </button>

        <div className="flex items-center gap-2">
          <span className="text-xs font-bold text-slate-800 dark:text-slate-100">
            {monthTitle}
          </span>
          {!isCurrentMonth && (
            <button
              type="button"
              onClick={() => {
                setViewYear(today.getFullYear());
                setViewMonth(today.getMonth());
                setSelectedDateKey(null);
              }}
              className="text-[10px] font-semibold px-2 py-0.5 rounded-lg bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-300 hover:bg-purple-200 dark:hover:bg-purple-900 transition"
            >
              {t.optToday}
            </button>
          )}
        </div>

        <button
          type="button"
          onClick={handleNextMonth}
          disabled={isCurrentMonth}
          className="p-1.5 rounded-xl text-slate-600 dark:text-slate-300 hover:bg-white dark:hover:bg-slate-800 transition active:scale-95 disabled:opacity-30 disabled:pointer-events-none"
          aria-label="Next month"
        >
          <ChevronRight className="w-4 h-4" />
        </button>
      </div>

      {/* Weekday Column Headers */}
      <div className="grid grid-cols-7 gap-1.5 text-center">
        {t.calendarShortDays.map((dayInitial, idx) => (
          <span
            key={`${dayInitial}-${idx}`}
            className="text-[10px] font-bold text-slate-400 dark:text-slate-500 uppercase py-0.5"
          >
            {dayInitial}
          </span>
        ))}
      </div>

      {/* Month Days Grid */}
      <div className="grid grid-cols-7 gap-1.5">
        {calendarCells.map((cell) => {
          if (cell.day === null || cell.dateKey === null) {
            return <div key={cell.key} className="aspect-square" />;
          }

          const summary = dayMap[cell.dateKey];
          const isToday = cell.dateKey === todayKey;
          const isSelected = cell.dateKey === selectedDateKey;

          if (summary) {
            const palette = getScoreBadgeClasses(summary.primaryScore);
            return (
              <button
                key={cell.key}
                type="button"
                onClick={() =>
                  setSelectedDateKey((prev) => (prev === cell.dateKey ? null : cell.dateKey))
                }
                className={`aspect-square rounded-xl flex flex-col items-center justify-center leading-none border transition-all active:scale-95 relative ${
                  palette.bg
                } ${palette.border} ${palette.text} ${
                  isSelected
                    ? 'ring-2 ring-slate-900 dark:ring-white ring-offset-1 dark:ring-offset-slate-800 scale-[1.03]'
                    : isToday
                    ? 'ring-2 ring-purple-500 ring-offset-1 dark:ring-offset-slate-800'
                    : 'shadow-xs'
                }`}
                title={`${cell.dateKey}: ${summary.emoji} ${summary.label} (${summary.primaryScore}/10)`}
              >
                <span className="text-[10px] font-bold font-mono">{cell.day}</span>
                <span className="text-[11px] leading-none mt-0.5 select-none">{summary.emoji}</span>
                {summary.count > 1 && (
                  <span className="absolute top-0.5 right-1 w-1 h-1 rounded-full bg-white/90" />
                )}
              </button>
            );
          }

          if (!cell.isFuture) {
            return (
              <button
                key={cell.key}
                type="button"
                onClick={() =>
                  setSelectedDateKey((prev) => (prev === cell.dateKey ? null : cell.dateKey))
                }
                className={`aspect-square rounded-xl flex items-center justify-center text-[11px] font-mono transition-all active:scale-95 ${
                  isSelected
                    ? 'ring-2 ring-slate-900 dark:ring-white ring-offset-1 dark:ring-offset-slate-800 font-bold text-slate-800 dark:text-slate-100 bg-slate-200 dark:bg-slate-700'
                    : isToday
                    ? 'border-2 border-purple-500 text-purple-700 dark:text-purple-300 font-bold bg-purple-50/70 dark:bg-purple-950/30'
                    : 'text-slate-500 dark:text-slate-400 bg-slate-100/75 dark:bg-slate-900/60 hover:bg-slate-200/70 dark:hover:bg-slate-800'
                }`}
              >
                {cell.day}
              </button>
            );
          }

          return (
            <div
              key={cell.key}
              className="aspect-square rounded-xl flex items-center justify-center text-[11px] font-mono text-slate-300 dark:text-slate-600 bg-slate-50/40 dark:bg-slate-900/30"
            >
              {cell.day}
            </div>
          );
        })}
      </div>

      {/* Selected Day Mean & Individual Entries Inspector */}
      {selectedDateKey && activeDaySummary ? (
        <div className="p-3 rounded-2xl bg-slate-50 dark:bg-slate-900/80 border border-slate-200/80 dark:border-slate-700/70 space-y-2.5">
          {/* Date Header + Daily Mean Summary */}
          <div className="flex items-start justify-between gap-2">
            <div className="space-y-1 min-w-0">
              <div className="flex items-center gap-1.5 flex-wrap">
                <span className="text-xs font-bold text-slate-800 dark:text-slate-100 capitalize">
                  {new Date(viewYear, viewMonth, activeDaySummary.day).toLocaleDateString(
                    lang === 'fr' ? 'fr-FR' : 'en-US',
                    { weekday: 'short', day: 'numeric', month: 'short' }
                  )}
                </span>
                <span className="text-[10px] font-medium text-slate-400">
                  · {activeDaySummary.count} {t.calendarEntriesShort}
                </span>
              </div>

              <div className="flex items-center gap-1.5 flex-wrap">
                <span
                  className={`inline-flex items-center gap-1 text-[10px] font-bold px-2 py-0.5 rounded-lg font-mono ${
                    getScoreBadgeClasses(Math.round(activeDaySummary.avgScore)).pillBg
                  } ${getScoreBadgeClasses(Math.round(activeDaySummary.avgScore)).pillText}`}
                >
                  {t.calendarDayMean}: {activeDaySummary.avgScore}/10
                </span>
                <span className="inline-flex items-center gap-1 text-[10px] font-semibold px-2 py-0.5 rounded-lg bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200 border border-slate-200/70 dark:border-slate-700">
                  <span>{activeDaySummary.emoji}</span>
                  <span>
                    {t.calendarPrimaryMood}: {activeDaySummary.label}
                  </span>
                </span>
              </div>
            </div>

            <button
              type="button"
              onClick={() => setSelectedDateKey(null)}
              className="p-1 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-200/60 dark:hover:bg-slate-800 transition shrink-0"
              aria-label="Close day details"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>

          {/* Individual Entries for the Selected Day */}
          <div className="space-y-1.5 pt-2 border-t border-slate-200/70 dark:border-slate-700/60">
            {activeDaySummary.entries.map((item) => {
              const itemPalette = getScoreBadgeClasses(item.score);
              const tags = [item.place, item.people, item.activity].filter((v) => v.trim().length > 0);
              return (
                <div
                  key={item.id}
                  className="bg-white dark:bg-slate-800/90 p-2 rounded-xl border border-slate-200/60 dark:border-slate-700/50 space-y-1"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-1.5 min-w-0">
                      <span className="text-sm leading-none select-none shrink-0">{item.emoji}</span>
                      <span className="text-[11px] font-bold text-slate-800 dark:text-slate-100 truncate">
                        {item.label}
                      </span>
                      <span
                        className={`text-[10px] font-bold font-mono px-1.5 py-0.5 rounded-md shrink-0 ${itemPalette.pillBg} ${itemPalette.pillText}`}
                      >
                        {item.score}/10
                      </span>
                    </div>
                    <span className="inline-flex items-center gap-1 text-[10px] font-mono text-slate-400 shrink-0">
                      <Clock className="w-2.5 h-2.5" />
                      {item.timeStr}
                    </span>
                  </div>

                  {tags.length > 0 && (
                    <div className="flex flex-wrap gap-1">
                      {tags.map((tag, idx) => (
                        <span
                          key={`${item.id}-tag-${idx}`}
                          className="text-[10px] px-1.5 py-0.5 rounded-md bg-slate-100 dark:bg-slate-900 text-slate-600 dark:text-slate-300"
                        >
                          {tag}
                        </span>
                      ))}
                    </div>
                  )}

                  {item.note.trim().length > 0 && (
                    <p className="text-[10px] text-slate-500 dark:text-slate-400 italic leading-snug">
                      “{item.note}”
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      ) : selectedDateKey && selectedDayNumber !== null ? (
        <div className="p-2.5 rounded-2xl bg-slate-50 dark:bg-slate-900/70 border border-slate-200/70 dark:border-slate-700/60 flex items-center justify-between gap-2">
          <div className="min-w-0">
            <p className="text-[11px] font-bold text-slate-700 dark:text-slate-200 capitalize">
              {new Date(viewYear, viewMonth, selectedDayNumber).toLocaleDateString(
                lang === 'fr' ? 'fr-FR' : 'en-US',
                { weekday: 'short', day: 'numeric', month: 'short' }
              )}
            </p>
            <p className="text-[10px] text-slate-400">{t.calendarNoEntriesDay}</p>
          </div>
          <button
            type="button"
            onClick={() => setSelectedDateKey(null)}
            className="p-1 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 transition shrink-0"
            aria-label="Close day details"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      ) : (
        <p className="text-[10px] text-center text-slate-400">
          {monthSummaryStats.loggedDays === 0 ? t.calendarEmptyMonth : t.calendarTapHint}
        </p>
      )}

      {/* Color Legend */}
      <div className="pt-2 border-t border-slate-100 dark:border-slate-700/60 flex flex-wrap items-center justify-center gap-x-3 gap-y-1 text-[10px] text-slate-500 dark:text-slate-400">
        <span className="inline-flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-emerald-500" />
          <span>8–10</span>
        </span>
        <span className="inline-flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-blue-500" />
          <span>6–7</span>
        </span>
        <span className="inline-flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-amber-500" />
          <span>4–5</span>
        </span>
        <span className="inline-flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-rose-500" />
          <span>1–3</span>
        </span>
      </div>
    </div>
  );
};
