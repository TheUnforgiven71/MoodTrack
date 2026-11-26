import React, { useState, useEffect, useMemo } from 'react';
import { AndroidDevice } from './components/simulator/AndroidDevice';
import { KotlinCodeExplorer } from './components/code/KotlinCodeExplorer';
import { MigrationGuide } from './components/migration/MigrationGuide';
import { SetupGuide } from './components/setup/SetupGuide';
import {
  DEFAULT_MOODS,
  DEFAULT_PLACES,
  DEFAULT_PEOPLE,
  DEFAULT_ACTIVITIES,
  INITIAL_HTML_ENTRIES,
  INITIAL_APP_CONFIG,
  INITIAL_NOTIFICATION_SETTINGS,
  localizeMoods,
  localizeTags,
  localizeEntry,
} from './data/initialData';
import {
  Language,
  LanguagePreference,
  ThemeMode,
  HtmlMoodEntry,
  MoodOption,
  TagOption,
  NotificationSettings,
  AppMetadataConfig,
} from './types';
import { Download, Globe, Sparkles, Bell, FileCode, HardDrive } from 'lucide-react';
import { generateAndroidProjectZip, downloadBlob } from './utils/zipExporter';

function getSystemLanguage(): Language {
  if (typeof navigator === 'undefined') return 'en';
  return navigator.language.toLowerCase().startsWith('fr') ? 'fr' : 'en';
}

function getSystemDarkMode(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return true;
  return window.matchMedia('(prefers-color-scheme: dark)').matches;
}

export default function App() {
  const [activeSection, setActiveSection] = useState<'simulator' | 'code' | 'migration' | 'setup'>('simulator');
  const [langPref, setLangPref] = useState<LanguagePreference>('system');
  const [systemLang, setSystemLang] = useState<Language>(getSystemLanguage);
  const [themeMode, setThemeMode] = useState<ThemeMode>('system');
  const [systemDark, setSystemDark] = useState<boolean>(getSystemDarkMode);

  const lang: Language = langPref === 'system' ? systemLang : langPref;
  const resolvedDark: boolean = themeMode === 'system' ? systemDark : themeMode === 'dark';

  const [entries, setEntries] = useState<HtmlMoodEntry[]>(INITIAL_HTML_ENTRIES);
  const [moods, setMoods] = useState<MoodOption[]>(() => DEFAULT_MOODS[lang]);
  const [places, setPlaces] = useState<TagOption[]>(() => DEFAULT_PLACES[lang]);
  const [people, setPeople] = useState<TagOption[]>(() => DEFAULT_PEOPLE[lang]);
  const [activities, setActivities] = useState<TagOption[]>(() => DEFAULT_ACTIVITIES[lang]);
  const [appConfig] = useState<AppMetadataConfig>(INITIAL_APP_CONFIG);
  const [notificationSettings, setNotificationSettings] = useState<NotificationSettings>(INITIAL_NOTIFICATION_SETTINGS);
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

  // Add entry
  const handleAddEntry = (entry: Omit<HtmlMoodEntry, 'id'>) => {
    const newEntry: HtmlMoodEntry = {
      ...entry,
      id: Date.now(),
    };
    setEntries((prev) => [newEntry, ...prev]);
  };

  // Delete entry
  const handleDeleteEntry = (id: number) => {
    setEntries((prev) => prev.filter((e) => e.id !== id));
  };

  // Restore imported data (JSON or CSV) localized to current app language
  const handleImportData = (data: {
    entries?: HtmlMoodEntry[];
    moods?: MoodOption[];
    places?: TagOption[];
    people?: TagOption[];
    activities?: TagOption[];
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
  };

  // Custom additions
  const handleAddCustomMood = (mood: MoodOption) => {
    setMoods((prev) => [...prev, mood]);
  };
  const handleRemoveCustomMood = (index: number) => {
    setMoods((prev) => prev.filter((_, idx) => idx !== index));
  };

  const handleAddCustomTag = (type: 'places' | 'people' | 'activities', label: string) => {
    const newTag: TagOption = { id: `custom_${Date.now()}`, label, icon: 'fa-star' };
    if (type === 'places') setPlaces((prev) => [...prev, newTag]);
    if (type === 'people') setPeople((prev) => [...prev, newTag]);
    if (type === 'activities') setActivities((prev) => [...prev, newTag]);
  };

  const handleRemoveCustomTag = (type: 'places' | 'people' | 'activities', index: number) => {
    if (type === 'places') setPlaces((prev) => prev.filter((_, idx) => idx !== index));
    if (type === 'people') setPeople((prev) => prev.filter((_, idx) => idx !== index));
    if (type === 'activities') setActivities((prev) => prev.filter((_, idx) => idx !== index));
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

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans selection:bg-purple-600 selection:text-white">
      {/* Top Bar */}
      <header className="sticky top-0 z-50 bg-slate-950/90 backdrop-blur-md border-b border-slate-800 flex items-center justify-between gap-8 px-6 py-3.5">
        {/* Zone 1: Wordmark + App Icon */}
        <div className="flex items-center gap-2.5 shrink-0">
          <img
            src="/android-res/drawable/app_icon.png"
            alt="MoodTrack"
            className="w-7 h-7 rounded-lg object-cover shadow-sm"
          />
          <span className="text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0">
            MoodTrack
          </span>
          <span className="text-xs text-purple-400 font-mono font-bold bg-purple-950/50 px-2 py-0.5 rounded-full border border-purple-800">
            v{appConfig.versionName}
          </span>
        </div>

        {/* Zone 2: Nav Links */}
        <nav className="hidden md:flex items-center gap-6 text-xs font-medium text-slate-400">
          <button
            onClick={() => setActiveSection('simulator')}
            className={`transition-colors whitespace-nowrap shrink-0 ${
              activeSection === 'simulator'
                ? 'text-white font-semibold'
                : 'hover:text-slate-200'
            }`}
          >
            {lang === 'fr' ? 'Simulateur Smartphone' : 'Device Simulator'}
          </button>
          <button
            onClick={() => setActiveSection('code')}
            className={`transition-colors whitespace-nowrap shrink-0 ${
              activeSection === 'code'
                ? 'text-white font-semibold'
                : 'hover:text-slate-200'
            }`}
          >
            {lang === 'fr' ? 'Code Source Kotlin' : 'Kotlin Codebase'}
          </button>
          <button
            onClick={() => setActiveSection('migration')}
            className={`transition-colors whitespace-nowrap shrink-0 ${
              activeSection === 'migration'
                ? 'text-white font-semibold'
                : 'hover:text-slate-200'
            }`}
          >
            {lang === 'fr' ? 'Comparatif HTML vs Kotlin' : 'HTML vs Native'}
          </button>
          <button
            onClick={() => setActiveSection('setup')}
            className={`transition-colors whitespace-nowrap shrink-0 ${
              activeSection === 'setup'
                ? 'text-white font-semibold'
                : 'hover:text-slate-200'
            }`}
          >
            {lang === 'fr' ? 'Build Automatique GitHub' : 'Build via GitHub CI'}
          </button>
        </nav>

        {/* Zone 3: Primary Action */}
        <div className="flex items-center gap-3 shrink-0">
          <button
            onClick={handleDownloadZip}
            disabled={isExporting}
            className="px-3.5 py-1.5 text-xs font-semibold text-white bg-purple-600 rounded-lg hover:bg-purple-500 transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 shadow-sm active:scale-95 disabled:opacity-50"
          >
            <Download className="w-3.5 h-3.5" />
            <span>{isExporting ? 'Packaging...' : 'Download Project (.zip)'}</span>
          </button>
        </div>
      </header>

      {/* Mobile Nav Tabs */}
      <div className="md:hidden flex items-center justify-around bg-slate-900 border-b border-slate-800 p-2 text-xs">
        <button
          onClick={() => setActiveSection('simulator')}
          className={`px-2.5 py-1 rounded-md ${
            activeSection === 'simulator' ? 'bg-purple-600 text-white font-semibold' : 'text-slate-400'
          }`}
        >
          App
        </button>
        <button
          onClick={() => setActiveSection('code')}
          className={`px-2.5 py-1 rounded-md ${
            activeSection === 'code' ? 'bg-purple-600 text-white font-semibold' : 'text-slate-400'
          }`}
        >
          Kotlin
        </button>
        <button
          onClick={() => setActiveSection('migration')}
          className={`px-2.5 py-1 rounded-md ${
            activeSection === 'migration' ? 'bg-purple-600 text-white font-semibold' : 'text-slate-400'
          }`}
        >
          HTML vs Native
        </button>
        <button
          onClick={() => setActiveSection('setup')}
          className={`px-2.5 py-1 rounded-md ${
            activeSection === 'setup' ? 'bg-purple-600 text-white font-semibold' : 'text-slate-400'
          }`}
        >
          Setup
        </button>
      </div>

      {/* Main Workspace Body */}
      <main className="flex-1 w-full max-w-7xl mx-auto p-4 sm:p-6 lg:p-8">
        {activeSection === 'simulator' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
            {/* Left Column: Device Simulator (5 cols on lg) */}
            <div className="lg:col-span-5 flex justify-center">
              <AndroidDevice
                entries={localizedEntries}
                appConfig={appConfig}
                settings={notificationSettings}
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
                onUpdateSettings={setNotificationSettings}
                onImportData={handleImportData}
                onResetAll={handleResetAll}
                onViewCode={handleViewCode}
                onAddCustomMood={handleAddCustomMood}
                onRemoveCustomMood={handleRemoveCustomMood}
                onAddCustomTag={handleAddCustomTag}
                onRemoveCustomTag={handleRemoveCustomTag}
              />
            </div>

            {/* Right Column: Native Kotlin Architecture Insights & Controls (7 cols on lg) */}
            <div className="lg:col-span-7 space-y-5">
              {/* Architecture Highlight Card */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 shadow-xl">
                <div className="flex items-center justify-between mb-3">
                  <div className="flex items-center gap-3">
                    <img
                      src="/android-res/drawable/app_icon.png"
                      alt="MoodTrack"
                      className="w-10 h-10 rounded-xl object-cover shadow-sm"
                    />
                    <div>
                      <h2 className="text-base font-bold text-white">
                        {lang === 'fr'
                          ? 'Conversion Native Kotlin de votre fichier HTML'
                          : 'Native Kotlin Conversion of Your HTML File'}
                      </h2>
                      <div className="text-xs text-slate-400">
                        Version {appConfig.versionName} · Android 15 (API 35) · Jetpack Compose Material 3
                      </div>
                    </div>
                  </div>
                  <span className="px-2.5 py-1 bg-purple-500/20 text-purple-300 font-mono text-xs rounded-full font-bold">
                    v{appConfig.versionName}
                  </span>
                </div>

                <p className="text-xs text-slate-300 leading-relaxed mb-4">
                  {lang === 'fr'
                    ? `Votre fichier HTML (avec support bilingue Français/Anglais, thèmes clair/sombre automatiques Android, sauvegarde & restauration JSON/CSV, icônes vectorielles et choix personnalisés) est converti en application Android native v${appConfig.versionName} avec alarmes exactes AlarmManager fonctionnant même app fermée.`
                    : `Your HTML file (including bilingual French/English support, automatic Android system theme/language, backup & restore JSON/CSV, vector icons, and custom choices) is converted into a native Android v${appConfig.versionName} app with exact AlarmManager background alarms and dynamic version ${appConfig.versionName}.`}
                </p>

                {/* 4 Feature Pillars */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 mb-4">
                  <div className="p-3.5 bg-slate-950/70 rounded-xl border border-slate-800">
                    <div className="flex items-center gap-2 text-xs font-semibold text-purple-400 mb-1">
                      <Sparkles className="w-4 h-4" />
                      <span>
                        {lang === 'fr'
                          ? `Version Dynamique ${appConfig.versionName}`
                          : `Dynamic Version ${appConfig.versionName}`}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-400 leading-normal">
                      {lang === 'fr'
                        ? 'La version dans Réglages/Crédits est liée à BuildConfig.VERSION_NAME dans Kotlin, jamais un texte statique.'
                        : 'The version in Settings/Credits is dynamically bound to BuildConfig.VERSION_NAME in Kotlin, never hardcoded text.'}
                    </p>
                  </div>

                  <div className="p-3.5 bg-slate-950/70 rounded-xl border border-slate-800">
                    <div className="flex items-center gap-2 text-xs font-semibold text-amber-400 mb-1">
                      <Bell className="w-4 h-4" />
                      <span>{lang === 'fr' ? 'Alarmes Exactes (App Fermée)' : 'Exact Alarms (Closed App)'}</span>
                    </div>
                    <p className="text-[11px] text-slate-400 leading-normal">
                      {lang === 'fr'
                        ? 'AlarmManager + AlarmReceiver réveillent le téléphone à l\'heure exacte même quand l\'app est fermée des applications récentes.'
                        : 'AlarmManager + AlarmReceiver wake the device at exact daily hours even after swiping the app out of recents.'}
                    </p>
                  </div>

                  <div className="p-3.5 bg-slate-950/70 rounded-xl border border-slate-800">
                    <div className="flex items-center gap-2 text-xs font-semibold text-emerald-400 mb-1">
                      <HardDrive className="w-4 h-4" />
                      <span>{lang === 'fr' ? 'Sauvegarde & Restauration' : 'Backup & Restore'}</span>
                    </div>
                    <p className="text-[11px] text-slate-400 leading-normal">
                      {lang === 'fr'
                        ? 'Export JSON/CSV et import réel avec restauration automatique des données et choix personnalisés.'
                        : 'Full JSON/CSV export and import with automatic restoration of logs and custom options.'}
                    </p>
                  </div>

                  <div className="p-3.5 bg-slate-950/70 rounded-xl border border-slate-800">
                    <div className="flex items-center gap-2 text-xs font-semibold text-blue-400 mb-1">
                      <Globe className="w-4 h-4" />
                      <span>{lang === 'fr' ? 'Langue & Thème Auto Android' : 'Auto Android Theme & Locale'}</span>
                    </div>
                    <p className="text-[11px] text-slate-400 leading-normal">
                      {lang === 'fr'
                        ? 'Suit automatiquement la langue (FR/EN) et le thème clair/sombre du système Android, modifiables dans Réglages.'
                        : 'Automatically follows actual Android system language (FR/EN) and light/dark theme, with overrides in Settings.'}
                    </p>
                  </div>
                </div>

                {/* Quick Action Buttons */}
                <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-slate-800">
                  <button
                    onClick={() => handleViewCode('app/src/main/java/com/moodtrack/app/ui/screens/SettingsScreen.kt')}
                    className="px-3 py-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors"
                  >
                    <FileCode className="w-3.5 h-3.5 text-purple-400" />
                    <span>{lang === 'fr' ? 'Voir le code Kotlin de versioning' : 'View Kotlin Version Code'}</span>
                  </button>

                  <button
                    onClick={() => handleViewCode('app/src/main/java/com/moodtrack/app/notifications/NotificationScheduler.kt')}
                    className="px-3 py-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors"
                  >
                    <Bell className="w-3.5 h-3.5 text-amber-400" />
                    <span>{lang === 'fr' ? 'Voir le planificateur AlarmManager' : 'View AlarmManager Scheduler'}</span>
                  </button>

                  <button
                    onClick={handleDownloadZip}
                    disabled={isExporting}
                    className="px-3 py-1.5 bg-purple-600 hover:bg-purple-500 text-white rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors shadow-sm"
                  >
                    <Download className="w-3.5 h-3.5" />
                    <span>Download Project (.zip)</span>
                  </button>
                </div>
              </div>

              {/* Live Room Database State Viewer */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 shadow-xl">
                <div className="flex items-center justify-between mb-3">
                  <h3 className="text-sm font-bold text-white flex items-center gap-2">
                    <span>{lang === 'fr' ? 'Base de données SQLite Room (État en direct)' : 'Room SQLite Database (Live State)'}</span>
                  </h3>
                  <span className="text-xs text-slate-400 font-mono">
                    {localizedEntries.length} {lang === 'fr' ? 'entrées' : 'entries'}
                  </span>
                </div>

                <div className="max-h-60 overflow-y-auto space-y-2 pr-1">
                  {localizedEntries.map((entry) => (
                    <div
                      key={entry.id}
                      className="p-2.5 bg-slate-950/60 border border-slate-800/80 rounded-xl flex items-center justify-between text-xs font-mono"
                    >
                      <div className="flex items-center gap-2">
                        <span className="text-base">
                          {entry.score >= 8 ? '🤩' : entry.score >= 6 ? '🙂' : entry.score >= 4 ? '😐' : '😫'}
                        </span>
                        <div>
                          <div className="text-slate-200 font-semibold">
                            {new Date(entry.date).toLocaleString(lang === 'fr' ? 'fr-FR' : 'en-US', {
                              dateStyle: 'short',
                              timeStyle: 'short',
                            })} · Score: {entry.score}/10
                          </div>
                          <div className="text-[11px] text-slate-400">
                            {[entry.place, entry.people, entry.activity].filter(Boolean).join(' · ')}
                            {entry.note && ` — "${entry.note}"`}
                          </div>
                        </div>
                      </div>

                      <div className="text-right">
                        <span className="px-2 py-0.5 rounded bg-slate-800 text-slate-300 text-[10px]">
                          ID: #{entry.id.toString().slice(-4)}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        )}

        {activeSection === 'code' && (
          <KotlinCodeExplorer initialFile={selectedCodeFile} />
        )}

        {activeSection === 'migration' && <MigrationGuide />}

        {activeSection === 'setup' && <SetupGuide />}
      </main>

      {/* Clean Footer */}
      <footer className="mt-auto border-t border-slate-800 py-4 px-6 text-center text-xs text-slate-500">
        MoodTrack Native Android (Kotlin &amp; Jetpack Compose) · v{appConfig.versionName} · TheUnforgiven71
      </footer>
    </div>
  );
}
