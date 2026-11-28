import React from 'react';
import { Language } from '../../../types';
import { ArrowLeft, ShieldCheck, HardDrive, WifiOff, Bell, Download, Code2, Type, ExternalLink } from 'lucide-react';

interface PrivacyPolicyScreenProps {
  lang: Language;
  onBack: () => void;
}

export const PrivacyPolicyScreen: React.FC<PrivacyPolicyScreenProps> = ({ lang, onBack }) => {
  const isFr = lang === 'fr';

  const sections = isFr
    ? [
        {
          icon: HardDrive,
          color: 'text-purple-600 dark:text-purple-400',
          bg: 'bg-purple-100 dark:bg-purple-900/40',
          title: 'Stockage 100 % local',
          body: 'Toutes vos entrées d\'humeur, notes personnelles, lieux, accompagnants, activités et préférences restent enregistrés uniquement sur votre appareil (base locale SQLite Room et SharedPreferences sur Android, avec sauvegarde cloud Android désactivée).',
        },
        {
          icon: WifiOff,
          color: 'text-emerald-600 dark:text-emerald-400',
          bg: 'bg-emerald-100 dark:bg-emerald-900/40',
          title: 'Zéro connexion Internet requise',
          body: 'MoodTrack ne demande aucune permission réseau Android (INTERNET supprimée). Aucune donnée n\'est envoyée vers un serveur, un cloud, une régie publicitaire ou un outil de télémétrie.',
        },
        {
          icon: Bell,
          color: 'text-amber-600 dark:text-amber-400',
          bg: 'bg-amber-100 dark:bg-amber-900/40',
          title: 'Notifications et analyses sur l\'appareil',
          body: 'Vos rappels quotidiens, alertes de série à risque, rappels de sauvegarde hebdomadaire et résumés d\'humeur sont calculés et déclenchés localement sur votre téléphone via AlarmManager.',
        },
        {
          icon: Download,
          color: 'text-blue-600 dark:text-blue-400',
          bg: 'bg-blue-100 dark:bg-blue-900/40',
          title: 'Sauvegardes locales & liens externes optionnels',
          body: 'Vos données ne quittent l\'application que si vous exportez un fichier JSON/CSV ou activez la sauvegarde automatique hors ligne limitée exclusivement au dossier propre de MoodTrack dans Downloads/MoodTrack (sans aucune permission d\'accès complet aux fichiers). Les liens externes (GitHub, polices) s\'ouvrent uniquement sur action de votre part.',
        },
        {
          icon: Code2,
          color: 'text-indigo-600 dark:text-indigo-400',
          bg: 'bg-indigo-100 dark:bg-indigo-900/40',
          title: '100 % open source & utilisation non commerciale',
          body: 'MoodTrack est 100 % open source : son code source peut être librement consulté et vérifié sur GitHub. Cette application est entièrement gratuite ; merci de ne pas l\'utiliser à des fins lucratives et de ne pas réutiliser tout ou partie du projet sans autorisation préalable ni mention de l\'auteur.',
        },
      ]
    : [
        {
          icon: HardDrive,
          color: 'text-purple-600 dark:text-purple-400',
          bg: 'bg-purple-100 dark:bg-purple-900/40',
          title: '100% Local Storage',
          body: 'Every mood entry, personal note, custom mood, location, companion, activity, and reminder preference is stored exclusively on your device (local SQLite Room database and SharedPreferences on Android, with OS cloud Auto Backup disabled).',
        },
        {
          icon: WifiOff,
          color: 'text-emerald-600 dark:text-emerald-400',
          bg: 'bg-emerald-100 dark:bg-emerald-900/40',
          title: 'Zero Internet Access & Zero Tracking',
          body: 'MoodTrack requests no Android network permissions (INTERNET removed). No data is ever transmitted to cloud servers, analytics providers, crash trackers, or third parties.',
        },
        {
          icon: Bell,
          color: 'text-amber-600 dark:text-amber-400',
          bg: 'bg-amber-100 dark:bg-amber-900/40',
          title: 'On-Device Reminders & Insights',
          body: 'Daily check-ins, 18-hour streak-risk alerts, weekly backup reminders, and 7-day pattern summaries run entirely offline on your device via Android AlarmManager.',
        },
        {
          icon: Download,
          color: 'text-blue-600 dark:text-blue-400',
          bg: 'bg-blue-100 dark:bg-blue-900/40',
          title: 'Local Backups & Optional External Links',
          body: 'Your data only leaves the app if you export a JSON/CSV file or opt in to automatic offline backups scoped exclusively to MoodTrack\'s own folder in Downloads/MoodTrack (requiring zero broad storage permissions). External links (GitHub and font author pages) open in your browser only when tapped and never transmit app data.',
        },
        {
          icon: Code2,
          color: 'text-indigo-600 dark:text-indigo-400',
          bg: 'bg-indigo-100 dark:bg-indigo-900/40',
          title: '100% Open Source & Fair Use',
          body: 'MoodTrack is 100% open source and its code can be freely reviewed on GitHub. This app is completely free to use—please do not use it for profit, and do not reuse all or part of it without asking permission and giving proper credit.',
        },
      ];

  return (
    <div className="flex flex-col gap-4 p-4 pb-6 text-[#1D1B20] dark:text-[#F8FAFC]">
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onBack}
          className="min-w-[40px] min-h-[40px] flex items-center justify-center p-2 rounded-xl bg-white dark:bg-[#1E293B] border border-[#CAC4D0]/60 dark:border-slate-700/60 text-[#1D1B20] dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700 transition active:scale-95"
          aria-label={isFr ? 'Retour' : 'Back'}
        >
          <ArrowLeft className="w-4 h-4" />
        </button>
        <div>
          <h2 className="text-sm font-bold text-slate-900 dark:text-slate-100">
            {isFr ? 'Politique de confidentialité' : 'Privacy Policy'}
          </h2>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            {isFr ? 'Stockage 100 % hors ligne' : '100% Offline Data Guarantee'}
          </p>
        </div>
      </div>

      {/* Hero Reassurance Card */}
      <div className="bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800/60 rounded-3xl p-4 flex items-start gap-3">
        <div className="w-10 h-10 rounded-2xl bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 flex items-center justify-center shrink-0">
          <ShieldCheck className="w-5 h-5" />
        </div>
        <div className="space-y-1">
          <p className="text-xs font-bold text-emerald-900 dark:text-emerald-200">
            {isFr
              ? 'Aucune donnée ne quitte jamais votre appareil'
              : 'No data ever leaves your device'}
          </p>
          <p className="text-[11px] text-emerald-800/90 dark:text-emerald-300/90 leading-relaxed">
            {isFr
              ? 'MoodTrack est conçu pour fonctionner intégralement hors ligne, sans compte, sans serveur et sans partage de données.'
              : 'MoodTrack is engineered to operate completely offline with no accounts, no servers, and zero data collection.'}
          </p>
        </div>
      </div>

      {/* Detailed Sections */}
      <div className="space-y-3">
        {sections.map((section) => {
          const Icon = section.icon;
          return (
            <div
              key={section.title}
              className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 flex items-start gap-3"
            >
              <div className={`w-8 h-8 rounded-xl ${section.bg} ${section.color} flex items-center justify-center shrink-0 mt-0.5`}>
                <Icon className="w-4 h-4" />
              </div>
              <div className="space-y-1">
                <h3 className="text-xs font-bold text-slate-800 dark:text-slate-100">
                  {section.title}
                </h3>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-relaxed">
                  {section.body}
                </p>
              </div>
            </div>
          );
        })}

        {/* Bundled Font Credits */}
        <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-2.5">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-xl bg-purple-100 dark:bg-purple-900/40 text-purple-600 dark:text-purple-400 flex items-center justify-center shrink-0">
              <Type className="w-4 h-4" />
            </div>
            <h3 className="text-xs font-bold text-slate-800 dark:text-slate-100">
              {isFr ? 'Polices intégrées' : 'Bundled Fonts'}
            </h3>
          </div>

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
              <span>{isFr ? 'Voir la police' : 'View font'}</span>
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
              <span>{isFr ? 'Voir la police' : 'View font'}</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>
      </div>
    </div>
  );
};
