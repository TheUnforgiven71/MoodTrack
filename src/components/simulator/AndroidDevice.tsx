import React, { useState, useEffect, useMemo, useRef } from 'react';
import { EntryScreen } from './screens/EntryScreen';
import { DashboardScreen } from './screens/DashboardScreen';
import { HistoryScreen } from './screens/HistoryScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { PrivacyPolicyScreen } from './screens/PrivacyPolicyScreen';
import { NotificationShade } from './NotificationShade';
import {
  Language,
  LanguagePreference,
  ThemeMode,
  MoodEntry,
  MoodOption,
  TagOption,
  NotificationSettings,
  AppMetadataConfig,
  SimulatedNotification,
} from '../../types';
import { I18N } from '../../data/initialData';
import { Plus, BarChart3, Clock, Settings, Wifi, Battery, Bell, CheckCircle2 } from 'lucide-react';

interface AndroidDeviceProps {
  entries: MoodEntry[];
  appConfig: AppMetadataConfig;
  settings: NotificationSettings;
  lang: Language;
  langPref: LanguagePreference;
  onSetLangPref: (langPref: LanguagePreference) => void;
  themeMode: ThemeMode;
  resolvedDark: boolean;
  onSetThemeMode: (theme: ThemeMode) => void;
  moods: MoodOption[];
  places: TagOption[];
  people: TagOption[];
  activities: TagOption[];
  onAddEntry: (entry: Omit<MoodEntry, 'id'>) => void;
  onDeleteEntry: (id: number) => void;
  onUpdateSettings: (settings: NotificationSettings) => void;
  onImportData: (data: {
    entries?: MoodEntry[];
    moods?: MoodOption[];
    places?: TagOption[];
    people?: TagOption[];
    activities?: TagOption[];
  }) => void;
  onResetAll: () => void;
  onViewCode: (filePath?: string) => void;
  onAddCustomMood: (mood: MoodOption) => void;
  onRemoveCustomMood: (index: number) => void;
  onAddCustomTag: (type: 'places' | 'people' | 'activities', label: string) => void;
  onRemoveCustomTag: (type: 'places' | 'people' | 'activities', index: number) => void;
}

export type TabType = 'entry' | 'dashboard' | 'history' | 'settings';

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

export const AndroidDevice: React.FC<AndroidDeviceProps> = ({
  entries,
  appConfig,
  settings,
  lang,
  langPref,
  onSetLangPref,
  themeMode,
  resolvedDark,
  onSetThemeMode,
  moods,
  places,
  people,
  activities,
  onAddEntry,
  onDeleteEntry,
  onUpdateSettings,
  onImportData,
  onResetAll,
  onViewCode,
  onAddCustomMood,
  onRemoveCustomMood,
  onAddCustomTag,
  onRemoveCustomTag,
}) => {
  const t = I18N[lang];
  const [activeTab, setActiveTab] = useState<TabType>('entry');
  const [currentTimeStr, setCurrentTimeStr] = useState<string>('12:00');
  const [activeNotification, setActiveNotification] = useState<SimulatedNotification | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [showPrivacyPolicy, setShowPrivacyPolicy] = useState<boolean>(false);

  const toastTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);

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

  useEffect(() => {
    const updateTime = () => {
      const now = new Date();
      setCurrentTimeStr(now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }));
    };
    updateTime();
    const timer = setInterval(updateTime, 30000);
    return () => {
      clearInterval(timer);
      if (toastTimeoutRef.current) clearTimeout(toastTimeoutRef.current);
    };
  }, []);

  const showToast = (msg: string) => {
    if (toastTimeoutRef.current) clearTimeout(toastTimeoutRef.current);
    setToastMessage(msg);
    toastTimeoutRef.current = setTimeout(() => setToastMessage(null), 3000);
  };

  const playChime = () => {
    try {
      const ctx = new (window.AudioContext ||
        (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext)();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();

      osc.type = 'sine';
      osc.frequency.setValueAtTime(587.33, ctx.currentTime);
      osc.frequency.exponentialRampToValueAtTime(880, ctx.currentTime + 0.12);

      gain.gain.setValueAtTime(0.18, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.45);

      osc.connect(gain);
      gain.connect(ctx.destination);

      osc.start();
      osc.stop(ctx.currentTime + 0.45);
    } catch {
      // Audio fallback
    }
  };

  const triggerTestNotification = () => {
    playChime();
    setActiveNotification({
      id: `notif-${Date.now()}`,
      title: lang === 'fr' ? "Bilan d'humeur quotidien 🌿" : 'Daily Mood Check-in 🌿',
      body:
        lang === 'fr'
          ? "C'est l'heure de votre bilan ! Comment vous sentez-vous ?"
          : 'Time for your check-in! How are you feeling right now?',
      timestamp: 'Just now',
      channelId: 'daily_mood_reminders',
      isHeadsUp: true,
      actions: [],
    });
  };

  const triggerTestStreakNotification = () => {
    playChime();
    setActiveNotification({
      id: `streak-${Date.now()}`,
      title: lang === 'fr' ? 'Préservez votre série MoodTrack' : 'Keep your MoodTrack streak alive',
      body:
        lang === 'fr'
          ? "Aucune humeur enregistrée depuis 18 heures. Prenez un instant pour noter votre humeur aujourd'hui."
          : 'No entry logged in the last 18 hours. Take a moment to record your mood today.',
      timestamp: 'Just now',
      channelId: 'daily_mood_reminders',
      isHeadsUp: true,
      actions: [],
    });
  };

  const triggerTestWeeklyBackupNotification = () => {
    playChime();
    setActiveNotification({
      id: `backup-${Date.now()}`,
      title: lang === 'fr' ? 'Pensez à sauvegarder MoodTrack' : 'Time for a MoodTrack backup',
      body:
        lang === 'fr'
          ? 'Cela fait une semaine ! Exportez une sauvegarde JSON ou CSV hors ligne dans Réglages.'
          : 'It has been a week! Export a manual offline JSON or CSV backup in Settings.',
      timestamp: 'Just now',
      channelId: 'daily_mood_reminders',
      isHeadsUp: true,
      actions: [],
    });
  };

  const handleNotificationAction = (actionId: string) => {
    if (actionId === 'log_now') {
      setActiveTab('entry');
      setActiveNotification(null);
    } else if (actionId === 'quick_top') {
      onAddEntry({
        date: new Date().toISOString(),
        score: 10,
        place: places[0]?.label || '',
        people: people[0]?.label || '',
        activity: activities[0]?.label || '',
        note: lang === 'fr' ? 'Saisie rapide via notification' : 'Quick log via notification',
      });
      setActiveTab('history');
      setActiveNotification(null);
      showToast(t.toastSaved);
    }
  };

  return (
    <div className="relative mx-auto flex flex-col items-center">
      {/* Device Frame */}
      <div
        className={`relative w-[370px] sm:w-[390px] h-[780px] sm:h-[820px] bg-slate-950 rounded-[48px] p-3 shadow-2xl shadow-purple-950/40 ring-1 ring-slate-800 border-4 border-slate-800 flex flex-col select-none overflow-hidden ${
          resolvedDark ? 'dark' : ''
        }`}
      >
        {/* Device Outer Physical Details */}
        <div className="absolute -left-4.5 top-28 w-1 h-12 bg-slate-700 rounded-l-md" />
        <div className="absolute -left-4.5 top-44 w-1 h-20 bg-slate-700 rounded-l-md" />
        <div className="absolute -right-4.5 top-32 w-1 h-14 bg-slate-700 rounded-r-md" />

        {/* Inner Screen Canvas */}
        <div className="relative flex-1 bg-[#FEF7FF] dark:bg-slate-900 rounded-[38px] overflow-hidden flex flex-col text-slate-900 dark:text-slate-100">
          {/* Top Status Bar */}
          <div className="h-9 pt-1.5 px-6 flex items-center justify-between text-xs font-semibold text-slate-700 dark:text-slate-300 z-40 bg-[#FEF7FF]/90 dark:bg-slate-900/90 backdrop-blur-md">
            <span className="font-mono text-xs">{currentTimeStr}</span>
            <div className="w-3.5 h-3.5 bg-black rounded-full mx-auto" />
            <div className="flex items-center gap-1.5">
              <Wifi className="w-3.5 h-3.5" />
              <Battery className="w-4 h-4" />
            </div>
          </div>

          {/* App Top Header — custom icon, NO language toggle, responsive streak badge in Stats */}
          <header className="px-4 sm:px-5 py-2.5 sm:py-3 flex items-center justify-between gap-2 border-b border-purple-100 dark:border-slate-800 select-none bg-[#FEF7FF] dark:bg-slate-900">
            <div className="flex items-center space-x-2.5 sm:space-x-3 min-w-0 flex-1">
              <img
                src="/android-res/drawable/app_icon.png"
                alt="MoodTrack"
                className="w-8 h-8 rounded-full object-cover shadow-sm select-none shrink-0"
              />
              <div className="min-w-0 flex-1">
                <h1 className="text-base font-bold text-slate-900 dark:text-slate-100 leading-tight truncate">
                  MoodTrack
                </h1>
                <p className="text-[10px] text-slate-500 dark:text-slate-400 truncate">
                  {t.appSubtitle}
                </p>
              </div>
            </div>

            {activeTab === 'dashboard' && (
              <div
                title={`${currentStreak} ${t.daysInARow} · ${t.record} : ${maxStreak}`}
                aria-label={`${currentStreak} ${t.daysInARow} · ${t.record} : ${maxStreak}`}
                className="shrink-0 inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-amber-500/15 dark:bg-amber-500/20 border border-amber-400/40 dark:border-amber-500/35 text-amber-700 dark:text-amber-300"
              >
                <span className="text-xs leading-none">🔥</span>
                <span className="text-[11px] font-extrabold font-mono leading-none">
                  {currentStreak}{lang === 'fr' ? 'j' : 'd'}
                </span>
                <span className="hidden sm:inline text-[10px] font-semibold text-amber-600/85 dark:text-amber-300/85 leading-none">
                  · {lang === 'fr' ? 'Rec' : 'Best'} {maxStreak}
                </span>
              </div>
            )}
          </header>

          {/* Heads-up Simulated Notification Shade */}
          <NotificationShade
            notification={activeNotification}
            onDismiss={() => setActiveNotification(null)}
            onActionClick={handleNotificationAction}
          />

          {/* Animated Toast Message */}
          {toastMessage && (
            <div className="absolute top-16 left-1/2 transform -translate-x-1/2 bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 px-4 py-2 rounded-full shadow-2xl text-xs font-medium flex items-center space-x-2 z-50 animate-in fade-in slide-in-from-top-2 duration-200">
              <CheckCircle2 className="w-4 h-4 text-emerald-400 dark:text-emerald-600" />
              <span>{toastMessage}</span>
            </div>
          )}

          {/* Screen Content Container */}
          <div className="flex-1 overflow-y-auto overflow-x-hidden">
            {activeTab === 'entry' && (
                  <EntryScreen
                    lang={lang}
                    moods={moods}
                    places={places}
                    people={people}
                    activities={activities}
                    onAddEntry={(entry) => {
                      onAddEntry(entry);
                      setActiveTab('dashboard');
                    }}
                    onShowToast={showToast}
                  />
                )}
                {activeTab === 'dashboard' && (
                  <DashboardScreen lang={lang} entries={entries} moods={moods} />
                )}
                {activeTab === 'history' && (
                  <HistoryScreen
                    lang={lang}
                    entries={entries}
                    moods={moods}
                    places={places}
                    people={people}
                    activities={activities}
                    onDeleteEntry={onDeleteEntry}
                    onShowToast={showToast}
                  />
                )}
                {activeTab === 'settings' && showPrivacyPolicy && (
                  <PrivacyPolicyScreen
                    lang={lang}
                    onBack={() => setShowPrivacyPolicy(false)}
                  />
                )}
                {activeTab === 'settings' && !showPrivacyPolicy && (
                  <SettingsScreen
                    lang={lang}
                    langPref={langPref}
                    onSetLangPref={onSetLangPref}
                    themeMode={themeMode}
                    resolvedDark={resolvedDark}
                    onSetThemeMode={onSetThemeMode}
                    appConfig={appConfig}
                    entries={entries}
                    moods={moods}
                    places={places}
                    people={people}
                    activities={activities}
                    notificationSettings={settings}
                    onUpdateNotifications={onUpdateSettings}
                    onTriggerTestNotification={triggerTestNotification}
                    onTriggerTestStreakNotification={triggerTestStreakNotification}
                    onTriggerTestWeeklyBackupNotification={triggerTestWeeklyBackupNotification}
                    onOpenPrivacyPolicy={() => setShowPrivacyPolicy(true)}
                    onImportData={onImportData}
                    onResetAll={onResetAll}
                    onShowToast={showToast}
                    onViewCode={onViewCode}
                    onAddCustomMood={onAddCustomMood}
                    onRemoveCustomMood={onRemoveCustomMood}
                onAddCustomTag={onAddCustomTag}
                onRemoveCustomTag={onRemoveCustomTag}
              />
            )}
          </div>

          {/* Bottom Navigation Bar */}
          <nav className="h-16 bg-[#FEF7FF]/95 dark:bg-slate-900/95 backdrop-blur-md border-t border-purple-100 dark:border-slate-800 flex items-center justify-around px-2 z-40">
            <button
              onClick={() => {
                setShowPrivacyPolicy(false);
                setActiveTab('entry');
              }}
              className={`flex flex-col items-center justify-center min-w-[56px] min-h-[44px] transition-colors ${
                activeTab === 'entry'
                  ? 'text-purple-700 dark:text-purple-300 font-semibold'
                  : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-300'
              }`}
            >
              <div
                className={`p-1 px-3 rounded-full transition-colors ${
                  activeTab === 'entry'
                    ? 'bg-purple-100 dark:bg-purple-900/60 text-purple-800 dark:text-purple-200'
                    : ''
                }`}
              >
                <Plus className="w-4 h-4" />
              </div>
              <span className="text-[10px] mt-0.5">{t.tabEntry}</span>
            </button>

            <button
              onClick={() => {
                setShowPrivacyPolicy(false);
                setActiveTab('dashboard');
              }}
              className={`flex flex-col items-center justify-center min-w-[56px] min-h-[44px] transition-colors ${
                activeTab === 'dashboard'
                  ? 'text-purple-700 dark:text-purple-300 font-semibold'
                  : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-300'
              }`}
            >
              <div
                className={`p-1 px-3 rounded-full transition-colors ${
                  activeTab === 'dashboard'
                    ? 'bg-purple-100 dark:bg-purple-900/60 text-purple-800 dark:text-purple-200'
                    : ''
                }`}
              >
                <BarChart3 className="w-4 h-4" />
              </div>
              <span className="text-[10px] mt-0.5">{t.tabStats}</span>
            </button>

            <button
              onClick={() => {
                setShowPrivacyPolicy(false);
                setActiveTab('history');
              }}
              className={`flex flex-col items-center justify-center min-w-[56px] min-h-[44px] transition-colors ${
                activeTab === 'history'
                  ? 'text-purple-700 dark:text-purple-300 font-semibold'
                  : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-300'
              }`}
            >
              <div
                className={`p-1 px-3 rounded-full transition-colors ${
                  activeTab === 'history'
                    ? 'bg-purple-100 dark:bg-purple-900/60 text-purple-800 dark:text-purple-200'
                    : ''
                }`}
              >
                <Clock className="w-4 h-4" />
              </div>
              <span className="text-[10px] mt-0.5">{t.tabHistory}</span>
            </button>

            <button
              onClick={() => {
                setShowPrivacyPolicy(false);
                setActiveTab('settings');
              }}
              className={`flex flex-col items-center justify-center min-w-[56px] min-h-[44px] transition-colors relative ${
                activeTab === 'settings'
                  ? 'text-purple-700 dark:text-purple-300 font-semibold'
                  : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-300'
              }`}
            >
              <div
                className={`p-1 px-3 rounded-full transition-colors ${
                  activeTab === 'settings'
                    ? 'bg-purple-100 dark:bg-purple-900/60 text-purple-800 dark:text-purple-200'
                    : ''
                }`}
              >
                <Settings className="w-4 h-4" />
              </div>
              <span className="text-[10px] mt-0.5">{t.tabSettings}</span>
              <span className="absolute top-1 right-3 w-1.5 h-1.5 bg-purple-500 rounded-full" />
            </button>
          </nav>

          {/* Android Gesture Bar */}
          <div className="h-3 bg-[#FEF7FF]/95 dark:bg-slate-900/95 flex items-center justify-center pb-1">
            <div className="w-24 h-1 bg-slate-300 dark:bg-slate-600 rounded-full" />
          </div>
        </div>
      </div>

      {/* Simulator Bottom Quick Actions */}
      <div className="mt-3 flex flex-wrap items-center justify-center gap-2">
        <button
          onClick={triggerTestNotification}
          className="px-3.5 py-1.5 bg-slate-800 hover:bg-slate-700 text-amber-300 border border-slate-700 rounded-full text-xs font-medium flex items-center gap-1.5 shadow-sm transition-colors"
        >
          <Bell className="w-3.5 h-3.5 text-amber-400" />
          <span>{lang === 'fr' ? 'Tester Notification Push' : 'Test Push Notification'}</span>
        </button>

        <button
          onClick={() => {
            setShowPrivacyPolicy(false);
            setActiveTab('settings');
          }}
          className="px-3.5 py-1.5 bg-slate-800 hover:bg-slate-700 text-purple-300 border border-slate-700 rounded-full text-xs font-medium flex items-center gap-1.5 shadow-sm transition-colors"
        >
          <span>{lang === 'fr' ? `Vérifier Version v${appConfig.versionName}` : `Verify Version v${appConfig.versionName}`}</span>
        </button>
      </div>
    </div>
  );
};
