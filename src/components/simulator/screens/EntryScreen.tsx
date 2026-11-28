import React, { useState, useEffect, useMemo } from 'react';
import { Language, MoodEntry, MoodOption, TagOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Calendar, Clock, Check } from 'lucide-react';
import { renderTagIcon } from '../tagIcons';

interface EntryScreenProps {
  lang: Language;
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  onAddEntry: (entry: Omit<MoodEntry, 'id'>) => void;
  onShowToast: (msg: string) => void;
}

function getLocalDateInputValue(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function getLocalTimeInputValue(d: Date): string {
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  return `${hh}:${mm}`;
}

export const EntryScreen: React.FC<EntryScreenProps> = ({
  lang,
  moods,
  places,
  people,
  activities,
  onAddEntry,
  onShowToast,
}) => {
  const t = I18N[lang];
  const [selectedScore, setSelectedScore] = useState<number>(8);
  const [selectedPlace, setSelectedPlace] = useState<string>(places[0]?.label || '');
  const [selectedPeople, setSelectedPeople] = useState<string>(people[0]?.label || '');
  const [selectedActivity, setSelectedActivity] = useState<string>(activities[0]?.label || '');
  const [isCustomDateTime, setIsCustomDateTime] = useState<boolean>(false);
  const [customDate, setCustomDate] = useState<string>(() => getLocalDateInputValue(new Date()));
  const [customTime, setCustomTime] = useState<string>(() => getLocalTimeInputValue(new Date()));
  const [note, setNote] = useState<string>('');

  useEffect(() => {
    if (selectedPlace && !places.some((p) => p.label === selectedPlace)) {
      setSelectedPlace(places[0]?.label || '');
    }
  }, [places, selectedPlace]);

  useEffect(() => {
    if (selectedPeople && !people.some((p) => p.label === selectedPeople)) {
      setSelectedPeople(people[0]?.label || '');
    }
  }, [people, selectedPeople]);

  useEffect(() => {
    if (selectedActivity && !activities.some((a) => a.label === selectedActivity)) {
      setSelectedActivity(activities[0]?.label || '');
    }
  }, [activities, selectedActivity]);

  const currentMoodObj = moods.find((m) => m.score === selectedScore) || {
    emoji: '😊',
    label: '',
    score: selectedScore,
  };

  const handleTogglePastEvent = () => {
    const next = !isCustomDateTime;
    if (next) {
      const now = new Date();
      setCustomDate(getLocalDateInputValue(now));
      setCustomTime(getLocalTimeInputValue(now));
    }
    setIsCustomDateTime(next);
  };

  const handleSave = () => {
    let entryDate = new Date().toISOString();
    if (isCustomDateTime && customDate) {
      const timePart = customTime || '12:00';
      const parsed = new Date(`${customDate}T${timePart}:00`);
      if (!Number.isNaN(parsed.getTime())) {
        entryDate = parsed.toISOString();
      }
    }

    onAddEntry({
      date: entryDate,
      score: selectedScore,
      place: selectedPlace,
      people: selectedPeople,
      activity: selectedActivity,
      note: note.trim(),
    });

    setNote('');
    if (isCustomDateTime) setIsCustomDateTime(false);
    onShowToast(t.toastSaved);
  };

  const sortedMoods = useMemo(
    () => [...moods].sort((a, b) => b.score - a.score),
    [moods]
  );

  return (
    <div className="flex flex-col gap-4 p-4 pb-6 md:grid md:grid-cols-2 md:items-start text-[#1D1B20] dark:text-[#F8FAFC]">
      {/* 1. Mood selector (10 to 1) */}
      <div className="md:col-span-2 bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
        <div className="flex justify-between items-center gap-2 mb-3">
          <h2 className="text-[11px] font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider leading-tight min-w-0">
            {t.sectionMood}
          </h2>
          <span className="shrink-0 max-w-[65%] text-xs font-bold px-3 py-1 rounded-2xl bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] inline-flex flex-wrap items-center justify-end gap-x-1 leading-tight text-right tabular-nums">
            <span className="whitespace-nowrap">
              {selectedScore}/10 {currentMoodObj.emoji}
            </span>
            <span>{currentMoodObj.label}</span>
          </span>
        </div>

        <div className="grid grid-cols-5 sm:grid-cols-5 md:grid-cols-10 gap-2">
          {sortedMoods.map((m) => {
            const isSelected = selectedScore === m.score;
            return (
              <button
                key={m.score}
                type="button"
                onClick={() => setSelectedScore(m.score)}
                aria-pressed={isSelected}
                className={`flex flex-col items-center justify-center min-h-[56px] p-2 rounded-2xl border-2 transition-all active:scale-95 ${
                  isSelected
                    ? 'border-[#6750A4] dark:border-[#A855F7] bg-[#EADDFF]/55 dark:bg-[#581C87]/70 shadow-sm'
                    : 'border-transparent bg-[#F1F5F9] dark:bg-[#0F172A] hover:bg-slate-200/70 dark:hover:bg-slate-700/50'
                }`}
              >
                <span className="text-xl sm:text-2xl select-none">{m.emoji}</span>
                <span className="text-[11px] font-bold text-[#1D1B20] dark:text-slate-200 mt-0.5 tabular-nums">
                  {m.score}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 2. Places Selector */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider mb-2.5">
          {t.sectionPlace}
        </h2>
        <div className="flex flex-wrap gap-2">
          {places.map((place) => {
            const isSelected = selectedPlace === place.label;
            return (
              <button
                key={place.id}
                type="button"
                onClick={() => setSelectedPlace(selectedPlace === place.label ? '' : place.label)}
                aria-pressed={isSelected}
                className={`flex items-center gap-1.5 min-h-[40px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] border-[#6750A4] dark:border-[#A855F7] font-semibold'
                    : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-300 border-[#CAC4D0]/60 dark:border-slate-700 hover:bg-slate-200/60 dark:hover:bg-slate-700/50'
                }`}
              >
                {renderTagIcon(place.icon)}
                <span>{place.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 3. People Selector */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider mb-2.5">
          {t.sectionPeople}
        </h2>
        <div className="flex flex-wrap gap-2">
          {people.map((person) => {
            const isSelected = selectedPeople === person.label;
            return (
              <button
                key={person.id}
                type="button"
                onClick={() => setSelectedPeople(selectedPeople === person.label ? '' : person.label)}
                aria-pressed={isSelected}
                className={`flex items-center gap-1.5 min-h-[40px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-blue-100 dark:bg-blue-900/70 text-blue-900 dark:text-blue-100 border-blue-500 font-semibold'
                    : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-300 border-[#CAC4D0]/60 dark:border-slate-700 hover:bg-slate-200/60 dark:hover:bg-slate-700/50'
                }`}
              >
                {renderTagIcon(person.icon)}
                <span>{person.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 4. Activities Selector */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider mb-2.5">
          {t.sectionActivity}
        </h2>
        <div className="flex flex-wrap gap-2">
          {activities.map((act) => {
            const isSelected = selectedActivity === act.label;
            return (
              <button
                key={act.id}
                type="button"
                onClick={() => setSelectedActivity(selectedActivity === act.label ? '' : act.label)}
                aria-pressed={isSelected}
                className={`flex items-center gap-1.5 min-h-[40px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-emerald-100 dark:bg-emerald-900/70 text-emerald-900 dark:text-emerald-100 border-emerald-500 font-semibold'
                    : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-300 border-[#CAC4D0]/60 dark:border-slate-700 hover:bg-slate-200/60 dark:hover:bg-slate-700/50'
                }`}
              >
                {renderTagIcon(act.icon)}
                <span>{act.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 5. Date & Time */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3">
        <div className="flex justify-between items-center gap-2">
          <h2 className="text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider">
            {t.sectionDateTime}
          </h2>
          <button
            type="button"
            onClick={handleTogglePastEvent}
            aria-pressed={isCustomDateTime}
            className={`text-xs min-h-[36px] px-3 py-1.5 rounded-full font-medium transition flex items-center gap-1.5 ${
              isCustomDateTime
                ? 'bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] font-semibold'
                : 'bg-[#F1F5F9] dark:bg-[#334155] text-[#49454F] dark:text-slate-200 hover:bg-slate-200 dark:hover:bg-slate-600'
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>{isCustomDateTime ? t.pastEvent : t.now}</span>
          </button>
        </div>

        {isCustomDateTime && (
          <div className="pt-1 space-y-2">
            <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8]">
              {t.customDateLabel}
            </p>
            <div className="grid grid-cols-2 gap-2">
              <label className="block">
                <span className="flex items-center gap-1 text-[10px] font-semibold text-[#49454F] dark:text-[#94A3B8] mb-1">
                  <Calendar className="w-3 h-3" />
                  <span>{t.pickDate}</span>
                </span>
                <input
                  type="date"
                  value={customDate}
                  onChange={(e) => setCustomDate(e.target.value)}
                  className="w-full min-h-[40px] px-2.5 py-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] rounded-xl text-xs border border-[#CAC4D0]/70 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-[#6750A4] dark:focus:ring-[#A855F7] font-mono [color-scheme:light] dark:[color-scheme:dark]"
                />
              </label>
              <label className="block">
                <span className="flex items-center gap-1 text-[10px] font-semibold text-[#49454F] dark:text-[#94A3B8] mb-1">
                  <Clock className="w-3 h-3" />
                  <span>{t.pickTime}</span>
                </span>
                <input
                  type="time"
                  value={customTime}
                  onChange={(e) => setCustomTime(e.target.value)}
                  className="w-full min-h-[40px] px-2.5 py-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] rounded-xl text-xs border border-[#CAC4D0]/70 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-[#6750A4] dark:focus:ring-[#A855F7] font-mono [color-scheme:light] dark:[color-scheme:dark]"
                />
              </label>
            </div>
          </div>
        )}
      </div>

      {/* 6. Personal Note */}
      <div className="md:col-span-2 bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60">
        <label
          htmlFor="moodtrack-note-input"
          className="block text-xs font-semibold text-[#49454F] dark:text-[#94A3B8] uppercase tracking-wider mb-2"
        >
          {t.sectionNote}
        </label>
        <textarea
          id="moodtrack-note-input"
          rows={2}
          value={note}
          onChange={(e) => setNote(e.target.value)}
          placeholder={t.notePlaceholder}
          className="w-full p-3 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] placeholder:text-[#49454F]/60 dark:placeholder:text-slate-500 rounded-2xl text-xs border border-[#CAC4D0]/70 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-[#6750A4] dark:focus:ring-[#A855F7] resize-none"
        />
      </div>

      {/* 7. Save Button */}
      <button
        type="button"
        onClick={handleSave}
        className="md:col-span-2 w-full min-h-[52px] bg-[#6750A4] hover:bg-[#584292] dark:bg-[#A855F7] dark:hover:bg-[#9333EA] active:scale-[0.99] text-white font-bold py-3.5 px-6 rounded-full shadow-md flex items-center justify-center gap-2 transition-all"
      >
        <Check className="w-4 h-4" />
        <span>{t.btnSave}</span>
      </button>
    </div>
  );
};
