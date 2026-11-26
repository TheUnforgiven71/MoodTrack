import React, { useState } from 'react';
import { Language, LanguagePreference, ThemeMode, HtmlMoodEntry, MoodOption, TagOption, NotificationSettings, AppMetadataConfig } from '../../../types';
import { I18N } from '../../../data/initialData';
import { Bell, Clock, FileCode, FileSpreadsheet, Upload, Trash2, Plus, Code2, Globe, Moon, Sun, Github, ShieldAlert, Info, ExternalLink } from 'lucide-react';
import { renderTagIcon } from '../tagIcons';

interface SettingsScreenProps {
  lang: Language;
  langPref: LanguagePreference;
  onSetLangPref: (langPref: LanguagePreference) => void;
  themeMode: ThemeMode;
  resolvedDark: boolean;
  onSetThemeMode: (theme: ThemeMode) => void;
  appConfig: AppMetadataConfig;
  entries: HtmlMoodEntry[];
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  notificationSettings: NotificationSettings;
  onUpdateNotifications: (settings: NotificationSettings) => void;
  onTriggerTestNotification: () => void;
  onTriggerTestStreakNotification: () => void;
  onTriggerTestWeeklyBackupNotification: () => void;
  onOpenPrivacyPolicy: () => void;
  onImportData: (data: { entries?: HtmlMoodEntry[]; moods?: MoodOption[]; places?: TagOption[]; people?: TagOption[]; activities?: TagOption[] }) => void;
  onResetAll: () => void;
  onShowToast: (msg: string) => void;
  onViewCode: (filePath?: string) => void;
  onAddCustomMood: (mood: MoodOption) => void;
  onRemoveCustomMood: (index: number) => void;
  onAddCustomTag: (type: 'places' | 'people' | 'activities', label: string) => void;
  onRemoveCustomTag: (type: 'places' | 'people' | 'activities', index: number) => void;
}

export const SettingsScreen: React.FC<SettingsScreenProps> = ({
  lang,
  langPref,
  onSetLangPref,
  themeMode,
  resolvedDark,
  onSetThemeMode,
  appConfig,
  entries,
  moods,
  places,
  people,
  activities,
  notificationSettings,
  onUpdateNotifications,
  onTriggerTestNotification,
  onTriggerTestStreakNotification,
  onTriggerTestWeeklyBackupNotification,
  onOpenPrivacyPolicy,
  onImportData,
  onResetAll,
  onShowToast,
  onViewCode,
  onAddCustomMood,
  onRemoveCustomMood,
  onAddCustomTag,
  onRemoveCustomTag,
}) => {
  const t = I18N[lang];
  const [newReminderTime, setNewReminderTime] = useState<string>('12:00');
  const [showResetModal, setShowResetModal] = useState<boolean>(false);

  // New custom options state
  const [newMoodEmoji, setNewMoodEmoji] = useState<string>('🤩');
  const [newMoodLabel, setNewMoodLabel] = useState<string>('');
  const [newMoodScore, setNewMoodScore] = useState<number>(10);

  const [newPlaceLabel, setNewPlaceLabel] = useState<string>('');
  const [newPeopleLabel, setNewPeopleLabel] = useState<string>('');
  const [newActivityLabel, setNewActivityLabel] = useState<string>('');

  // 1. Export JSON
  const handleExportJson = () => {
    if (entries.length === 0) {
      onShowToast(lang === 'fr' ? 'Aucune donnée à exporter' : 'No data to export');
      return;
    }
    const data = {
      version: appConfig.versionName,
      exportDate: new Date().toISOString(),
      entries,
      moods,
      places,
      people,
      activities,
      reminderTimes: notificationSettings.times,
    };
    const jsonStr = JSON.stringify(data, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `moodtrack_complete_backup_${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
    onShowToast(lang === 'fr' ? 'Sauvegarde complète enregistrée !' : 'Complete backup saved!');
  };

  // 2. Export CSV
  const handleExportCsv = () => {
    if (entries.length === 0) {
      onShowToast(lang === 'fr' ? 'Aucune donnée à exporter' : 'No data to export');
      return;
    }
    const csvEscape = (v: string) => `"${v.replace(/"/g, '""')}"`;
    const rows = [['id', 'date', 'score', 'place', 'people', 'activity', 'note']];
    entries.forEach((e) =>
      rows.push([
        String(e.id),
        csvEscape(e.date),
        String(e.score),
        csvEscape(e.place || ''),
        csvEscape(e.people || ''),
        csvEscape(e.activity || ''),
        csvEscape(e.note || ''),
      ])
    );
    const csvContent = rows.map((r) => r.join(',')).join('\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `moodtrack_history_backup_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    onShowToast(lang === 'fr' ? 'Sauvegarde historique (CSV) enregistrée !' : 'History backup (CSV) saved!');
  };

  // 3. Import JSON or CSV
  const handleFileImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      try {
        const text = event.target?.result as string;
        if (file.name.endsWith('.json')) {
          const parsed = JSON.parse(text);
          if (Array.isArray(parsed.entries)) {
            onImportData({
              entries: parsed.entries,
              moods: parsed.moods,
              places: parsed.places,
              people: parsed.people,
              activities: parsed.activities,
            });
            onShowToast(lang === 'fr' ? 'Fichier JSON restauré avec succès !' : 'JSON file restored successfully!');
          } else if (Array.isArray(parsed)) {
            onImportData({ entries: parsed });
            onShowToast(lang === 'fr' ? 'Entrées restaurées !' : 'Entries restored!');
          }
        } else if (file.name.endsWith('.csv')) {
          const parseCsvLine = (line: string): string[] => {
            const result: string[] = [];
            let current = '';
            let inQuotes = false;
            for (let idx = 0; idx < line.length; idx++) {
              const ch = line[idx];
              if (ch === '"') {
                if (inQuotes && line[idx + 1] === '"') {
                  current += '"';
                  idx++;
                } else {
                  inQuotes = !inQuotes;
                }
              } else if (ch === ',' && !inQuotes) {
                result.push(current.trim());
                current = '';
              } else {
                current += ch;
              }
            }
            result.push(current.trim());
            return result;
          };

          const lines = text.split(/\r?\n/).filter((l) => l.trim().length > 0);
          const newEntries: HtmlMoodEntry[] = [];
          // Skip header
          for (let i = 1; i < lines.length; i++) {
            const parts = parseCsvLine(lines[i]);
            if (parts.length >= 3) {
              newEntries.push({
                id: Number(parts[0]) || Date.now() + i,
                date: parts[1] || new Date().toISOString(),
                score: Math.min(10, Math.max(1, Number(parts[2]) || 7)),
                place: parts[3] || '',
                people: parts[4] || '',
                activity: parts[5] || '',
                note: parts[6] || '',
              });
            }
          }
          onImportData({ entries: newEntries });
          onShowToast(lang === 'fr' ? 'Fichier CSV importé !' : 'CSV imported successfully!');
        }
      } catch (err) {
        onShowToast(lang === 'fr' ? 'Erreur de format de fichier' : 'File format error');
      }
    };
    reader.readAsText(file, 'UTF-8');
    e.target.value = '';
  };

  const handleAddReminder = () => {
    if (!newReminderTime) return;
    if (!notificationSettings.times.includes(newReminderTime)) {
      onUpdateNotifications({
        ...notificationSettings,
        times: [...notificationSettings.times, newReminderTime].sort(),
      });
      onShowToast(lang === 'fr' ? 'Horaire ajouté' : 'Reminder time added');
    }
  };

  const handleRemoveReminder = (idx: number) => {
    const updated = [...notificationSettings.times];
    updated.splice(idx, 1);
    onUpdateNotifications({
      ...notificationSettings,
      times: updated,
    });
  };

  return (
    <div className="flex flex-col gap-4 p-4 pb-28 text-slate-800 dark:text-slate-100">
      {/* 0. Language & Theme Selectors (Automatic Android System by default) */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 shrink-0">
          <Globe className="w-4 h-4 text-purple-600 dark:text-purple-400" />
          <span className="text-xs font-semibold text-slate-700 dark:text-slate-300">
            {t.languageLabel}
          </span>
        </div>
        <div className="flex bg-slate-100 dark:bg-slate-900 p-1 rounded-xl text-[11px] font-medium border border-slate-200/60 dark:border-slate-700/60">
          <button
            onClick={() => onSetLangPref('system')}
            className={`px-2 py-1 rounded-lg transition-all ${
              langPref === 'system'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.systemAuto}
          </button>
          <button
            onClick={() => onSetLangPref('fr')}
            className={`px-2 py-1 rounded-lg transition-all ${
              langPref === 'fr'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            FR 🇫🇷
          </button>
          <button
            onClick={() => onSetLangPref('en')}
            className={`px-2 py-1 rounded-lg transition-all ${
              langPref === 'en'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            EN 🇬🇧
          </button>
        </div>
      </div>

      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 shrink-0">
          {resolvedDark ? (
            <Moon className="w-4 h-4 text-purple-400" />
          ) : (
            <Sun className="w-4 h-4 text-amber-500" />
          )}
          <span className="text-xs font-semibold text-slate-700 dark:text-slate-300">
            {t.themeLabel}
          </span>
        </div>
        <div className="flex bg-slate-100 dark:bg-slate-900 p-1 rounded-xl text-[11px] font-medium border border-slate-200/60 dark:border-slate-700/60">
          <button
            onClick={() => onSetThemeMode('system')}
            className={`px-2 py-1 rounded-lg transition-all ${
              themeMode === 'system'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.systemAuto}
          </button>
          <button
            onClick={() => onSetThemeMode('light')}
            className={`px-2 py-1 rounded-lg transition-all ${
              themeMode === 'light'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.themeLight}
          </button>
          <button
            onClick={() => onSetThemeMode('dark')}
            className={`px-2 py-1 rounded-lg transition-all ${
              themeMode === 'dark'
                ? 'bg-purple-700 text-white font-semibold shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.themeDark}
          </button>
        </div>
      </div>

      {/* 1. Reminders & Notifications */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
          {t.remindersTitle}
        </h2>

        <div className="flex items-center justify-between gap-2">
          <div className="flex-1">
            <p className="text-xs font-semibold text-slate-700 dark:text-slate-200">
              {t.dailyRemindersToggle}
            </p>
            <p className="text-[10px] text-slate-400 leading-snug">
              {t.remindersSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.enabled}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                enabled: !notificationSettings.enabled,
              })
            }
            className={`w-11 h-6 rounded-full transition-colors p-0.5 shrink-0 flex items-center ${
              notificationSettings.enabled
                ? 'bg-purple-600 justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Programmed Daily Reminders directly under the Reminders toggle */}
        <div className={`space-y-2.5 pt-2 border-t border-slate-100 dark:border-slate-700/60 ${!notificationSettings.enabled ? 'opacity-50' : ''}`}>
          <div className="space-y-1.5">
            <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300">
              {t.activeReminders}
            </label>
            <div className="flex flex-wrap gap-2">
              {notificationSettings.times.map((time, idx) => (
                <span
                  key={time}
                  className="bg-purple-50 dark:bg-purple-950/50 text-purple-700 dark:text-purple-300 text-xs px-2.5 py-1 rounded-xl border border-purple-200 dark:border-purple-800 flex items-center space-x-2 font-mono"
                >
                  <Clock className="w-3 h-3" />
                  <span>{time}</span>
                  <button
                    onClick={() => handleRemoveReminder(idx)}
                    className="text-purple-400 hover:text-rose-500 ml-1 transition"
                  >
                    ✕
                  </button>
                </span>
              ))}
            </div>
          </div>

          <div className="flex items-center gap-2">
            <input
              type="time"
              value={newReminderTime}
              onChange={(e) => setNewReminderTime(e.target.value)}
              className="flex-1 p-2 bg-slate-50 dark:bg-slate-900 dark:text-slate-100 border border-slate-200 dark:border-slate-700 rounded-xl text-xs font-mono focus:outline-none"
            />
            <button
              onClick={handleAddReminder}
              className="px-3 py-2 bg-purple-600 hover:bg-purple-700 text-white rounded-xl text-xs font-medium transition flex items-center space-x-1"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>{t.addReminder}</span>
            </button>
          </div>
        </div>

        {/* Streak-risk 18h Toggle */}
        <div className="pt-2.5 border-t border-slate-100 dark:border-slate-700/60 flex items-center justify-between gap-2">
          <div className={`flex-1 ${!notificationSettings.enabled ? 'opacity-50' : ''}`}>
            <p className="text-xs font-semibold text-slate-700 dark:text-slate-200">
              {t.streakAlertToggle}
            </p>
            <p className="text-[10px] text-slate-400 leading-snug">
              {t.streakAlertSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.streakAlerts}
            disabled={!notificationSettings.enabled}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                streakAlerts: !notificationSettings.streakAlerts,
              })
            }
            className={`w-11 h-6 rounded-full transition-colors p-0.5 shrink-0 flex items-center disabled:opacity-40 ${
              notificationSettings.streakAlerts
                ? 'bg-purple-600 justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Weekly Offline Backup Reminder (7d) Toggle */}
        <div className="pt-2.5 border-t border-slate-100 dark:border-slate-700/60 flex items-center justify-between gap-2">
          <div className={`flex-1 ${!notificationSettings.enabled ? 'opacity-50' : ''}`}>
            <p className="text-xs font-semibold text-slate-700 dark:text-slate-200">
              {t.weeklyBackupToggle}
            </p>
            <p className="text-[10px] text-slate-400 leading-snug">
              {t.weeklyBackupSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.weeklyBackupAlerts}
            disabled={!notificationSettings.enabled}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                weeklyBackupAlerts: !notificationSettings.weeklyBackupAlerts,
              })
            }
            className={`w-11 h-6 rounded-full transition-colors p-0.5 shrink-0 flex items-center disabled:opacity-40 ${
              notificationSettings.weeklyBackupAlerts
                ? 'bg-purple-600 justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Trigger Test Heads-up Notifications */}
        <div className="grid grid-cols-1 gap-1.5 pt-1">
          <button
            onClick={onTriggerTestNotification}
            className="w-full py-2.5 px-3 bg-amber-500 hover:bg-amber-600 text-white rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 shadow-sm active:scale-[0.99] transition-all"
          >
            <Bell className="w-3.5 h-3.5" />
            <span>{t.testNotifBtn}</span>
          </button>
          <button
            onClick={onTriggerTestStreakNotification}
            className="w-full py-2 px-3 bg-slate-100 dark:bg-slate-900 hover:bg-slate-200 dark:hover:bg-slate-700 text-amber-600 dark:text-amber-300 border border-amber-200 dark:border-amber-800/60 rounded-xl text-[11px] font-semibold flex items-center justify-center gap-1.5 active:scale-[0.99] transition-all"
          >
            <Bell className="w-3 h-3" />
            <span>{t.testStreakNotifBtn}</span>
          </button>
          <button
            onClick={onTriggerTestWeeklyBackupNotification}
            className="w-full py-2 px-3 bg-slate-100 dark:bg-slate-900 hover:bg-slate-200 dark:hover:bg-slate-700 text-purple-600 dark:text-purple-300 border border-purple-200 dark:border-purple-800/60 rounded-xl text-[11px] font-semibold flex items-center justify-center gap-1.5 active:scale-[0.99] transition-all"
          >
            <Bell className="w-3 h-3" />
            <span>{t.testWeeklyBackupBtn}</span>
          </button>
        </div>
      </div>

      {/* 2. Data Management (Backup & Restore) */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <div>
          <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
            {t.dataManagement}
          </h2>
          <p className="text-[11px] text-slate-400">{t.dataSubtitle}</p>
        </div>

        {/* Export Buttons */}
        <div className="grid grid-cols-1 gap-2">
          <button
            onClick={handleExportJson}
            className="flex items-center justify-center space-x-2 p-2.5 bg-purple-50 dark:bg-purple-950/40 border border-purple-200 dark:border-purple-800 rounded-2xl text-purple-700 dark:text-purple-300 text-xs font-semibold transition active:scale-95 text-center"
          >
            <FileCode className="w-4 h-4 shrink-0" />
            <span>{t.exportJson}</span>
          </button>
          <button
            onClick={handleExportCsv}
            className="flex items-center justify-center space-x-2 p-2.5 bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 rounded-2xl text-emerald-700 dark:text-emerald-300 text-xs font-semibold transition active:scale-95 text-center"
          >
            <FileSpreadsheet className="w-4 h-4 shrink-0" />
            <span>{t.exportCsv}</span>
          </button>
        </div>

        {/* Import File Input */}
        <div className="pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">
            {t.importLabel}
          </label>
          <label className="w-full py-2.5 px-4 bg-slate-100 dark:bg-slate-900 text-slate-700 dark:text-slate-200 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-medium flex items-center justify-center space-x-2 transition cursor-pointer active:scale-95">
            <Upload className="w-4 h-4 text-purple-600 dark:text-purple-400" />
            <span>{t.chooseFile}</span>
            <input
              type="file"
              accept=".json,.csv"
              onChange={handleFileImport}
              className="hidden"
            />
          </label>
        </div>

        {/* Reset App */}
        <div className="pt-2 border-t border-slate-100 dark:border-slate-700/60">
          <button
            onClick={() => setShowResetModal(true)}
            className="w-full py-2.5 px-4 bg-rose-50 dark:bg-rose-950/30 text-rose-600 dark:text-rose-400 hover:bg-rose-100 dark:hover:bg-rose-900/50 rounded-2xl border border-rose-200 dark:border-rose-900/60 text-xs font-bold flex items-center justify-center space-x-2 transition active:scale-95"
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>{t.btnResetApp}</span>
          </button>
        </div>
      </div>

      {/* 3. Custom Choices */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
        <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
          {t.customChoices}
        </h2>

        {/* Custom Moods */}
        <div className="space-y-1.5 pb-2 border-b border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.customMoods}
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {moods.map((m, idx) => (
              <span
                key={`${m.score}-${m.label}`}
                className="bg-slate-100 dark:bg-slate-900 text-slate-800 dark:text-slate-200 text-[11px] px-2 py-0.5 rounded-lg flex items-center gap-1 border border-slate-200 dark:border-slate-700"
              >
                <span>{m.emoji} {m.label} ({m.score}/10)</span>
                {moods.length > 3 && (
                  <button
                    onClick={() => onRemoveCustomMood(idx)}
                    className="text-slate-400 hover:text-rose-500"
                  >
                    ✕
                  </button>
                )}
              </span>
            ))}
          </div>

          <div className="flex items-center gap-1.5 pt-1">
            <input
              type="text"
              value={newMoodEmoji}
              onChange={(e) => setNewMoodEmoji(e.target.value)}
              placeholder="🤩"
              className="w-12 p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs text-center"
            />
            <input
              type="text"
              value={newMoodLabel}
              onChange={(e) => setNewMoodLabel(e.target.value)}
              placeholder="Nom / Name"
              className="flex-1 p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs"
            />
            <select
              value={newMoodScore}
              onChange={(e) => setNewMoodScore(Number(e.target.value))}
              className="p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs font-mono"
            >
              {[10, 9, 8, 7, 6, 5, 4, 3, 2, 1].map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
            <button
              onClick={() => {
                if (newMoodLabel.trim()) {
                  onAddCustomMood({
                    score: newMoodScore,
                    emoji: newMoodEmoji.trim() || '😊',
                    label: newMoodLabel.trim(),
                  });
                  setNewMoodLabel('');
                  onShowToast(lang === 'fr' ? 'Humeur personnalisée ajoutée' : 'Custom mood added');
                }
              }}
              className="p-1.5 bg-slate-800 dark:bg-slate-700 text-white rounded-lg text-xs"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {/* Custom Places */}
        <div className="space-y-1.5 pb-2 border-b border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.customPlaces}
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {places.map((p, idx) => (
              <span
                key={p.id}
                className="bg-slate-100 dark:bg-slate-900 text-slate-800 dark:text-slate-200 text-[11px] px-2 py-0.5 rounded-lg flex items-center gap-1 border border-slate-200 dark:border-slate-700"
              >
                {renderTagIcon(p.icon, 'w-3 h-3 text-purple-500')}
                <span>{p.label}</span>
                {places.length > 2 && (
                  <button
                    onClick={() => onRemoveCustomTag('places', idx)}
                    className="text-slate-400 hover:text-rose-500"
                  >
                    ✕
                  </button>
                )}
              </span>
            ))}
          </div>
          <div className="flex items-center gap-1.5 pt-1">
            <input
              type="text"
              value={newPlaceLabel}
              onChange={(e) => setNewPlaceLabel(e.target.value)}
              placeholder="Lieu / Place"
              className="flex-1 p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs"
            />
            <button
              onClick={() => {
                if (newPlaceLabel.trim()) {
                  onAddCustomTag('places', newPlaceLabel.trim());
                  setNewPlaceLabel('');
                  onShowToast(lang === 'fr' ? 'Lieu ajouté' : 'Place added');
                }
              }}
              className="px-2.5 py-1.5 bg-slate-800 dark:bg-slate-700 text-white rounded-lg text-xs"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {/* Custom People */}
        <div className="space-y-1.5 pb-2 border-b border-slate-100 dark:border-slate-700/60">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.customPeople}
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {people.map((p, idx) => (
              <span
                key={p.id}
                className="bg-slate-100 dark:bg-slate-900 text-slate-800 dark:text-slate-200 text-[11px] px-2 py-0.5 rounded-lg flex items-center gap-1 border border-slate-200 dark:border-slate-700"
              >
                {renderTagIcon(p.icon, 'w-3 h-3 text-blue-500')}
                <span>{p.label}</span>
                {people.length > 2 && (
                  <button
                    onClick={() => onRemoveCustomTag('people', idx)}
                    className="text-slate-400 hover:text-rose-500"
                  >
                    ✕
                  </button>
                )}
              </span>
            ))}
          </div>
          <div className="flex items-center gap-1.5 pt-1">
            <input
              type="text"
              value={newPeopleLabel}
              onChange={(e) => setNewPeopleLabel(e.target.value)}
              placeholder="Nom / With"
              className="flex-1 p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs"
            />
            <button
              onClick={() => {
                if (newPeopleLabel.trim()) {
                  onAddCustomTag('people', newPeopleLabel.trim());
                  setNewPeopleLabel('');
                  onShowToast(lang === 'fr' ? 'Accompagnant ajouté' : 'Companion added');
                }
              }}
              className="px-2.5 py-1.5 bg-slate-800 dark:bg-slate-700 text-white rounded-lg text-xs"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {/* Custom Activities */}
        <div className="space-y-1.5">
          <h3 className="text-xs font-bold text-slate-700 dark:text-slate-300">
            {t.customActivities}
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {activities.map((a, idx) => (
              <span
                key={a.id}
                className="bg-slate-100 dark:bg-slate-900 text-slate-800 dark:text-slate-200 text-[11px] px-2 py-0.5 rounded-lg flex items-center gap-1 border border-slate-200 dark:border-slate-700"
              >
                {renderTagIcon(a.icon, 'w-3 h-3 text-emerald-500')}
                <span>{a.label}</span>
                {activities.length > 2 && (
                  <button
                    onClick={() => onRemoveCustomTag('activities', idx)}
                    className="text-slate-400 hover:text-rose-500"
                  >
                    ✕
                  </button>
                )}
              </span>
            ))}
          </div>
          <div className="flex items-center gap-1.5 pt-1">
            <input
              type="text"
              value={newActivityLabel}
              onChange={(e) => setNewActivityLabel(e.target.value)}
              placeholder="Activité / Activity"
              className="flex-1 p-1.5 bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-xs"
            />
            <button
              onClick={() => {
                if (newActivityLabel.trim()) {
                  onAddCustomTag('activities', newActivityLabel.trim());
                  setNewActivityLabel('');
                  onShowToast(lang === 'fr' ? 'Activité ajoutée' : 'Activity added');
                }
              }}
              className="px-2.5 py-1.5 bg-slate-800 dark:bg-slate-700 text-white rounded-lg text-xs"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* 4. Credits & Dynamic Version (BuildConfig.VERSION_NAME) */}
      <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-2.5 text-center">
        <div className="flex flex-col items-center justify-center space-y-1">
          <img
            src="/android-res/drawable/app_icon.png"
            alt="MoodTrack"
            className="w-14 h-14 rounded-full object-cover shadow-md mb-1 select-none"
          />
          <h2 className="text-base font-bold text-slate-800 dark:text-slate-100">
            MoodTrack
          </h2>

          <span className="text-xs font-mono px-3 py-0.5 rounded-full bg-purple-100 dark:bg-purple-900/60 text-purple-700 dark:text-purple-300 font-bold">
            v{appConfig.versionName}
          </span>

          <p className="text-[11px] text-slate-500 dark:text-slate-400 font-medium pt-0.5">
            Vibecoded using Gemini - TheUnforgiven71
          </p>
        </div>

        {/* Bundled Font Credits */}
        <div className="pt-2.5 border-t border-slate-100 dark:border-slate-700/60 text-left space-y-1.5">
          <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400 text-center">
            {t.fontCreditsTitle}
          </p>
          <div className="flex items-center justify-between text-[11px] bg-slate-50 dark:bg-slate-900/70 px-3 py-2 rounded-xl border border-slate-200/60 dark:border-slate-700/50">
            <div>
              <span className="font-semibold text-slate-700 dark:text-slate-200">Plus Jakarta Sans</span>
              <span className="text-slate-400"> · Tokotype</span>
            </div>
            <a
              href="https://fonts.google.com/specimen/Plus+Jakarta+Sans"
              target="_blank"
              rel="noopener noreferrer"
              className="text-purple-600 dark:text-purple-400 font-medium inline-flex items-center gap-1 hover:underline"
            >
              <span>Font</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
          <div className="flex items-center justify-between text-[11px] bg-slate-50 dark:bg-slate-900/70 px-3 py-2 rounded-xl border border-slate-200/60 dark:border-slate-700/50">
            <div>
              <span className="font-semibold font-mono text-slate-700 dark:text-slate-200">JetBrains Mono</span>
              <span className="text-slate-400"> · JetBrains</span>
            </div>
            <a
              href="https://www.jetbrains.com/lp/mono/"
              target="_blank"
              rel="noopener noreferrer"
              className="text-purple-600 dark:text-purple-400 font-medium inline-flex items-center gap-1 hover:underline"
            >
              <span>Font</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>

        <div className="pt-2 flex flex-col gap-2">
          <button
            onClick={onOpenPrivacyPolicy}
            className="w-full py-2 px-3 bg-emerald-50 dark:bg-emerald-950/40 hover:bg-emerald-100 dark:hover:bg-emerald-900/50 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800/70 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition active:scale-95"
          >
            <Info className="w-3.5 h-3.5" />
            <span>{t.privacyPolicyBtn}</span>
          </button>

          <button
            onClick={() =>
              onViewCode('app/src/main/java/com/moodtrack/app/ui/screens/SettingsScreen.kt')
            }
            className="w-full py-2 px-3 bg-purple-50 dark:bg-purple-950/40 text-purple-700 dark:text-purple-300 border border-purple-200 dark:border-purple-800 rounded-xl text-xs font-medium flex items-center justify-center gap-1.5 transition-colors"
          >
            <Code2 className="w-3.5 h-3.5" />
            <span>{lang === 'fr' ? 'Voir le code Kotlin de versioning' : 'View Kotlin Versioning Code'}</span>
          </button>

          <a
            href="https://github.com/TheUnforgiven71/MoodTrack"
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center justify-center space-x-2 px-4 py-2 bg-slate-900 dark:bg-slate-700 hover:bg-slate-800 text-white rounded-xl text-xs font-semibold shadow-sm transition active:scale-95"
          >
            <Github className="w-3.5 h-3.5" />
            <span>{t.githubLink}</span>
          </a>
        </div>
      </div>

      {/* Reset Confirmation Modal */}
      {showResetModal && (
        <div className="fixed inset-0 bg-slate-950/70 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white dark:bg-slate-800 p-5 rounded-3xl shadow-2xl max-w-xs w-full space-y-3 border border-slate-100 dark:border-slate-700/80 text-center">
            <div className="w-10 h-10 bg-rose-100 dark:bg-rose-950/60 text-rose-600 dark:text-rose-400 rounded-2xl flex items-center justify-center mx-auto text-lg">
              <ShieldAlert className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-sm font-bold text-slate-800 dark:text-slate-100">
                {t.resetModalTitle}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                {t.resetModalBody}
              </p>
            </div>
            <div className="flex gap-2 pt-1">
              <button
                onClick={() => setShowResetModal(false)}
                className="flex-1 py-2 bg-slate-100 dark:bg-slate-700 text-slate-700 dark:text-slate-200 font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                {t.btnCancel}
              </button>
              <button
                onClick={() => {
                  setShowResetModal(false);
                  onResetAll();
                }}
                className="flex-1 py-2 bg-rose-600 hover:bg-rose-700 text-white font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                {t.btnConfirmReset}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
