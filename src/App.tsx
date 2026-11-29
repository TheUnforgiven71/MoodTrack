import { useState, useEffect, useMemo } from 'react';
import { AndroidDevice } from './components/simulator/AndroidDevice';
import { KotlinCodeExplorer } from './components/code/KotlinCodeExplorer';
import { SetupGuide } from './components/setup/SetupGuide';
import {
  DEFAULT_MOODS,
  DEFAULT_PLACES,
  DEFAULT_PEOPLE,
  DEFAULT_ACTIVITIES,
  INITIAL_MOOD_ENTRIES,
  INITIAL_APP_CONFIG,
  INITIAL_NOTIFICATION_SETTINGS,
  INITIAL_AUTO_BACKUP_SETTINGS,
  localizeMoods,
  localizeTags,
  localizeEntry,
} from './data/initialData';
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
} from './types';
import { ArrowLeft, Download } from 'lucide-react';
import { generateAndroidProjectZip, downloadBlob } from './utils/zipExporter';

const STORAGE_KEY = 'moodtrack_preview_state_v1';

interface PersistedState {
  langPref?: LanguagePreference;
  themeMode?: ThemeMode;
  entries?: MoodEntry[];
  moods?: MoodOption[];
  places?: TagOption[];
  people?: TagOption[];
  activities?: TagOption[];
  notificationSettings?: NotificationSettings;
  autoBackup?: AutoBackupSettings;
  hasSeenTutorial?: boolean;
}

function getSystemLanguage(): Language {
  if (typeof navigator === 'undefined') return 'en';
  return navigator.language.toLowerCase().startsWith('fr') ? 'fr' : 'en';
}

function getSystemDarkMode(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return true;
  return window.matchMedia('(prefers-color-scheme: dark)').matches;
}

function loadPersistedState(): PersistedState | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as PersistedState;
    return parsed && typeof parsed === 'object' ? parsed : null;
  } catch {
    return null;
  }
}

export default function App() {
  const initialPersisted = useMemo(() => loadPersistedState(), []);
  const initialSystemLang = useMemo(() => getSystemLanguage(), []);

  const [activeSection, setActiveSection] = useState<'app' | 'code' | 'setup'>('app');
  const [langPref, setLangPref] = useState<LanguagePreference>(
    initialPersisted?.langPref ?? 'system'
  );
  const [systemLang, setSystemLang] = useState<Language>(initialSystemLang);
  const [themeMode, setThemeMode] = useState<ThemeMode>(
    initialPersisted?.themeMode ?? 'system'
  );
  const [systemDark, setSystemDark] = useState<boolean>(getSystemDarkMode);

  const lang: Language = langPref === 'system' ? systemLang : langPref;
  const resolvedDark: boolean = themeMode === 'system' ? systemDark : themeMode === 'dark';

  const [entries, setEntries] = useState<MoodEntry[]>(
    Array.isArray(initialPersisted?.entries)
      ? initialPersisted.entries
      : INITIAL_MOOD_ENTRIES
  );
  const [moods, setMoods] = useState<MoodOption[]>(() =>
    Array.isArray(initialPersisted?.moods) && initialPersisted.moods.length > 0
      ? localizeMoods(initialPersisted.moods, lang)
      : DEFAULT_MOODS[lang]
  );
  const [places, setPlaces] = useState<TagOption[]>(() =>
    Array.isArray(initialPersisted?.places) && initialPersisted.places.length > 0
      ? localizeTags(initialPersisted.places, 'places', lang)
      : DEFAULT_PLACES[lang]
  );
  const [people, setPeople] = useState<TagOption[]>(() =>
    Array.isArray(initialPersisted?.people) && initialPersisted.people.length > 0
      ? localizeTags(initialPersisted.people, 'people', lang)
      : DEFAULT_PEOPLE[lang]
  );
  const [activities, setActivities] = useState<TagOption[]>(() =>
    Array.isArray(initialPersisted?.activities) && initialPersisted.activities.length > 0
      ? localizeTags(initialPersisted.activities, 'activities', lang)
      : DEFAULT_ACTIVITIES[lang]
  );
  const [appConfig] = useState<AppMetadataConfig>(INITIAL_APP_CONFIG);
  const [notificationSettings, setNotificationSettings] = useState<NotificationSettings>(
    initialPersisted?.notificationSettings ?? INITIAL_NOTIFICATION_SETTINGS
  );
  const [autoBackup, setAutoBackup] = useState<AutoBackupSettings>(
    initialPersisted?.autoBackup ?? INITIAL_AUTO_BACKUP_SETTINGS
  );
  const [hasSeenTutorial, setHasSeenTutorial] = useState<boolean>(
    initialPersisted?.hasSeenTutorial ?? false
  );
  const [selectedCodeFile, setSelectedCodeFile] = useState<string | undefined>();
  const [isExporting, setIsExporting] = useState<boolean>(false);

  // Listen to browser/OS language changes for automatic 'system' mode
  useEffect(() => {
    const onLangChange = () => setSystemLang(getSystemLanguage());
    window.addEventListener('languagechange', onLangChange);
    return () => window.removeEventListener('languagechange', onLangChange);
  }, []);

  // Listen to OS dark/light theme changes for automatic 'system' mode
  useEffect(() => {
    if (!window.matchMedia) return;
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const onThemeChange = (e: MediaQueryListEvent) => setSystemDark(e.matches);
    mq.addEventListener('change', onThemeChange);
    return () => mq.removeEventListener('change', onThemeChange);
  }, []);

  // Update default localized options whenever effective language changes (preserving custom choices)
  useEffect(() => {
    setMoods((prev) => localizeMoods(prev, lang));
    setPlaces((prev) => localizeTags(prev, 'places', lang));
    setPeople((prev) => localizeTags(prev, 'people', lang));
    setActivities((prev) => localizeTags(prev, 'activities', lang));
  }, [lang]);

  // Silently run overdue daily auto-backup check on startup when opted in
  useEffect(() => {
    if (!autoBackup.enabled || entries.length === 0) return;
    const nowMs = Date.now();
    const lastBackupMs = autoBackup.lastBackupAt ? Date.parse(autoBackup.lastBackupAt) : 0;
    const lastModifiedMs = autoBackup.lastDataModifiedAt
      ? Date.parse(autoBackup.lastDataModifiedAt)
      : 0;
    const overdue =
      !lastBackupMs ||
      (lastModifiedMs > lastBackupMs && nowMs - lastBackupMs >= 24 * 60 * 60 * 1000);
    if (overdue) {
      setAutoBackup((prev) =>
        prev.enabled ? { ...prev, lastBackupAt: new Date(nowMs).toISOString() } : prev
      );
    }
  }, [autoBackup.enabled, autoBackup.lastBackupAt, autoBackup.lastDataModifiedAt, entries.length]);

  // Persist preview state to localStorage so reloads preserve entries & settings
  useEffect(() => {
    try {
      const payload: PersistedState = {
        langPref,
        themeMode,
        entries,
        moods,
        places,
        people,
        activities,
        notificationSettings,
        autoBackup,
        hasSeenTutorial,
      };
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
    } catch {
      // Ignore storage quota or private browsing errors
    }
  }, [
    langPref,
    themeMode,
    entries,
    moods,
    places,
    people,
    activities,
    notificationSettings,
    autoBackup,
    hasSeenTutorial,
  ]);

  const localizedEntries = useMemo(
    () => entries.map((e) => localizeEntry(e, lang)),
    [entries, lang]
  );

  // Sync resolved theme mode on html element
  useEffect(() => {
    if (resolvedDark) {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }, [resolvedDark]);

  const markDataModified = () => {
    const nowIso = new Date().toISOString();
    setAutoBackup((prev) => ({ ...prev, lastDataModifiedAt: nowIso }));
  };

  // Add entry
  const handleAddEntry = (entry: Omit<MoodEntry, 'id'>) => {
    const newEntry: MoodEntry = {
      ...entry,
      id: Date.now(),
    };
    setEntries((prev) => [newEntry, ...prev]);
    markDataModified();
  };

  // Delete entry
  const handleDeleteEntry = (id: number) => {
    setEntries((prev) => prev.filter((e) => e.id !== id));
    markDataModified();
  };

  // Restore imported data (JSON or CSV) localized to current app language
  const handleImportData = (data: {
    entries?: MoodEntry[];
    moods?: MoodOption[];
    places?: TagOption[];
    people?: TagOption[];
    activities?: TagOption[];
    reminderTimes?: string[];
  }) => {
    if (data.entries && Array.isArray(data.entries)) {
      const normalized = data.entries.map((e) => localizeEntry(e, lang));
      setEntries(normalized);
    }
    if (data.moods && Array.isArray(data.moods)) {
      setMoods(localizeMoods(data.moods, lang));
    }
    if (data.places && Array.isArray(data.places)) {
      setPlaces(localizeTags(data.places, 'places', lang));
    }
    if (data.people && Array.isArray(data.people)) {
      setPeople(localizeTags(data.people, 'people', lang));
    }
    if (data.activities && Array.isArray(data.activities)) {
      setActivities(localizeTags(data.activities, 'activities', lang));
    }
    if (data.reminderTimes && Array.isArray(data.reminderTimes)) {
      setNotificationSettings((prev) => ({
        ...prev,
        times: [...data.reminderTimes!].sort(),
      }));
    }
    markDataModified();
  };

  // Reset all to defaults (including system language/theme)
  const handleResetAll = () => {
    setEntries([]);
    setLangPref('system');
    setThemeMode('system');
    setMoods(DEFAULT_MOODS[systemLang]);
    setPlaces(DEFAULT_PLACES[systemLang]);
    setPeople(DEFAULT_PEOPLE[systemLang]);
    setActivities(DEFAULT_ACTIVITIES[systemLang]);
    setNotificationSettings(INITIAL_NOTIFICATION_SETTINGS);
    setAutoBackup(INITIAL_AUTO_BACKUP_SETTINGS);
    setHasSeenTutorial(false);
    try {
      window.localStorage.removeItem(STORAGE_KEY);
    } catch {
      // Ignore storage error
    }
  };

  // Custom additions
  const handleAddCustomMood = (mood: MoodOption) => {
    setMoods((prev) => [...prev, mood]);
    markDataModified();
  };
  const handleRemoveCustomMood = (index: number) => {
    setMoods((prev) => prev.filter((_, idx) => idx !== index));
    markDataModified();
  };

  const handleAddCustomTag = (type: 'places' | 'people' | 'activities', label: string) => {
    const newTag: TagOption = { id: `custom_${Date.now()}`, label, icon: 'fa-star' };
    if (type === 'places') setPlaces((prev) => [...prev, newTag]);
    if (type === 'people') setPeople((prev) => [...prev, newTag]);
    if (type === 'activities') setActivities((prev) => [...prev, newTag]);
    markDataModified();
  };

  const handleRemoveCustomTag = (type: 'places' | 'people' | 'activities', index: number) => {
    if (type === 'places') setPlaces((prev) => prev.filter((_, idx) => idx !== index));
    if (type === 'people') setPeople((prev) => prev.filter((_, idx) => idx !== index));
    if (type === 'activities') setActivities((prev) => prev.filter((_, idx) => idx !== index));
    markDataModified();
  };

  const handleUpdateNotifications = (next: NotificationSettings) => {
    setNotificationSettings(next);
    if (next.times.join(',') !== notificationSettings.times.join(',')) {
      markDataModified();
    }
  };

  const handleToggleAutoBackup = (enabled: boolean): boolean => {
    if (!enabled) {
      setAutoBackup((prev) => ({ ...prev, enabled: false }));
      return false;
    }
    const lastBackupMs = autoBackup.lastBackupAt ? Date.parse(autoBackup.lastBackupAt) : 0;
    const lastModifiedMs = autoBackup.lastDataModifiedAt
      ? Date.parse(autoBackup.lastDataModifiedAt)
      : 0;
    const needsInitialBackup =
      entries.length > 0 && (!lastBackupMs || lastModifiedMs > lastBackupMs);
    const nextBackupAt = needsInitialBackup ? new Date().toISOString() : autoBackup.lastBackupAt;
    setAutoBackup((prev) => ({
      ...prev,
      enabled: true,
      lastBackupAt: nextBackupAt,
    }));
    return needsInitialBackup;
  };

  const handleRunAutoBackupNow = (): boolean => {
    if (entries.length === 0) return false;
    setAutoBackup((prev) => ({
      ...prev,
      lastBackupAt: new Date().toISOString(),
    }));
    return true;
  };

  // Export full Android Studio Project ZIP
  const handleDownloadZip = async () => {
    setIsExporting(true);
    try {
      const blob = await generateAndroidProjectZip();
      downloadBlob(blob, `MoodTrack-v${appConfig.versionName}-Kotlin-Android.zip`);
    } finally {
      setIsExporting(false);
    }
  };

  const handleViewCode = (filePath?: string) => {
    if (filePath) setSelectedCodeFile(filePath);
    setActiveSection('code');
  };

  if (activeSection === 'app') {
    return (
      <AndroidDevice
        entries={localizedEntries}
        appConfig={appConfig}
        settings={notificationSettings}
        autoBackup={autoBackup}
        hasSeenTutorial={hasSeenTutorial}
        onMarkTutorialSeen={() => setHasSeenTutorial(true)}
        lang={lang}
        langPref={langPref}
        onSetLangPref={setLangPref}
        themeMode={themeMode}
        resolvedDark={resolvedDark}
        onSetThemeMode={setThemeMode}
        moods={moods}
        places={places}
        people={people}
        activities={activities}
        onAddEntry={handleAddEntry}
        onDeleteEntry={handleDeleteEntry}
        onUpdateSettings={handleUpdateNotifications}
        onToggleAutoBackup={handleToggleAutoBackup}
        onRunAutoBackupNow={handleRunAutoBackupNow}
        onImportData={handleImportData}
        onResetAll={handleResetAll}
        onViewCode={handleViewCode}
        onOpenSetup={() => setActiveSection('setup')}
        onAddCustomMood={handleAddCustomMood}
        onRemoveCustomMood={handleRemoveCustomMood}
        onAddCustomTag={handleAddCustomTag}
        onRemoveCustomTag={handleRemoveCustomTag}
      />
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans selection:bg-purple-600 selection:text-white">
      <header className="sticky top-0 z-50 bg-slate-950/90 backdrop-blur-md border-b border-slate-800 px-4 sm:px-6 py-3 flex items-center justify-between gap-3 flex-wrap">
        <div className="flex items-center gap-2 sm:gap-3">
          <button
            type="button"
            onClick={() => setActiveSection('app')}
            className="min-h-[38px] px-3 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-100 text-xs font-semibold flex items-center gap-1.5 transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>{lang === 'fr' ? 'Retour à MoodTrack' : 'Back to MoodTrack App'}</span>
          </button>

          <nav className="flex items-center gap-1 bg-slate-900 p-1 rounded-xl border border-slate-800 text-xs">
            <button
              type="button"
              onClick={() => setActiveSection('code')}
              className={`min-h-[32px] px-3 py-1 rounded-lg transition-colors ${
                activeSection === 'code'
                  ? 'bg-purple-600 text-white font-semibold'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {lang === 'fr' ? 'Code Kotlin' : 'Kotlin Codebase'}
            </button>
            <button
              type="button"
              onClick={() => setActiveSection('setup')}
              className={`min-h-[32px] px-3 py-1 rounded-lg transition-colors ${
                activeSection === 'setup'
                  ? 'bg-purple-600 text-white font-semibold'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {lang === 'fr' ? 'Build GitHub CI' : 'GitHub CI Build'}
            </button>
          </nav>
        </div>

        <button
          type="button"
          onClick={handleDownloadZip}
          disabled={isExporting}
          className="min-h-[38px] px-3.5 py-1.5 text-xs font-semibold text-white bg-purple-600 rounded-xl hover:bg-purple-500 transition-colors flex items-center gap-1.5 shadow-sm active:scale-95 disabled:opacity-50"
        >
          <Download className="w-3.5 h-3.5" />
          <span>{isExporting ? 'Packaging...' : 'Download Project (.zip)'}</span>
        </button>
      </header>

      <main className="flex-1 w-full max-w-7xl mx-auto p-4 sm:p-6">
        {activeSection === 'code' && <KotlinCodeExplorer initialFile={selectedCodeFile} />}
        {activeSection === 'setup' && <SetupGuide />}
      </main>
    </div>
  );
}
