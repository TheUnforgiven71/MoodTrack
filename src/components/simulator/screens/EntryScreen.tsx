import React, { useState, useEffect } from 'react';
import { Language, HtmlMoodEntry, MoodOption, TagOption } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Clock, Check } from 'lucide-react';
import { renderTagIcon } from '../tagIcons';

interface EntryScreenProps {
  lang: Language;
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  onAddEntry: (entry: Omit<HtmlMoodEntry, 'id'>) => void;
  onShowToast: (msg: string) => void;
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
  const [customDateTime, setCustomDateTime] = useState<string>(
    new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16)
  );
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

  const handleSave = () => {
    let entryDate = new Date().toISOString();
    if (isCustomDateTime && customDateTime) {
      entryDate = new Date(customDateTime).toISOString();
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

  const sortedMoods = [...moods].sort((a, b) => b.score - a.score);

  return (
    <div className="flex flex-col gap-4 p-4 pb-24 text-slate-800 dark:text-slate-100">
      {/* 1. Mood selector (10 to 1) */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
        <div className="flex justify-between items-center gap-2 mb-3">
          <h2 className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider leading-tight min-w-0">
            {t.sectionMood}
          </h2>
          <span className="shrink-0 max-w-[62%] text-[11px] font-bold px-2.5 py-1 rounded-2xl bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-300 inline-flex flex-wrap items-center justify-end gap-x-1 leading-tight text-right">
            <span className="whitespace-nowrap">{selectedScore}/10 {currentMoodObj.emoji}</span>
            <span>{currentMoodObj.label}</span>
          </span>
        </div>

        <div className="grid grid-cols-5 gap-2">
          {sortedMoods.map((m) => {
            const isSelected = selectedScore === m.score;
            return (
              <button
                key={m.score}
                type="button"
                onClick={() => setSelectedScore(m.score)}
                className={`flex flex-col items-center justify-center p-2 rounded-2xl border-2 transition-all active:scale-95 ${
                  isSelected
                    ? 'border-purple-600 bg-purple-50 dark:bg-purple-900/50 scale-105 shadow-sm'
                    : 'border-transparent bg-slate-50 dark:bg-slate-900 hover:bg-slate-100 dark:hover:bg-slate-700/50'
                }`}
              >
                <span className="text-xl sm:text-2xl select-none">{m.emoji}</span>
                <span className="text-[10px] font-bold text-slate-700 dark:text-slate-300 mt-0.5">
                  {m.score}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 2. Places Selector */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider mb-2.5">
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
                className={`flex items-center space-x-1.5 px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-purple-100 dark:bg-purple-900/70 text-purple-800 dark:text-purple-200 border-purple-500 font-semibold'
                    : 'bg-slate-50 dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-700/50'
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
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider mb-2.5">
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
                className={`flex items-center space-x-1.5 px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-blue-100 dark:bg-blue-900/70 text-blue-800 dark:text-blue-200 border-blue-500 font-semibold'
                    : 'bg-slate-50 dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-700/50'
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
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
        <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider mb-2.5">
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
                className={`flex items-center space-x-1.5 px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                  isSelected
                    ? 'bg-emerald-100 dark:bg-emerald-900/70 text-emerald-800 dark:text-emerald-200 border-emerald-500 font-semibold'
                    : 'bg-slate-50 dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-700/50'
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
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-2">
        <div className="flex justify-between items-center">
          <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
            {t.sectionDateTime}
          </h2>
          <button
            type="button"
            onClick={() => setIsCustomDateTime(!isCustomDateTime)}
            className="text-xs px-2.5 py-1 rounded-full bg-slate-100 dark:bg-slate-700 text-slate-700 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-600 font-medium transition flex items-center gap-1"
          >
            <Clock className="w-3 h-3" />
            <span>{isCustomDateTime ? t.pastEvent : t.now}</span>
          </button>
        </div>

        {isCustomDateTime && (
          <div className="pt-1">
            <label className="block text-[10px] text-slate-500 dark:text-slate-400 mb-1">
              {t.customDateLabel}
            </label>
            <input
              type="datetime-local"
              value={customDateTime}
              onChange={(e) => setCustomDateTime(e.target.value)}
              className="w-full p-2 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 rounded-xl text-xs border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-purple-500 font-mono"
            />
          </div>
        )}
      </div>

      {/* 6. Personal Note */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60">
        <label className="block text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider mb-2">
          {t.sectionNote}
        </label>
        <textarea
          rows={2}
          value={note}
          onChange={(e) => setNote(e.target.value)}
          placeholder="..."
          className="w-full p-2.5 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 rounded-xl text-xs border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-purple-500 resize-none"
        />
      </div>

      {/* 7. Save Button */}
      <button
        onClick={handleSave}
        className="w-full bg-purple-700 hover:bg-purple-800 active:scale-[0.98] text-white font-bold py-3.5 px-6 rounded-full shadow-lg flex items-center justify-center space-x-2 transition-all"
      >
        <Check className="w-4 h-4" />
        <span>{t.btnSave}</span>
      </button>
    </div>
  );
};
