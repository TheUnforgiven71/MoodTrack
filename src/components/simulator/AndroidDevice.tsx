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
  AutoBackupSettings,
  AppMetadataConfig,
  SimulatedNotification,
} from '../../types';
import { I18N } from '../../data/initialData';
import {
  Plus,
  BarChart3,
  Clock,
  Settings,
  Code2,
  CheckCircle2,
  Trophy,
  CalendarDays,
  X,
} from 'lucide-react';

interface AndroidDeviceProps {
  entries: MoodEntry[];
  appConfig: AppMetadataConfig;
  settings: NotificationSettings;
  autoBackup: AutoBackupSettings;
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
  onToggleAutoBackup: (enabled: boolean) => boolean;
  onRunAutoBackupNow: () => boolean;
  onImportData: (data: {
    entries?: MoodEntry[];
    moods?: MoodOption[];
    places?: TagOption[];
    people?: TagOption[];
    activities?: TagOption[];
    reminderTimes?: string[];
  }) => void;
  onResetAll: () => void;
  onViewCode: (filePath?: string) => void;
  onOpenSetup?: () => void;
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

function parseLocalDateKey(key: string): number {
  const [y, m, d] = key.split('-').map(Number);
  return new Date(y, m - 1, d).getTime();
}

export const AndroidDevice: React.FC<AndroidDeviceProps> = ({
  entries,
  appConfig,
  settings,
  autoBackup,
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
  onToggleAutoBackup,
  onRunAutoBackupNow,
  onImportData,
  onResetAll,
  onViewCode,
  onOpenSetup,
  onAddCustomMood,
  onRemoveCustomMood,
  onAddCustomTag,
  onRemoveCustomTag,
}) => {
  const t = I18N[lang];
  const [activeTab, setActiveTab] = useState<TabType>('entry');
  const [activeNotification, setActiveNotification] = useState<SimulatedNotification | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [showPrivacyPolicy, setShowPrivacyPolicy] = useState<boolean>(false);
  const [showStreakModal, setShowStreakModal] = useState<boolean>(false);
  const [splashFading, setSplashFading] = useState<boolean>(false);
  const [splashVisible, setSplashVisible] = useState<boolean>(true);

  const toastTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const streakStats = useMemo(() => {
    const uniqueSet = new Set<string>();
    entries.forEach((e) => {
      const d = new Date(e.date);
      if (!Number.isNaN(d.getTime())) {
        uniqueSet.add(toLocalDateKey(d));
      }
    });

    const now = new Date();
    const todayStr = toLocalDateKey(now);
    const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1);
    const yesterdayStr = toLocalDateKey(yesterday);
    const loggedToday = uniqueSet.has(todayStr);

    let currentStreak = 0;
    if (loggedToday || uniqueSet.has(yesterdayStr)) {
      const cursor = loggedToday
        ? new Date(now.getFullYear(), now.getMonth(), now.getDate())
        : yesterday;
      while (uniqueSet.has(toLocalDateKey(cursor))) {
        currentStreak++;
        cursor.setDate(cursor.getDate() - 1);
      }
    }

    const sortedDayTimes = Array.from(uniqueSet)
      .sort()
      .map(parseLocalDateKey);

    let bestStreak = 0;
    let run = 0;
    for (let i = 0; i < sortedDayTimes.length; i++) {
      if (i === 0) {
        run = 1;
      } else {
        const diffDays = Math.round((sortedDayTimes[i] - sortedDayTimes[i - 1]) / 86400000);
        run = diffDays === 1 ? run + 1 : 1;
      }
      if (run > bestStreak) bestStreak = run;
    }

    return {
      currentStreak,
      bestStreak,
      totalLoggedDays: uniqueSet.size,
      loggedToday,
    };
  }, [entries]);

  // Fast startup initialization + pre-warm sequence with smooth exit
  useEffect(() => {
    const prefersReducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    if (prefersReducedMotion) {
      setSplashVisible(false);
      return;
    }

    let unmounted = false;
    const fadeTimer = setTimeout(() => {
      if (!unmounted) setSplashFading(true);
    }, 380);
    const hideTimer = setTimeout(() => {
      if (!unmounted) setSplashVisible(false);
    }, 580);

    return () => {
      unmounted = true;
      clearTimeout(fadeTimer);
      clearTimeout(hideTimer);
    };
  }, []);

  useEffect(() => {
    return () => {
      if (toastTimeoutRef.current) clearTimeout(toastTimeoutRef.current);
    };
  }, []);

  useEffect(() => {
    if (!showStreakModal) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setShowStreakModal(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [showStreakModal]);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'auto' });
  }, [activeTab, showPrivacyPolicy]);

  const showToast = (msg: string) => {
    if (toastTimeoutRef.current) clearTimeout(toastTimeoutRef.current);
    setToastMessage(msg);
    toastTimeoutRef.current = setTimeout(() => setToastMessage(null), 3000);
  };

  const playChime = () => {
    try {
      const AudioCtx =
        window.AudioContext ||
        (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      const ctx = new AudioCtx();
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
      timestamp: lang === 'fr' ? 'maintenant' : 'now',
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
      timestamp: lang === 'fr' ? 'maintenant' : 'now',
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
      timestamp: lang === 'fr' ? 'maintenant' : 'now',
      channelId: 'daily_mood_reminders',
      isHeadsUp: true,
      actions: [],
    });
  };

  const handleNotificationAction = (actionId: string) => {
    if (actionId === 'log_now') {
      setShowPrivacyPolicy(false);
      setActiveTab('entry');
      setActiveNotification(null);
    }
  };

  const navItems: { id: TabType; label: string; Icon: React.FC<{ className?: string }> }[] = [
    { id: 'entry', label: t.tabEntry, Icon: Plus },
    { id: 'dashboard', label: t.tabStats, Icon: BarChart3 },
    { id: 'history', label: t.tabHistory, Icon: Clock },
    { id: 'settings', label: t.tabSettings, Icon: Settings },
  ];

  return (
    <div
      className={`min-h-screen w-full flex flex-col bg-[#FEF7FF] dark:bg-[#0F172A] text-[#1D1B20] dark:text-[#F8FAFC] ${
        resolvedDark ? 'dark' : ''
      }`}
    >
      {/* Startup Splash Screen Overlay with Logo & Initialization Sequence */}
      {splashVisible && (
        <div
          onClick={() => setSplashVisible(false)}
          className={`fixed inset-0 z-50 flex flex-col items-center justify-center bg-[#FEF7FF] dark:bg-[#0F172A] px-6 transition-opacity duration-200 ${
            splashFading ? 'opacity-0 pointer-events-none' : 'opacity-100'
          }`}
          aria-label="MoodTrack initializing"
        >
          <div className="flex flex-col items-center gap-4 max-w-xs w-full text-center">
            <img
              src="/android-res/drawable/app_icon.png"
              alt="MoodTrack"
              className="w-20 h-20 rounded-3xl object-cover shadow-lg ring-1 ring-[#6750A4]/20 dark:ring-[#A855F7]/30 select-none"
            />
            <div className="space-y-1">
              <p className="text-xl font-bold tracking-tight text-[#1D1B20] dark:text-[#F8FAFC]">
                MoodTrack
              </p>
              <p className="text-xs text-[#49454F] dark:text-[#94A3B8]">
                {t.splashInitializing}
              </p>
            </div>
            <div className="w-36 h-1.5 bg-[#EADDFF] dark:bg-slate-800 rounded-full overflow-hidden">
              <div className="h-full w-2/3 bg-[#6750A4] dark:bg-[#A855F7] rounded-full animate-pulse" />
            </div>
          </div>
        </div>
      )}

      {/* Material 3 TopAppBar matching MoodTrackRootNavigation.kt */}
      <header className="sticky top-0 z-30 h-14 bg-[#FEF7FF]/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#CAC4D0]/40 dark:border-slate-800/80">
        <div className="max-w-5xl mx-auto h-full px-4 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0 flex-1">
            <img
              src="/android-res/drawable/app_icon.png"
              alt="MoodTrack"
              className="w-[34px] h-[34px] rounded-[10px] object-cover shadow-sm select-none shrink-0"
            />
            <div className="min-w-0 flex-1">
              <h1 className="text-base font-bold text-[#1D1B20] dark:text-[#F8FAFC] leading-tight truncate">
                MoodTrack
              </h1>
              <p className="text-[11px] text-[#49454F] dark:text-[#94A3B8] truncate leading-tight">
                {t.appSubtitle}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {activeTab === 'dashboard' && (
              <button
                type="button"
                onClick={() => setShowStreakModal(true)}
                title={`${streakStats.currentStreak} ${t.daysInARow}`}
                aria-label={`${t.streakTitle}: ${streakStats.currentStreak} ${t.daysInARow}`}
                className="min-h-[34px] inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-amber-500/15 hover:bg-amber-500/25 border border-amber-500/35 text-amber-700 dark:text-amber-300 transition-all active:scale-95 cursor-pointer"
              >
                <span className="text-xs leading-none">🔥</span>
                <span className="text-[11px] font-bold leading-none tabular-nums min-[440px]:hidden">
                  {streakStats.currentStreak}
                  {lang === 'fr' ? 'j' : 'd'}
                </span>
                <span className="hidden min-[440px]:inline text-[11px] font-bold leading-none tabular-nums">
                  {streakStats.currentStreak} {t.daysInARow}
                </span>
              </button>
            )}

            <button
              type="button"
              onClick={() => onViewCode()}
              title={lang === 'fr' ? 'Code Kotlin & Build GitHub' : 'Kotlin Source & GitHub Build'}
              aria-label={
                lang === 'fr' ? 'Code Kotlin & Build GitHub' : 'Kotlin Source & GitHub Build'
              }
              className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-xl text-[#49454F] dark:text-[#94A3B8] hover:bg-[#EADDFF]/50 dark:hover:bg-slate-800 hover:text-[#6750A4] dark:hover:text-[#F3E8FF] transition-colors"
            >
              <Code2 className="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      {/* Streak & Regularity Details Dialog */}
      {showStreakModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="streak-dialog-title"
          onClick={() => setShowStreakModal(false)}
          className="fixed inset-0 bg-slate-950/65 backdrop-blur-sm z-50 flex items-center justify-center p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="bg-white dark:bg-[#1E293B] p-5 rounded-3xl shadow-2xl max-w-sm w-full space-y-4 border border-[#CAC4D0]/60 dark:border-slate-700/80"
          >
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-lg leading-none" aria-hidden="true">
                  🔥
                </span>
                <h2
                  id="streak-dialog-title"
                  className="text-sm font-bold text-[#1D1B20] dark:text-[#F8FAFC]"
                >
                  {t.streakTitle}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setShowStreakModal(false)}
                aria-label={t.btnClose}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full text-[#49454F] dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              <div className="p-3.5 rounded-2xl bg-amber-500/12 dark:bg-amber-500/15 border border-amber-500/30 space-y-1">
                <p className="text-[11px] font-semibold text-amber-800 dark:text-amber-300">
                  {t.streakCurrent}
                </p>
                <p className="text-xl font-extrabold font-mono tabular-nums text-amber-700 dark:text-amber-200">
                  {streakStats.currentStreak}{' '}
                  <span className="text-xs font-semibold">{lang === 'fr' ? 'j' : 'd'}</span>
                </p>
              </div>

              <div className="p-3.5 rounded-2xl bg-[#EADDFF]/55 dark:bg-[#581C87]/45 border border-[#6750A4]/25 dark:border-[#A855F7]/35 space-y-1">
                <p className="text-[11px] font-semibold text-[#21005D] dark:text-[#F3E8FF] flex items-center gap-1">
                  <Trophy className="w-3 h-3 shrink-0" />
                  <span className="truncate">{t.streakBest}</span>
                </p>
                <p className="text-xl font-extrabold font-mono tabular-nums text-[#6750A4] dark:text-[#E9D5FF]">
                  {streakStats.bestStreak}{' '}
                  <span className="text-xs font-semibold">{lang === 'fr' ? 'j' : 'd'}</span>
                </p>
              </div>
            </div>

            <div className="p-3 rounded-2xl bg-[#F1F5F9] dark:bg-[#0F172A] border border-[#CAC4D0]/50 dark:border-slate-700/60 flex items-center justify-between gap-2 text-xs">
              <span className="inline-flex items-center gap-1.5 text-[#49454F] dark:text-slate-300 font-medium">
                <CalendarDays className="w-3.5 h-3.5 text-[#6750A4] dark:text-[#A855F7]" />
                <span>{t.streakTotalDays}</span>
              </span>
              <span className="font-mono font-bold tabular-nums text-[#1D1B20] dark:text-slate-100">
                {streakStats.totalLoggedDays}
              </span>
            </div>

            <div
              className={`px-3 py-2.5 rounded-2xl text-xs font-medium flex items-center gap-2 ${
                streakStats.loggedToday
                  ? 'bg-emerald-50 dark:bg-emerald-950/35 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800/60'
                  : 'bg-amber-50 dark:bg-amber-950/35 text-amber-800 dark:text-amber-200 border border-amber-200 dark:border-amber-800/60'
              }`}
            >
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>
                {streakStats.loggedToday ? t.streakLoggedToday : t.streakNotLoggedToday}
              </span>
            </div>

            <div className="flex gap-2 pt-1">
              {!streakStats.loggedToday && (
                <button
                  type="button"
                  onClick={() => {
                    setShowStreakModal(false);
                    setShowPrivacyPolicy(false);
                    setActiveTab('entry');
                  }}
                  className="flex-1 min-h-[42px] px-4 py-2 rounded-xl bg-[#6750A4] hover:bg-[#584292] dark:bg-[#A855F7] dark:hover:bg-[#9333EA] text-white text-xs font-semibold transition-colors"
                >
                  {t.streakLogNow}
                </button>
              )}
              <button
                type="button"
                onClick={() => setShowStreakModal(false)}
                className="flex-1 min-h-[42px] px-4 py-2 rounded-xl bg-[#F1F5F9] dark:bg-slate-800 hover:bg-slate-200 dark:hover:bg-slate-700 text-[#1D1B20] dark:text-slate-200 text-xs font-semibold transition-colors"
              >
                {t.btnClose}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Heads-up Simulated Notification Banner */}
      <NotificationShade
        notification={activeNotification}
        onDismiss={() => setActiveNotification(null)}
        onActionClick={handleNotificationAction}
      />

      {/* Main Responsive Scaffold Content */}
      <main className="flex-1 w-full max-w-5xl mx-auto">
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
            autoBackup={autoBackup}
            onUpdateNotifications={onUpdateSettings}
            onToggleAutoBackup={onToggleAutoBackup}
            onRunAutoBackupNow={onRunAutoBackupNow}
            onTriggerTestNotification={triggerTestNotification}
            onTriggerTestStreakNotification={triggerTestStreakNotification}
            onTriggerTestWeeklyBackupNotification={triggerTestWeeklyBackupNotification}
            onOpenPrivacyPolicy={() => setShowPrivacyPolicy(true)}
            onImportData={onImportData}
            onResetAll={onResetAll}
            onShowToast={showToast}
            onViewCode={onViewCode}
            onOpenSetup={onOpenSetup}
            onAddCustomMood={onAddCustomMood}
            onRemoveCustomMood={onRemoveCustomMood}
            onAddCustomTag={onAddCustomTag}
            onRemoveCustomTag={onRemoveCustomTag}
          />
        )}
      </main>

      {/* Material 3 Bottom SnackbarHost */}
      {toastMessage && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-[72px] left-1/2 -translate-x-1/2 max-w-[calc(100%-2rem)] bg-[#322F35] dark:bg-[#E2E8F0] text-[#F5EFF7] dark:text-[#0F172A] px-4 py-2.5 rounded-xl shadow-xl text-xs font-medium flex items-center gap-2 z-40 moodtrack-snackbar-enter"
        >
          <CheckCircle2 className="w-4 h-4 text-emerald-400 dark:text-emerald-600 shrink-0" />
          <span className="truncate">{toastMessage}</span>
        </div>
      )}

      {/* Material 3 Bottom NavigationBar */}
      <nav
        aria-label="Primary navigation"
        className="sticky bottom-0 z-30 h-[60px] bg-[#FEF7FF]/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-t border-[#CAC4D0]/40 dark:border-slate-800/80"
      >
        <div className="max-w-5xl mx-auto h-full grid grid-cols-4 items-center px-2">
          {navItems.map(({ id, label, Icon }) => {
            const selected = activeTab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => {
                  setShowPrivacyPolicy(false);
                  setActiveTab(id);
                }}
                aria-current={selected ? 'page' : undefined}
                className={`flex flex-col items-center justify-center min-h-[44px] transition-colors ${
                  selected
                    ? 'text-[#21005D] dark:text-[#F3E8FF] font-semibold'
                    : 'text-[#49454F] dark:text-[#94A3B8] hover:text-[#1D1B20] dark:hover:text-slate-200'
                }`}
              >
                <div
                  className={`px-3.5 py-1 rounded-full transition-colors ${
                    selected ? 'bg-[#EADDFF] dark:bg-[#581C87]' : ''
                  }`}
                >
                  <Icon className="w-4 h-4" />
                </div>
                <span className="text-[11px] leading-tight mt-0.5">{label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
};
