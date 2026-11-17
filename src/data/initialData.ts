import { Language, MoodOption, TagOption, HtmlMoodEntry, NotificationSettings, AppMetadataConfig } from '../types';

export const I18N = {
  fr: {
    appTitle: "MoodTrack",
    appSubtitle: "Suivi d'humeur & analyses avancées",
    sectionMood: "Votre humeur aujourd'hui",
    sectionPlace: "Où êtes-vous ?",
    sectionPeople: "Avec qui êtes-vous ?",
    sectionActivity: "Que faites-vous ?",
    sectionDateTime: "Date & Heure",
    now: "Maintenant",
    pastEvent: "Événement passé",
    customDateLabel: "Sélectionner une date et heure passée :",
    sectionNote: "Note perso (optionnel)",
    btnSave: "Enregistrer mon humeur",
    filterPeriod: "Filtrer la période",
    optAllTime: "Toutes les données",
    optToday: "Aujourd'hui",
    optThisWeek: "Cette semaine",
    optThisMonth: "Ce mois-ci",
    optLast30: "30 derniers jours",
    optCustomRange: "Plage personnalisée...",
    from: "Du :",
    to: "Au :",
    chartEvolution: "Évolution",
    scoreOver10: "Score sur 10",
    evoLatest: "Récents",
    latestLabel: "Dernier",
    byDay: "Par jour",
    byWeek: "Par semaine",
    metricAverage: "Moyenne",
    overallLevel: "Niveau global sur 10",
    metricTopPlace: "Lieu Favori",
    mostFrequent: "Le plus fréquent",
    streakTitle: "Régularité & Série",
    daysInARow: "jour(s) d'affilée",
    record: "Record",
    chartDistribution: "Répartition des humeurs",
    weekdayAnalysis: "Humeur par Jour de la Semaine",
    correlationsTitle: "Corrélations & Insights",
    avgByActivity: "Humeur moyenne par Activité",
    avgByPlace: "Humeur moyenne par Lieu",
    avgByPeople: "Humeur moyenne par Entourage",
    historyTitle: "Historique",
    entries: "entrée(s)",
    histGroupAll: "Tout",
    histGroupDay: "Jour",
    histGroupWeek: "Semaine",
    remindersTitle: "Rappels & Notifications",
    remindersSubtitle: "Programmez des alarmes pour faire votre bilan",
    enable: "Activer",
    activeReminders: "Horaires actifs",
    addReminder: "Ajouter",
    dataManagement: "Gestion des données",
    dataSubtitle: "Exportez vos entrées ou restaurez une sauvegarde",
    exportJson: "Sauvegarde complète (réglages et historique, JSON)",
    exportCsv: "Sauvegarde historique seul (CSV)",
    importLabel: "Restaurer une sauvegarde (JSON ou CSV)",
    chooseFile: "Choisir un fichier de sauvegarde...",
    btnResetApp: "Réinitialiser l'application",
    resetModalTitle: "Réinitialiser l'application ?",
    resetModalBody: "Toutes vos entrées sauvegardées ainsi que vos choix personnalisés seront remis à zéro.",
    btnCancel: "Annuler",
    btnConfirmReset: "Réinitialiser",
    customChoices: "Personnaliser les choix",
    customMoods: "Humeurs & Niveaux",
    customPlaces: "Lieux",
    customPeople: "Accompagnants",
    customActivities: "Activités & Tâches",
    githubLink: "Voir le projet GitHub",
    tabEntry: "Saisie",
    tabStats: "Stats",
    tabHistory: "Historique",
    tabSettings: "Réglages",
    toastSaved: "Humeur enregistrée avec succès !",
    toastReset: "Configuration réinitialisée",
    toastDeleted: "Entrée supprimée",
    distTop: "Top (8-10)",
    distPos: "Positif (6-7)",
    distNeu: "Neutre (4-5)",
    distDiff: "Difficile (1-3)",
    weekdays: ['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi', 'Dimanche'],
    noData: "Pas de données",
    appVersionLabel: "Version de l'application",
    testNotifBtn: "Tester la notification native",
    languageLabel: "Langue",
    themeLabel: "Thème",
    systemAuto: "Auto",
    themeLight: "Clair",
    themeDark: "Sombre",
  },
  en: {
    appTitle: "MoodTrack",
    appSubtitle: "Mood Tracking & Advanced Analytics",
    sectionMood: "How are you feeling today?",
    sectionPlace: "Where are you?",
    sectionPeople: "Who are you with?",
    sectionActivity: "What are you doing?",
    sectionDateTime: "Date & Time",
    now: "Now",
    pastEvent: "Past event",
    customDateLabel: "Select a past date and time:",
    sectionNote: "Personal Note (optional)",
    btnSave: "Save My Mood",
    filterPeriod: "Filter Timeframe",
    optAllTime: "All Time",
    optToday: "Today",
    optThisWeek: "This Week",
    optThisMonth: "This Month",
    optLast30: "Last 30 Days",
    optCustomRange: "Custom Range...",
    from: "From:",
    to: "To:",
    chartEvolution: "Evolution",
    scoreOver10: "Score out of 10",
    evoLatest: "Latest",
    latestLabel: "Latest",
    byDay: "By Day",
    byWeek: "By Week",
    metricAverage: "Average",
    overallLevel: "Overall level out of 10",
    metricTopPlace: "Top Location",
    mostFrequent: "Most frequent",
    streakTitle: "Streak & Regularity",
    daysInARow: "day(s) in a row",
    record: "Record",
    chartDistribution: "Mood Distribution",
    weekdayAnalysis: "Mood by Day of the Week",
    correlationsTitle: "Correlations & Insights",
    avgByActivity: "Average Mood by Activity",
    avgByPlace: "Average Mood by Location",
    avgByPeople: "Average Mood by Companion",
    historyTitle: "History",
    entries: "entry(ies)",
    histGroupAll: "All",
    histGroupDay: "Day",
    histGroupWeek: "Week",
    remindersTitle: "Reminders & Notifications",
    remindersSubtitle: "Set daily alarms to complete your check-in",
    enable: "Enable",
    activeReminders: "Active Reminders",
    addReminder: "Add",
    dataManagement: "Data Management",
    dataSubtitle: "Export your entries or restore a backup",
    exportJson: "Complete backup (settings & history, JSON)",
    exportCsv: "History only backup (CSV)",
    importLabel: "Restore a backup (JSON or CSV)",
    chooseFile: "Choose a backup file...",
    btnResetApp: "Reset Application",
    resetModalTitle: "Reset Application?",
    resetModalBody: "All your saved entries and custom choices will be reset to defaults.",
    btnCancel: "Cancel",
    btnConfirmReset: "Reset",
    customChoices: "Customize Options",
    customMoods: "Moods & Scores",
    customPlaces: "Locations",
    customPeople: "Companions",
    customActivities: "Activities & Tasks",
    githubLink: "View GitHub Project",
    tabEntry: "Log",
    tabStats: "Stats",
    tabHistory: "History",
    tabSettings: "Settings",
    toastSaved: "Mood saved successfully!",
    toastReset: "Configuration reset",
    toastDeleted: "Entry deleted",
    distTop: "Top (8-10)",
    distPos: "Positive (6-7)",
    distNeu: "Neutral (4-5)",
    distDiff: "Difficult (1-3)",
    weekdays: ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
    noData: "No data",
    appVersionLabel: "Application Version",
    testNotifBtn: "Test Native Notification",
    languageLabel: "Language",
    themeLabel: "Theme",
    systemAuto: "Auto",
    themeLight: "Light",
    themeDark: "Dark",
  },
};

export const DEFAULT_MOODS: Record<Language, MoodOption[]> = {
  fr: [
    { score: 10, emoji: '🤩', label: 'Au top' },
    { score: 9, emoji: '🥳', label: 'Radiant' },
    { score: 8, emoji: '😁', label: 'Très bien' },
    { score: 7, emoji: '🙂', label: 'Bien' },
    { score: 6, emoji: '😊', label: 'Plutôt bien' },
    { score: 5, emoji: '😐', label: 'Neutre' },
    { score: 4, emoji: '😕', label: 'Moyen' },
    { score: 3, emoji: '🙁', label: 'Basse' },
    { score: 2, emoji: '😫', label: 'Mauvais' },
    { score: 1, emoji: '😭', label: 'Très mal' },
  ],
  en: [
    { score: 10, emoji: '🤩', label: 'Awesome' },
    { score: 9, emoji: '🥳', label: 'Radiant' },
    { score: 8, emoji: '😁', label: 'Great' },
    { score: 7, emoji: '🙂', label: 'Good' },
    { score: 6, emoji: '😊', label: 'Fairly Good' },
    { score: 5, emoji: '😐', label: 'Neutral' },
    { score: 4, emoji: '😕', label: 'Okay' },
    { score: 3, emoji: '🙁', label: 'Low' },
    { score: 2, emoji: '😫', label: 'Bad' },
    { score: 1, emoji: '😭', label: 'Terrible' },
  ],
};

export const DEFAULT_PLACES: Record<Language, TagOption[]> = {
  fr: [
    { id: 'home', label: 'Maison', icon: 'fa-house' },
    { id: 'work', label: 'Travail', icon: 'fa-briefcase' },
    { id: 'outdoors', label: 'Extérieur', icon: 'fa-tree' },
    { id: 'transit', label: 'Transports', icon: 'fa-bus' },
    { id: 'cafe', label: 'Café / Resto', icon: 'fa-mug-hot' },
  ],
  en: [
    { id: 'home', label: 'Home', icon: 'fa-house' },
    { id: 'work', label: 'Work', icon: 'fa-briefcase' },
    { id: 'outdoors', label: 'Outdoors', icon: 'fa-tree' },
    { id: 'transit', label: 'Transit', icon: 'fa-bus' },
    { id: 'cafe', label: 'Café / Diner', icon: 'fa-mug-hot' },
  ],
};

export const DEFAULT_PEOPLE: Record<Language, TagOption[]> = {
  fr: [
    { id: 'alone', label: 'Seul(e)', icon: 'fa-user' },
    { id: 'family', label: 'Famille', icon: 'fa-people-roof' },
    { id: 'friends', label: 'Amis', icon: 'fa-user-group' },
    { id: 'partner', label: 'Partenaire', icon: 'fa-heart' },
    { id: 'colleagues', label: 'Collègues', icon: 'fa-building-user' },
  ],
  en: [
    { id: 'alone', label: 'Alone', icon: 'fa-user' },
    { id: 'family', label: 'Family', icon: 'fa-people-roof' },
    { id: 'friends', label: 'Friends', icon: 'fa-user-group' },
    { id: 'partner', label: 'Partner', icon: 'fa-heart' },
    { id: 'colleagues', label: 'Colleagues', icon: 'fa-building-user' },
  ],
};

export const DEFAULT_ACTIVITIES: Record<Language, TagOption[]> = {
  fr: [
    { id: 'work_act', label: 'Travail', icon: 'fa-laptop' },
    { id: 'meals', label: 'Repas', icon: 'fa-utensils' },
    { id: 'rest', label: 'Repos', icon: 'fa-bed' },
    { id: 'sport', label: 'Sport', icon: 'fa-dumbbell' },
    { id: 'leisure', label: 'Loisirs', icon: 'fa-gamepad' },
    { id: 'chores', label: 'Tâches', icon: 'fa-list-check' },
    { id: 'walk', label: 'Balade', icon: 'fa-person-walking' },
    { id: 'other_misc', label: 'Divers/Autres', icon: 'fa-ellipsis' },
  ],
  en: [
    { id: 'work_act', label: 'Work', icon: 'fa-laptop' },
    { id: 'meals', label: 'Meals', icon: 'fa-utensils' },
    { id: 'rest', label: 'Rest', icon: 'fa-bed' },
    { id: 'sport', label: 'Sports', icon: 'fa-dumbbell' },
    { id: 'leisure', label: 'Hobbies', icon: 'fa-gamepad' },
    { id: 'chores', label: 'Tasks', icon: 'fa-list-check' },
    { id: 'walk', label: 'Walk', icon: 'fa-person-walking' },
    { id: 'other_misc', label: 'Other / Misc', icon: 'fa-ellipsis' },
  ],
};

const TAG_ALIASES: Record<string, string[]> = {
  outdoors: ['exterieur'],
  transit: ['transport'],
  cafe: ['cafe / resto', 'cafe / diner', 'café', 'cafe'],
  alone: ['seul', 'seule'],
  colleagues: ['collegues'],
  meals: ['meal'],
  chores: ['tâches ménagères', 'taches menageres', 'taches', 'tasks', 'chores'],
  other_misc: ['divers', 'autres', 'divers / autres', 'other', 'misc', 'other/misc'],
};

const normLabel = (v: string) => v.trim().toLowerCase();

export function localizeMoods(items: MoodOption[], lang: Language): MoodOption[] {
  return items.map((item) => {
    const norm = normLabel(item.label);
    const frMatch = DEFAULT_MOODS.fr.find((m) => m.score === item.score);
    const enMatch = DEFAULT_MOODS.en.find((m) => m.score === item.score);
    const matchesByScore =
      (frMatch && normLabel(frMatch.label) === norm) ||
      (enMatch && normLabel(enMatch.label) === norm);

    const fallbackIdx = !matchesByScore
      ? DEFAULT_MOODS.fr.findIndex((m, idx) => {
          const en = DEFAULT_MOODS.en[idx];
          return normLabel(m.label) === norm || (en && normLabel(en.label) === norm);
        })
      : -1;

    if (matchesByScore) {
      const target = DEFAULT_MOODS[lang].find((m) => m.score === item.score);
      return target ? { ...item, label: target.label } : item;
    }
    if (fallbackIdx >= 0) {
      const target = DEFAULT_MOODS[lang][fallbackIdx];
      return target ? { ...item, label: target.label } : item;
    }
    return item;
  });
}

function getTagDefs(category: 'places' | 'people' | 'activities') {
  if (category === 'places') return DEFAULT_PLACES;
  if (category === 'people') return DEFAULT_PEOPLE;
  return DEFAULT_ACTIVITIES;
}

function matchTagDef(
  rawLabel: string,
  category: 'places' | 'people' | 'activities',
  id?: string
): { id: string; frLabel: string; enLabel: string; icon: string } | null {
  const defs = getTagDefs(category);
  const norm = normLabel(rawLabel);
  if (!norm) return null;

  for (let i = 0; i < defs.fr.length; i++) {
    const fr = defs.fr[i];
    const en = defs.en[i];
    const aliases = TAG_ALIASES[fr.id] || [];
    const labelMatches =
      norm === normLabel(fr.label) ||
      norm === normLabel(en.label) ||
      aliases.includes(norm);
    if (id && fr.id === id && labelMatches) {
      return { id: fr.id, frLabel: fr.label, enLabel: en.label, icon: fr.icon };
    }
  }
  for (let i = 0; i < defs.fr.length; i++) {
    const fr = defs.fr[i];
    const en = defs.en[i];
    const aliases = TAG_ALIASES[fr.id] || [];
    if (norm === normLabel(fr.label) || norm === normLabel(en.label) || aliases.includes(norm)) {
      return { id: fr.id, frLabel: fr.label, enLabel: en.label, icon: fr.icon };
    }
  }
  return null;
}

export function localizeTags(
  items: TagOption[],
  category: 'places' | 'people' | 'activities',
  lang: Language
): TagOption[] {
  const seen = new Set<string>();
  const result: TagOption[] = [];

  for (const item of items) {
    const matched = matchTagDef(item.label, category, item.id);
    const normalized = matched
      ? {
          ...item,
          id: matched.id,
          label: lang === 'fr' ? matched.frLabel : matched.enLabel,
          icon:
            !item.icon ||
            item.icon === 'fa-star' ||
            (matched.id === 'chores' && item.icon === 'fa-broom')
              ? matched.icon
              : item.icon,
        }
      : item;

    const dedupKey = matched ? matched.id : `label:${normLabel(normalized.label)}`;
    if (!seen.has(dedupKey)) {
      seen.add(dedupKey);
      result.push(normalized);
    }
  }

  return result;
}

export function localizeTagValue(
  rawLabel: string | undefined,
  category: 'places' | 'people' | 'activities',
  lang: Language
): string {
  if (!rawLabel) return '';
  const matched = matchTagDef(rawLabel, category);
  if (!matched) return rawLabel;
  return lang === 'fr' ? matched.frLabel : matched.enLabel;
}

export function localizeEntry(entry: HtmlMoodEntry, lang: Language): HtmlMoodEntry {
  return {
    ...entry,
    place: entry.place ? localizeTagValue(entry.place, 'places', lang) : entry.place,
    people: entry.people ? localizeTagValue(entry.people, 'people', lang) : entry.people,
    activity: entry.activity ? localizeTagValue(entry.activity, 'activities', lang) : entry.activity,
  };
}

export const INITIAL_APP_CONFIG: AppMetadataConfig = {
  appName: 'MoodTrack',
  packageName: 'com.moodtrack.app',
  versionName: '1.0.5', // Dynamic version 1.0.5
  versionCode: 6,
  buildType: 'release',
  author: 'TheUnforgiven71',
  minSdk: 26,
  targetSdk: 35,
  compileSdk: 35,
  lastUpdated: 'November 2026',
};

export const INITIAL_NOTIFICATION_SETTINGS: NotificationSettings = {
  enabled: true,
  times: ['09:00', '20:00'],
  streakAlerts: true,
  soundEnabled: true,
  vibrateEnabled: true,
};

// Past entries formatted exactly like in the HTML file:
// { id, date: ISO, score: 1-10, place, people, activity, note }
const now = new Date();
const tMinus = (hours: number) => now.getTime() - 1000 * 60 * 60 * hours;

export const INITIAL_HTML_ENTRIES: HtmlMoodEntry[] = [
  {
    id: tMinus(4),
    date: new Date(tMinus(4)).toISOString(),
    score: 8,
    place: 'Maison',
    people: 'Famille',
    activity: 'Repas',
    note: 'Très bon repas familial.',
  },
  {
    id: tMinus(24),
    date: new Date(tMinus(24)).toISOString(),
    score: 7,
    place: 'Travail',
    people: 'Collègues',
    activity: 'Travail',
    note: 'Bonne journée productive avec l équipe.',
  },
  {
    id: tMinus(48),
    date: new Date(tMinus(48)).toISOString(),
    score: 9,
    place: 'Extérieur',
    people: 'Amis',
    activity: 'Sport',
    note: 'Footing en forêt et soleil d automne.',
  },
  {
    id: tMinus(72),
    date: new Date(tMinus(72)).toISOString(),
    score: 6,
    place: 'Maison',
    people: 'Seul(e)',
    activity: 'Tâches',
    note: 'Organisation et rangement.',
  },
  {
    id: tMinus(2), // Logged later with a custom past date/time
    date: new Date(tMinus(96)).toISOString(),
    score: 8,
    place: 'Café / Resto',
    people: 'Partenaire',
    activity: 'Divers/Autres',
    note: 'Dîner en terrasse.',
  },
];
