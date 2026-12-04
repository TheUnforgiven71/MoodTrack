import React, { useState } from 'react';
import {
  Language,
  LanguagePreference,
  ThemeMode,
  MoodEntry,
  MoodOption,
  TagOption,
  NotificationSettings,
  AutoBackupSettings,
  AppMetadataConfig,
} from '../../../types';
import { I18N } from '../../../data/initialData';
import {
  Bell,
  Clock,
  FileCode,
  FileSpreadsheet,
  FolderOpen,
  Save,
  Upload,
  Trash2,
  Plus,
  Code2,
  Github,
  ShieldAlert,
  Info,
  Wrench,
  Compass,
  ArrowUpCircle,
  ExternalLink,
  WifiOff,
} from 'lucide-react';
import { renderTagIcon } from '../tagIcons';

interface SettingsScreenProps {
  lang: Language;
  langPref: LanguagePreference;
  onSetLangPref: (langPref: LanguagePreference) => void;
  themeMode: ThemeMode;
  resolvedDark: boolean;
  onSetThemeMode: (theme: ThemeMode) => void;
  appConfig: AppMetadataConfig;
  entries: MoodEntry[];
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  notificationSettings: NotificationSettings;
  autoBackup: AutoBackupSettings;
  onUpdateNotifications: (settings: NotificationSettings) => void;
  onToggleAutoBackup: (enabled: boolean) => boolean;
  onRunAutoBackupNow: () => boolean;
  onTriggerTestNotification: () => void;
  onTriggerTestStreakNotification: () => void;
  onTriggerTestWeeklyBackupNotification: () => void;
  onOpenPrivacyPolicy: () => void;
  onReplayTutorial?: () => void;
  onImportData: (data: {
    entries?: MoodEntry[];
    moods?: MoodOption[];
    places?: TagOption[];
    people?: TagOption[];
    activities?: TagOption[];
    reminderTimes?: string[];
  }) => void;
  onResetAll: () => void;
  onShowToast: (msg: string) => void;
  onViewCode: (filePath?: string) => void;
  onOpenSetup?: () => void;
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
  onSetThemeMode,
  appConfig,
  entries,
  moods,
  places,
  people,
  activities,
  notificationSettings,
  autoBackup,
  onUpdateNotifications,
  onToggleAutoBackup,
  onRunAutoBackupNow,
  onTriggerTestNotification,
  onTriggerTestStreakNotification,
  onTriggerTestWeeklyBackupNotification,
  onOpenPrivacyPolicy,
  onReplayTutorial,
  onImportData,
  onResetAll,
  onShowToast,
  onViewCode,
  onOpenSetup,
  onAddCustomMood,
  onRemoveCustomMood,
  onAddCustomTag,
  onRemoveCustomTag,
}) => {
  const t = I18N[lang];
  const [newReminderTime, setNewReminderTime] = useState<string>('12:00');
  const [showResetModal, setShowResetModal] = useState<boolean>(false);
  const [showUpdateModal, setShowUpdateModal] = useState<boolean>(false);

  const [newMoodEmoji, setNewMoodEmoji] = useState<string>('🤩');
  const [newMoodLabel, setNewMoodLabel] = useState<string>('');
  const [newMoodScore, setNewMoodScore] = useState<number>(10);

  const [newPlaceLabel, setNewPlaceLabel] = useState<string>('');
  const [newPeopleLabel, setNewPeopleLabel] = useState<string>('');
  const [newActivityLabel, setNewActivityLabel] = useState<string>('');

  const handleExportJson = () => {
    if (entries.length === 0) {
      onShowToast(t.noData);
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
    onShowToast(t.toastExported);
  };

  const handleExportCsv = () => {
    if (entries.length === 0) {
      onShowToast(t.noData);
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
    onShowToast(t.toastExported);
  };

  const handleFileImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      try {
        const text = event.target?.result as string;
        if (file.name.toLowerCase().endsWith('.json')) {
          const parsed = JSON.parse(text);
          if (parsed && Array.isArray(parsed.entries)) {
            onImportData({
              entries: parsed.entries,
              moods: Array.isArray(parsed.moods) ? parsed.moods : undefined,
              places: Array.isArray(parsed.places) ? parsed.places : undefined,
              people: Array.isArray(parsed.people) ? parsed.people : undefined,
              activities: Array.isArray(parsed.activities) ? parsed.activities : undefined,
              reminderTimes: Array.isArray(parsed.reminderTimes) ? parsed.reminderTimes : undefined,
            });
            onShowToast(t.toastImported);
          } else if (Array.isArray(parsed)) {
            onImportData({ entries: parsed });
            onShowToast(t.toastImported);
          } else {
            onShowToast(t.toastImportError);
          }
        } else if (file.name.toLowerCase().endsWith('.csv')) {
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
          const newEntries: MoodEntry[] = [];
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
          if (newEntries.length === 0) {
            onShowToast(t.toastImportError);
          } else {
            onImportData({ entries: newEntries });
            onShowToast(t.toastImported);
          }
        } else {
          onShowToast(t.toastImportError);
        }
      } catch {
        onShowToast(t.toastImportError);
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
      onShowToast(t.toastReminderAdded);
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
    <div className="flex flex-col gap-4 p-4 pb-6 md:grid md:grid-cols-2 md:items-start text-[#1D1B20] dark:text-[#F8FAFC]">
      {/* 1. Language & Theme Selectors (Combined Material 3 Card matching SettingsScreen.kt) */}
      <div className="md:col-span-2 bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3">
        <div className="space-y-2">
          <h2 className="text-xs font-bold text-[#1D1B20] dark:text-slate-100">
            {t.languageLabel}
          </h2>
          <div className="flex flex-wrap gap-2">
            {(
              [
                { value: 'system', label: t.systemAuto },
                { value: 'fr', label: 'FR 🇫🇷' },
                { value: 'en', label: 'EN 🇬🇧' },
              ] as const
            ).map((opt) => {
              const selected = langPref === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => onSetLangPref(opt.value)}
                  aria-pressed={selected}
                  className={`min-h-[36px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                    selected
                      ? 'bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] border-[#6750A4] dark:border-[#A855F7] font-semibold'
                      : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#49454F] dark:text-slate-300 border-[#CAC4D0]/70 dark:border-slate-700'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>

        <hr className="border-[#CAC4D0]/40 dark:border-slate-700/60" />

        <div className="space-y-2">
          <h2 className="text-xs font-bold text-[#1D1B20] dark:text-slate-100">
            {t.themeLabel}
          </h2>
          <div className="flex flex-wrap gap-2">
            {(
              [
                { value: 'system', label: t.systemAuto },
                { value: 'light', label: t.themeLight },
                { value: 'dark', label: t.themeDark },
              ] as const
            ).map((opt) => {
              const selected = themeMode === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => onSetThemeMode(opt.value)}
                  aria-pressed={selected}
                  className={`min-h-[36px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-all ${
                    selected
                      ? 'bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] border-[#6750A4] dark:border-[#A855F7] font-semibold'
                      : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#49454F] dark:text-slate-300 border-[#CAC4D0]/70 dark:border-slate-700'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* 2. Reminders & Notifications */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3">
        <h2 className="text-sm font-semibold text-[#6750A4] dark:text-[#A855F7]">
          {t.remindersTitle}
        </h2>

        <div className="flex items-center justify-between gap-2">
          <div className="flex-1">
            <p className="text-xs font-semibold text-[#1D1B20] dark:text-slate-200">
              {t.dailyRemindersToggle}
            </p>
            <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8] leading-snug">
              {t.remindersSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.enabled}
            aria-label={t.dailyRemindersToggle}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                enabled: !notificationSettings.enabled,
              })
            }
            className={`w-12 h-7 rounded-full transition-colors p-0.5 shrink-0 flex items-center ${
              notificationSettings.enabled
                ? 'bg-[#6750A4] dark:bg-[#A855F7] justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-6 h-6 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Active Reminders */}
        <div
          className={`space-y-2.5 pt-2 border-t border-[#CAC4D0]/40 dark:border-slate-700/60 ${
            !notificationSettings.enabled ? 'opacity-50' : ''
          }`}
        >
          <div className="space-y-1.5">
            <label className="block text-[11px] font-semibold text-[#49454F] dark:text-slate-300">
              {t.activeReminders}
            </label>
            <div className="flex flex-wrap gap-2">
              {notificationSettings.times.map((time, idx) => (
                <span
                  key={time}
                  className="bg-[#EADDFF]/60 dark:bg-[#581C87]/50 text-[#21005D] dark:text-[#F3E8FF] text-xs px-2.5 py-1 rounded-xl border border-[#6750A4]/30 dark:border-[#A855F7]/40 flex items-center gap-1.5 font-mono tabular-nums"
                >
                  <Clock className="w-3 h-3" />
                  <span>{time}</span>
                  <button
                    type="button"
                    aria-label={`Remove ${time}`}
                    onClick={() => handleRemoveReminder(idx)}
                    className="text-[#6750A4] dark:text-[#F3E8FF] hover:text-rose-500 ml-1 transition"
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
              className="flex-1 min-h-[40px] p-2 bg-[#F1F5F9] dark:bg-[#0F172A] dark:text-[#F8FAFC] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-xl text-xs font-mono focus:outline-none [color-scheme:light] dark:[color-scheme:dark]"
            />
            <button
              type="button"
              onClick={handleAddReminder}
              className="min-h-[40px] px-3.5 py-2 bg-[#6750A4] hover:bg-[#584292] dark:bg-[#A855F7] dark:hover:bg-[#9333EA] text-white rounded-xl text-xs font-medium transition flex items-center gap-1"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>{t.addReminder}</span>
            </button>
          </div>
        </div>

        {/* Streak-risk 18h Toggle */}
        <div className="pt-2.5 border-t border-[#CAC4D0]/40 dark:border-slate-700/60 flex items-center justify-between gap-2">
          <div className={`flex-1 ${!notificationSettings.enabled ? 'opacity-50' : ''}`}>
            <p className="text-xs font-semibold text-[#1D1B20] dark:text-slate-200">
              {t.streakAlertToggle}
            </p>
            <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8] leading-snug">
              {t.streakAlertSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.streakAlerts}
            aria-label={t.streakAlertToggle}
            disabled={!notificationSettings.enabled}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                streakAlerts: !notificationSettings.streakAlerts,
              })
            }
            className={`w-12 h-7 rounded-full transition-colors p-0.5 shrink-0 flex items-center disabled:opacity-40 ${
              notificationSettings.streakAlerts
                ? 'bg-[#6750A4] dark:bg-[#A855F7] justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-6 h-6 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Weekly Offline Backup Reminder (7d) Toggle */}
        <div className="pt-2.5 border-t border-[#CAC4D0]/40 dark:border-slate-700/60 flex items-center justify-between gap-2">
          <div
            className={`flex-1 ${
              !notificationSettings.enabled || autoBackup.enabled ? 'opacity-50' : ''
            }`}
          >
            <p className="text-xs font-semibold text-[#1D1B20] dark:text-slate-200">
              {t.weeklyBackupToggle}
            </p>
            <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8] leading-snug">
              {autoBackup.enabled ? t.weeklyBackupPausedSubtitle : t.weeklyBackupSubtitle}
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={notificationSettings.weeklyBackupAlerts}
            aria-label={t.weeklyBackupToggle}
            disabled={!notificationSettings.enabled || autoBackup.enabled}
            onClick={() =>
              onUpdateNotifications({
                ...notificationSettings,
                weeklyBackupAlerts: !notificationSettings.weeklyBackupAlerts,
              })
            }
            className={`w-12 h-7 rounded-full transition-colors p-0.5 shrink-0 flex items-center disabled:opacity-40 ${
              notificationSettings.weeklyBackupAlerts
                ? 'bg-[#6750A4] dark:bg-[#A855F7] justify-end'
                : 'bg-slate-300 dark:bg-slate-600 justify-start'
            }`}
          >
            <span className="w-6 h-6 rounded-full bg-white shadow-sm" />
          </button>
        </div>

        {/* Trigger Test Heads-up Notifications */}
        <div className="grid grid-cols-1 gap-1.5 pt-1">
          <button
            type="button"
            onClick={onTriggerTestNotification}
            className="w-full min-h-[40px] py-2 px-3 bg-amber-500 hover:bg-amber-600 text-white rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 shadow-sm active:scale-[0.99] transition-all"
          >
            <Bell className="w-3.5 h-3.5" />
            <span>{t.testNotifBtn}</span>
          </button>
          <button
            type="button"
            onClick={onTriggerTestStreakNotification}
            className="w-full min-h-[38px] py-2 px-3 bg-[#F1F5F9] dark:bg-[#0F172A] hover:bg-slate-200 dark:hover:bg-slate-700 text-amber-700 dark:text-amber-300 border border-amber-300/70 dark:border-amber-800/60 rounded-xl text-[11px] font-semibold flex items-center justify-center gap-1.5 active:scale-[0.99] transition-all"
          >
            <Bell className="w-3 h-3" />
            <span>{t.testStreakNotifBtn}</span>
          </button>
          <button
            type="button"
            onClick={onTriggerTestWeeklyBackupNotification}
            className="w-full min-h-[38px] py-2 px-3 bg-[#F1F5F9] dark:bg-[#0F172A] hover:bg-slate-200 dark:hover:bg-slate-700 text-[#6750A4] dark:text-[#F3E8FF] border border-[#6750A4]/30 dark:border-[#A855F7]/40 rounded-xl text-[11px] font-semibold flex items-center justify-center gap-1.5 active:scale-[0.99] transition-all"
          >
            <Bell className="w-3 h-3" />
            <span>{t.testWeeklyBackupBtn}</span>
          </button>
        </div>
      </div>

      {/* 3. Data Management (Backup & Restore) */}
      <div className="bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3">
        <div>
          <h2 className="text-sm font-semibold text-[#6750A4] dark:text-[#A855F7]">
            {t.dataManagement}
          </h2>
          <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8]">{t.dataSubtitle}</p>
        </div>

        <div className="grid grid-cols-1 gap-2">
          <button
            type="button"
            onClick={handleExportJson}
            className="min-h-[44px] flex items-center justify-center gap-2 p-2.5 bg-[#EADDFF]/55 dark:bg-[#581C87]/45 border border-[#6750A4]/30 dark:border-[#A855F7]/40 rounded-2xl text-[#21005D] dark:text-[#F3E8FF] text-xs font-semibold transition active:scale-[0.99] text-center"
          >
            <FileCode className="w-4 h-4 shrink-0" />
            <span>{t.exportJson}</span>
          </button>
          <button
            type="button"
            onClick={handleExportCsv}
            className="min-h-[44px] flex items-center justify-center gap-2 p-2.5 bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 rounded-2xl text-emerald-700 dark:text-emerald-300 text-xs font-semibold transition active:scale-[0.99] text-center"
          >
            <FileSpreadsheet className="w-4 h-4 shrink-0" />
            <span>{t.exportCsv}</span>
          </button>
        </div>

        <div className="pt-2 border-t border-[#CAC4D0]/40 dark:border-slate-700/60">
          <label className="block text-xs font-semibold text-[#1D1B20] dark:text-slate-300 mb-2">
            {t.importLabel}
          </label>
          <label className="w-full min-h-[44px] py-2.5 px-4 bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 rounded-xl border border-[#CAC4D0]/70 dark:border-slate-700 text-xs font-medium flex items-center justify-center gap-2 transition cursor-pointer active:scale-[0.99]">
            <Upload className="w-4 h-4 text-[#6750A4] dark:text-[#A855F7]" />
            <span>{t.chooseFile}</span>
            <input
              type="file"
              accept=".json,.csv"
              onChange={handleFileImport}
              className="hidden"
            />
          </label>
        </div>

        {/* Opt-In Offline Auto Backup */}
        <div className="pt-2.5 border-t border-[#CAC4D0]/40 dark:border-slate-700/60 space-y-2.5">
          <div className="min-h-[56px] flex items-center justify-between gap-2">
            <div className="flex-1">
              <p className="text-xs font-semibold text-[#1D1B20] dark:text-slate-200">
                {t.autoBackupToggle}
              </p>
              <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8] leading-snug">
                {t.autoBackupSubtitle}
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={autoBackup.enabled}
              aria-label={t.autoBackupToggle}
              onClick={() => {
                const nextEnabled = !autoBackup.enabled;
                const ranInitial = onToggleAutoBackup(nextEnabled);
                if (ranInitial) {
                  onShowToast(t.toastAutoBackupDone);
                }
              }}
              className={`w-12 h-7 rounded-full transition-colors p-0.5 shrink-0 flex items-center ${
                autoBackup.enabled
                  ? 'bg-[#6750A4] dark:bg-[#A855F7] justify-end'
                  : 'bg-slate-300 dark:bg-slate-600 justify-start'
              }`}
            >
              <span className="w-6 h-6 rounded-full bg-white shadow-sm" />
            </button>
          </div>

          {autoBackup.enabled && (
            <div className="p-3 rounded-2xl bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/60 dark:border-slate-700/70 space-y-2">
              <div className="flex items-center justify-between gap-2 text-[11px] font-mono">
                <span className="inline-flex items-center gap-1.5 text-[#1D1B20] dark:text-slate-200 truncate">
                  <FolderOpen className="w-3.5 h-3.5 text-[#6750A4] dark:text-[#A855F7] shrink-0" />
                  <span className="truncate">
                    {t.autoBackupDestLabel}: Downloads/MoodTrack
                  </span>
                </span>
                <span className="font-semibold text-[#6750A4] dark:text-[#A855F7] shrink-0">
                  {t.autoBackupFormats}
                </span>
              </div>

              <p className="text-[11px] font-mono tabular-nums text-[#49454F] dark:text-[#94A3B8]">
                {t.autoBackupLastLabel}:{' '}
                {autoBackup.lastBackupAt
                  ? `${autoBackup.lastBackupAt.slice(0, 10)} ${new Date(
                      autoBackup.lastBackupAt
                    ).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`
                  : t.autoBackupNever}
              </p>

              <button
                type="button"
                onClick={() => {
                  const ok = onRunAutoBackupNow();
                  onShowToast(ok ? t.toastAutoBackupDone : t.toastAutoBackupEmpty);
                }}
                className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[#EADDFF]/70 hover:bg-[#EADDFF] dark:bg-[#581C87]/55 dark:hover:bg-[#581C87]/80 text-[#21005D] dark:text-[#F3E8FF] border border-[#6750A4]/25 dark:border-[#A855F7]/35 text-xs font-semibold flex items-center justify-center gap-1.5 transition active:scale-[0.99]"
              >
                <Save className="w-3.5 h-3.5" />
                <span>{t.autoBackupNowBtn}</span>
              </button>
            </div>
          )}
        </div>

        <div className="pt-2 border-t border-[#CAC4D0]/40 dark:border-slate-700/60">
          <button
            type="button"
            onClick={() => setShowResetModal(true)}
            className="w-full min-h-[44px] py-2.5 px-4 bg-rose-50 dark:bg-rose-950/30 text-rose-600 dark:text-rose-400 hover:bg-rose-100 dark:hover:bg-rose-900/50 rounded-2xl border border-rose-200 dark:border-rose-900/60 text-xs font-bold flex items-center justify-center gap-2 transition active:scale-[0.99]"
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>{t.btnResetApp}</span>
          </button>
        </div>
      </div>

      {/* 4. Custom Choices */}
      <div className="md:col-span-2 bg-white dark:bg-[#1E293B] p-4 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-4">
        <h2 className="text-sm font-semibold text-[#6750A4] dark:text-[#A855F7]">
          {t.customChoices}
        </h2>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {/* Custom Moods */}
          <div className="space-y-2 pb-3 md:pb-0 border-b md:border-b-0 border-[#CAC4D0]/40 dark:border-slate-700/60">
            <h3 className="text-xs font-bold text-[#1D1B20] dark:text-slate-300">
              {t.customMoods}
            </h3>
            <div className="flex flex-wrap gap-1.5">
              {moods.map((m, idx) => (
                <span
                  key={`${m.score}-${m.label}`}
                  className="bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 text-[11px] px-2.5 py-1 rounded-lg flex items-center gap-1.5 border border-[#CAC4D0]/60 dark:border-slate-700"
                >
                  <span>
                    {m.emoji} {m.label} ({m.score}/10)
                  </span>
                  {moods.length > 3 && (
                    <button
                      type="button"
                      aria-label={`Remove ${m.label}`}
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
                aria-label="Mood emoji"
                className="w-12 min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs text-center"
              />
              <input
                type="text"
                value={newMoodLabel}
                onChange={(e) => setNewMoodLabel(e.target.value)}
                placeholder={t.hintMoodName}
                className="flex-1 min-w-0 min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs"
              />
              <select
                value={newMoodScore}
                onChange={(e) => setNewMoodScore(Number(e.target.value))}
                aria-label="Mood score"
                className="min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs font-mono"
              >
                {[10, 9, 8, 7, 6, 5, 4, 3, 2, 1].map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
              <button
                type="button"
                aria-label="Add mood"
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
                className="min-w-[38px] min-h-[38px] flex items-center justify-center bg-[#6750A4] dark:bg-[#A855F7] text-white rounded-lg text-xs"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Custom Places */}
          <div className="space-y-2 pb-3 md:pb-0 border-b md:border-b-0 border-[#CAC4D0]/40 dark:border-slate-700/60">
            <h3 className="text-xs font-bold text-[#1D1B20] dark:text-slate-300">
              {t.customPlaces}
            </h3>
            <div className="flex flex-wrap gap-1.5">
              {places.map((p, idx) => (
                <span
                  key={p.id}
                  className="bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 text-[11px] px-2.5 py-1 rounded-lg flex items-center gap-1.5 border border-[#CAC4D0]/60 dark:border-slate-700"
                >
                  {renderTagIcon(p.icon, 'w-3 h-3 text-[#6750A4] dark:text-[#A855F7]')}
                  <span>{p.label}</span>
                  {places.length > 1 && (
                    <button
                      type="button"
                      aria-label={`Remove ${p.label}`}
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
                placeholder={t.hintPlace}
                className="flex-1 min-w-0 min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs"
              />
              <button
                type="button"
                aria-label="Add place"
                onClick={() => {
                  if (newPlaceLabel.trim()) {
                    onAddCustomTag('places', newPlaceLabel.trim());
                    setNewPlaceLabel('');
                    onShowToast(lang === 'fr' ? 'Lieu ajouté' : 'Place added');
                  }
                }}
                className="min-w-[38px] min-h-[38px] px-2.5 flex items-center justify-center bg-[#6750A4] dark:bg-[#A855F7] text-white rounded-lg text-xs"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Custom People */}
          <div className="space-y-2 pb-3 md:pb-0 border-b md:border-b-0 border-[#CAC4D0]/40 dark:border-slate-700/60">
            <h3 className="text-xs font-bold text-[#1D1B20] dark:text-slate-300">
              {t.customPeople}
            </h3>
            <div className="flex flex-wrap gap-1.5">
              {people.map((p, idx) => (
                <span
                  key={p.id}
                  className="bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 text-[11px] px-2.5 py-1 rounded-lg flex items-center gap-1.5 border border-[#CAC4D0]/60 dark:border-slate-700"
                >
                  {renderTagIcon(p.icon, 'w-3 h-3 text-blue-500')}
                  <span>{p.label}</span>
                  {people.length > 1 && (
                    <button
                      type="button"
                      aria-label={`Remove ${p.label}`}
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
                placeholder={t.hintPeople}
                className="flex-1 min-w-0 min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs"
              />
              <button
                type="button"
                aria-label="Add companion"
                onClick={() => {
                  if (newPeopleLabel.trim()) {
                    onAddCustomTag('people', newPeopleLabel.trim());
                    setNewPeopleLabel('');
                    onShowToast(lang === 'fr' ? 'Accompagnant ajouté' : 'Companion added');
                  }
                }}
                className="min-w-[38px] min-h-[38px] px-2.5 flex items-center justify-center bg-[#6750A4] dark:bg-[#A855F7] text-white rounded-lg text-xs"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Custom Activities */}
          <div className="space-y-2">
            <h3 className="text-xs font-bold text-[#1D1B20] dark:text-slate-300">
              {t.customActivities}
            </h3>
            <div className="flex flex-wrap gap-1.5">
              {activities.map((a, idx) => (
                <span
                  key={a.id}
                  className="bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 text-[11px] px-2.5 py-1 rounded-lg flex items-center gap-1.5 border border-[#CAC4D0]/60 dark:border-slate-700"
                >
                  {renderTagIcon(a.icon, 'w-3 h-3 text-emerald-500')}
                  <span>{a.label}</span>
                  {activities.length > 1 && (
                    <button
                      type="button"
                      aria-label={`Remove ${a.label}`}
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
                placeholder={t.hintActivity}
                className="flex-1 min-w-0 min-h-[38px] p-1.5 bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/70 dark:border-slate-700 rounded-lg text-xs"
              />
              <button
                type="button"
                aria-label="Add activity"
                onClick={() => {
                  if (newActivityLabel.trim()) {
                    onAddCustomTag('activities', newActivityLabel.trim());
                    setNewActivityLabel('');
                    onShowToast(lang === 'fr' ? 'Activité ajoutée' : 'Activity added');
                  }
                }}
                className="min-w-[38px] min-h-[38px] px-2.5 flex items-center justify-center bg-[#6750A4] dark:bg-[#A855F7] text-white rounded-lg text-xs"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* 5. Credits & App Info */}
      <div className="md:col-span-2 bg-white dark:bg-[#1E293B] p-5 rounded-3xl shadow-sm border border-[#CAC4D0]/50 dark:border-slate-700/60 space-y-3 text-center">
        <div className="flex flex-col items-center justify-center space-y-1.5">
          <img
            src="/android-res/drawable/app_icon.png"
            alt="MoodTrack"
            className="w-14 h-14 rounded-2xl object-cover shadow-md mb-1 select-none"
          />
          <h2 className="text-base font-bold text-[#1D1B20] dark:text-slate-100">
            MoodTrack
          </h2>

          <span className="text-xs font-mono px-3 py-0.5 rounded-full bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] font-bold tabular-nums">
            v{appConfig.versionName}
          </span>

          <p className="text-xs text-[#49454F] dark:text-[#94A3B8] font-medium pt-0.5">
            Vibecoded using Gemini - TheUnforgiven71
          </p>
        </div>

        <div className="pt-3 border-t border-[#CAC4D0]/40 dark:border-slate-700/60 grid grid-cols-1 sm:grid-cols-2 gap-2">
          <button
            type="button"
            onClick={onOpenPrivacyPolicy}
            className="min-h-[42px] py-2 px-3 bg-emerald-50 dark:bg-emerald-950/40 hover:bg-emerald-100 dark:hover:bg-emerald-900/50 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800/70 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition active:scale-[0.99]"
          >
            <Info className="w-3.5 h-3.5" />
            <span>{t.privacyPolicyBtn}</span>
          </button>

          {onReplayTutorial && (
            <button
              type="button"
              onClick={onReplayTutorial}
              className="min-h-[42px] py-2 px-3 bg-[#EADDFF]/55 dark:bg-[#581C87]/40 hover:bg-[#EADDFF]/80 dark:hover:bg-[#581C87]/60 text-[#21005D] dark:text-[#F3E8FF] border border-[#6750A4]/30 dark:border-[#A855F7]/40 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition active:scale-[0.99]"
            >
              <Compass className="w-3.5 h-3.5" />
              <span>{t.tutorialReplayBtn}</span>
            </button>
          )}

          <button
            type="button"
            onClick={() => setShowUpdateModal(true)}
            className="min-h-[42px] py-2 px-3 bg-[#EADDFF]/55 dark:bg-[#581C87]/40 hover:bg-[#EADDFF]/80 dark:hover:bg-[#581C87]/60 text-[#21005D] dark:text-[#F3E8FF] border border-[#6750A4]/30 dark:border-[#A855F7]/40 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition active:scale-[0.99]"
          >
            <ArrowUpCircle className="w-3.5 h-3.5" />
            <span>{t.updateCheckBtn}</span>
          </button>

          <a
            href="https://github.com/TheUnforgiven71/MoodTrack"
            target="_blank"
            rel="noopener noreferrer"
            className="min-h-[42px] inline-flex items-center justify-center gap-2 px-4 py-2 bg-[#1D1B20] dark:bg-slate-700 hover:bg-slate-800 text-white rounded-xl text-xs font-semibold shadow-sm transition active:scale-[0.99]"
          >
            <Github className="w-3.5 h-3.5" />
            <span>{t.githubLink}</span>
          </a>

          <button
            type="button"
            onClick={() =>
              onViewCode('app/src/main/java/com/moodtrack/app/ui/screens/SettingsScreen.kt')
            }
            className="min-h-[42px] py-2 px-3 bg-[#EADDFF]/55 dark:bg-[#581C87]/40 text-[#21005D] dark:text-[#F3E8FF] border border-[#6750A4]/30 dark:border-[#A855F7]/40 rounded-xl text-xs font-medium flex items-center justify-center gap-1.5 transition-colors"
          >
            <Code2 className="w-3.5 h-3.5" />
            <span>{lang === 'fr' ? 'Explorer le code Kotlin' : 'Explore Kotlin Codebase'}</span>
          </button>

          {onOpenSetup && (
            <button
              type="button"
              onClick={onOpenSetup}
              className="min-h-[42px] py-2 px-3 bg-[#F1F5F9] dark:bg-[#0F172A] text-[#1D1B20] dark:text-slate-200 border border-[#CAC4D0]/70 dark:border-slate-700 rounded-xl text-xs font-medium flex items-center justify-center gap-1.5 transition-colors"
            >
              <Wrench className="w-3.5 h-3.5" />
              <span>{lang === 'fr' ? 'Build GitHub CI & Export (.zip)' : 'GitHub CI Build & Export (.zip)'}</span>
            </button>
          )}
        </div>
      </div>

      {/* Reset Confirmation Modal */}
      {showResetModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="reset-dialog-title"
          onClick={() => setShowResetModal(false)}
          className="fixed inset-0 bg-slate-950/70 backdrop-blur-sm z-50 flex items-center justify-center p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="bg-white dark:bg-[#1E293B] p-5 rounded-3xl shadow-2xl max-w-xs w-full space-y-3 border border-[#CAC4D0]/50 dark:border-slate-700/80 text-center"
          >
            <div className="w-10 h-10 bg-rose-100 dark:bg-rose-950/60 text-rose-600 dark:text-rose-400 rounded-2xl flex items-center justify-center mx-auto">
              <ShieldAlert className="w-5 h-5" />
            </div>
            <div>
              <h3 id="reset-dialog-title" className="text-sm font-bold text-[#1D1B20] dark:text-slate-100">
                {t.resetModalTitle}
              </h3>
              <p className="text-xs text-[#49454F] dark:text-[#94A3B8] mt-1">
                {t.resetModalBody}
              </p>
            </div>
            <div className="flex gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowResetModal(false)}
                className="flex-1 min-h-[40px] py-2 bg-[#F1F5F9] dark:bg-slate-700 text-[#1D1B20] dark:text-slate-200 font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                {t.btnCancel}
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowResetModal(false);
                  onResetAll();
                  onShowToast(t.toastReset);
                }}
                className="flex-1 min-h-[40px] py-2 bg-rose-600 hover:bg-rose-700 text-white font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                {t.btnConfirmReset}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Offline Update Check Modal */}
      {showUpdateModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="update-dialog-title"
          onClick={() => setShowUpdateModal(false)}
          className="fixed inset-0 bg-slate-950/70 backdrop-blur-sm z-50 flex items-center justify-center p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="bg-white dark:bg-[#1E293B] p-5 rounded-3xl shadow-2xl max-w-sm w-full max-h-[82vh] overflow-y-auto space-y-3 border border-[#CAC4D0]/50 dark:border-slate-700/80"
          >
            <div className="flex items-center gap-2.5">
              <div className="w-9 h-9 bg-[#EADDFF] dark:bg-[#581C87] text-[#21005D] dark:text-[#F3E8FF] rounded-2xl flex items-center justify-center shrink-0">
                <ArrowUpCircle className="w-5 h-5" />
              </div>
              <h3 id="update-dialog-title" className="text-sm font-bold text-[#1D1B20] dark:text-slate-100">
                {t.updateDialogTitle}
              </h3>
            </div>

            <div className="p-3 rounded-2xl bg-[#EADDFF]/55 dark:bg-[#581C87]/40 border border-[#6750A4]/20 dark:border-[#A855F7]/30">
              <p className="text-[11px] text-[#21005D]/80 dark:text-[#E9D5FF]/80 font-medium">
                {t.updateCurrentVersionLabel}
              </p>
              <p className="text-sm font-bold font-mono text-[#21005D] dark:text-[#F3E8FF] tabular-nums">
                v{appConfig.versionName}
              </p>
            </div>

            <div className="p-3 rounded-2xl bg-[#F1F5F9] dark:bg-[#0F172A] flex items-start gap-2.5">
              <WifiOff className="w-4 h-4 text-[#6750A4] dark:text-[#A855F7] shrink-0 mt-0.5" />
              <div className="space-y-0.5">
                <p className="text-xs font-bold text-[#1D1B20] dark:text-slate-100">
                  {t.updateOfflineNoteTitle}
                </p>
                <p className="text-[11px] text-[#49454F] dark:text-slate-300 leading-relaxed">
                  {t.updateOfflineNoteBody}
                </p>
              </div>
            </div>

            <div className="p-3 rounded-2xl bg-[#F1F5F9] dark:bg-[#0F172A] space-y-1.5">
              <p className="text-xs font-bold text-[#1D1B20] dark:text-slate-100">
                {t.updateHowToTitle}
              </p>
              <p className="text-[11px] text-[#49454F] dark:text-slate-300 leading-relaxed">
                {t.updateHowToStep1.replace('{version}', appConfig.versionName)}
              </p>
              <p className="text-[11px] text-[#49454F] dark:text-slate-300 leading-relaxed">
                {t.updateHowToStep2}
              </p>
              <p className="text-[11px] text-[#49454F] dark:text-slate-300 leading-relaxed">
                {t.updateHowToStep3}
              </p>
            </div>

            <div className="flex gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowUpdateModal(false)}
                className="min-h-[40px] px-4 py-2 bg-[#F1F5F9] dark:bg-slate-700 text-[#1D1B20] dark:text-slate-200 font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                {lang === 'fr' ? 'Fermer' : 'Close'}
              </button>
              <a
                href="https://github.com/TheUnforgiven71/MoodTrack/releases/latest"
                target="_blank"
                rel="noopener noreferrer"
                onClick={() => setShowUpdateModal(false)}
                className="flex-1 min-h-[40px] inline-flex items-center justify-center gap-1.5 px-4 py-2 bg-[#6750A4] hover:bg-[#584292] dark:bg-[#A855F7] dark:hover:bg-[#9333EA] text-white font-semibold rounded-xl text-xs active:scale-95 transition"
              >
                <span>{t.updateOpenReleasesBtn}</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
