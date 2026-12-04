import {
  Language,
  MoodOption,
  TagOption,
  MoodEntry,
  NotificationSettings,
  AutoBackupSettings,
  AppMetadataConfig,
} from '../types';

declare const __APP_VERSION_NAME__: string | undefined;
declare const __APP_VERSION_CODE__: number | undefined;

export const I18N = {
  fr: {
    appSubtitle: "Suivi d'humeur & analyses avancées",
    sectionMood: "Votre humeur aujourd'hui",
    sectionPlace: "Où êtes-vous ?",
    sectionPeople: "Avec qui êtes-vous ?",
    sectionActivity: "Que faites-vous ?",
    sectionDateTime: "Date & Heure",
    now: "Maintenant",
    pastEvent: "Événement passé",
    customDateLabel: "Sélectionner une date et heure passée :",
    pickDate: "Choisir la date",
    pickTime: "Choisir l'heure",
    sectionNote: "Note perso (optionnel)",
    notePlaceholder: "Écrivez une courte note sur ce moment…",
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
    streakCurrent: "Série en cours",
    streakBest: "Record personnel",
    streakTotalDays: "Jours actifs",
    streakLoggedToday: "Saisie effectuée aujourd'hui",
    streakNotLoggedToday: "Pas encore de saisie aujourd'hui",
    streakLogNow: "Saisir maintenant",
    btnClose: "Fermer",
    splashInitializing: "Préparation de votre journal…",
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
    avgPrefix: "Moy",
    deleteEntry: "Supprimer l'entrée",
    remindersTitle: "Rappels & Notifications",
    dailyRemindersToggle: "Rappels d'humeur quotidiens",
    remindersSubtitle: "Programmez des alarmes pour faire votre bilan",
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
    hintMoodName: "Nom",
    hintPlace: "Nouveau lieu",
    hintPeople: "Accompagnant",
    hintActivity: "Nouvelle activité",
    githubLink: "Voir le projet GitHub",
    updateCheckBtn: "Vérifier les mises à jour",
    updateDialogTitle: "Vérifier les mises à jour",
    updateCurrentVersionLabel: "Version installée",
    updateOfflineNoteTitle: "Vérification 100 % hors ligne",
    updateOfflineNoteBody: "MoodTrack n'a aucune permission Internet et ne se connecte jamais en arrière-plan. Ouvrez la page des dernières versions sur GitHub dans votre navigateur pour comparer en toute confidentialité.",
    updateHowToTitle: "Comment mettre à jour si une version plus récente existe",
    updateHowToStep1: "1. Comparez le tag de la dernière version sur GitHub avec votre version installée (v{version}).",
    updateHowToStep2: "2. Si une version plus récente est disponible, téléchargez son fichier .apk et ouvrez-le pour installer la mise à jour par-dessus l'application.",
    updateHowToStep3: "3. Vos entrées et préférences restent intactes (exporter une sauvegarde JSON au préalable reste facultatif).",
    updateOpenReleasesBtn: "Ouvrir les versions",
    tabEntry: "Saisie",
    tabStats: "Stats",
    tabHistory: "Historique",
    tabSettings: "Réglages",
    toastSaved: "Humeur enregistrée avec succès !",
    toastImported: "Sauvegarde restaurée avec succès !",
    toastImportError: "Fichier de sauvegarde invalide ou illisible",
    toastExported: "Sauvegarde exportée avec succès !",
    toastReminderAdded: "Rappel programmé",
    toastReset: "Application réinitialisée",
    toastDeleted: "Entrée supprimée",
    distTop: "Top (8-10)",
    distPos: "Positif (6-7)",
    distNeu: "Neutre (4-5)",
    distDiff: "Difficile (1-3)",
    weekdays: ['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi', 'Dimanche'],
    noData: "Pas de données",
    testNotifBtn: "Tester le rappel d'humeur quotidien",
    testStreakNotifBtn: "Tester l'alerte série (18h)",
    streakAlertToggle: "Rappel de série à risque (18h)",
    streakAlertSubtitle: "Alerte 18 heures après votre dernière entrée si aucune autre n'a été ajoutée",
    dailyActivityTitle: "Activité quotidienne (24h)",
    dailyActivitySubtitle: "Heures de saisie pour repérer vos habitudes",
    peakHourLabel: "Pic d'activité",
    heatLess: "Moins",
    heatMore: "Plus",
    logsShort: "saisies",
    tapHourHint: "Touchez ou survolez un secteur horaire",
    spiderTitle: "Diagramme araignée (Équilibre)",
    spiderSubtitle: "Score moyen sur 10 par axe",
    spiderDimWeekdays: "Semaine",
    spiderDimActivity: "Activité",
    spiderDimPlace: "Lieu",
    spiderDimPeople: "Entourage",
    spiderMinAxes: "Au moins 3 éléments distincts requis pour afficher le radar",
    spiderTopAxis: "Meilleur axe",
    statsTabRadar: "Radar & Activité",
    statsTabBars: "Diagrammes",
    statsTabCalendar: "Calendrier",
    statsTabPredictions: "Prédictions",
    summary7dTitle: "Aperçu sur 7 jours",
    languageLabel: "Langue",
    themeLabel: "Thème",
    systemAuto: "Auto (Android)",
    themeLight: "Clair",
    themeDark: "Sombre",
    weeklyBackupToggle: "Rappel de sauvegarde hebdo (7j)",
    weeklyBackupSubtitle: "Rappel chaque semaine pour exporter une sauvegarde hors ligne",
    weeklyBackupPausedSubtitle: "En pause tant que la sauvegarde auto hors ligne est activée",
    testWeeklyBackupBtn: "Tester le rappel sauvegarde (7j)",
    autoBackupToggle: "Sauvegarde auto hors ligne",
    autoBackupSubtitle: "Copie silencieuse JSON & CSV par jour si nouveautés (zéro Internet, zéro accès étendu aux fichiers)",
    autoBackupDestLabel: "Dossier",
    autoBackupFormats: "JSON + CSV",
    autoBackupLastLabel: "Dernière copie",
    autoBackupNever: "Pas encore effectuée",
    autoBackupNowBtn: "Sauvegarder maintenant",
    toastAutoBackupDone: "Sauvegarde auto mise à jour dans Downloads/MoodTrack",
    toastAutoBackupEmpty: "Ajoutez au moins une saisie avant de sauvegarder",
    privacyPolicyBtn: "Politique de confidentialité",
    fontCreditsTitle: "Polices intégrées",
    calendarTitle: "Calendrier mensuel",
    calendarSubtitle: "Vue d'ensemble selon l'humeur principale du jour",
    calendarShortDays: ['L', 'M', 'M', 'J', 'V', 'S', 'D'],
    calendarLoggedDays: "j saisis",
    calendarEmptyMonth: "Aucune humeur enregistrée ce mois-ci",
    calendarTapHint: "Touchez un jour pour voir la moyenne et le détail",
    calendarPrimaryMood: "Humeur principale",
    calendarDayMean: "Moyenne",
    calendarNoEntriesDay: "Aucune humeur enregistrée ce jour-là",
    calendarEntriesShort: "entrée(s)",
    contextCombosTitle: "Contextes combinés (Qui · Quoi · Où)",
    contextCompareLabel: "Comparaison automatique",
    contextCompareCustom: "Comparaison personnalisée",
    contextCompareReset: "Réinitialiser",
    contextCompareHint: "Touchez un contexte ci-dessous pour le comparer au meilleur",
    contextNeedMore: "Enregistrez au moins 2 contextes distincts (qui, quoi, où) pour comparer vos combinaisons.",
    contextShowAll: "Tout voir",
    contextShowLess: "Réduire",
    notesCorrelationsTitle: "Corrélations Notes & Contextes (hors ligne)",
    notesRecurringEmpty: "Vos mots-clés récurrents apparaîtront ici dès qu'un thème reviendra dans au moins 2 notes.",
    notesAddMoreHint: "Ajoutez des notes lors de vos saisies pour relier vos mots-clés à vos contextes.",
    notesBrightestLabel: "Note la plus positive",
    notesToughestLabel: "Note la plus difficile",
    notesOftenWith: "Souvent avec",
    correlationsModeAbsolute: "Absolu",
    correlationsModeWeighted: "Pondéré",
    correlationsModeHintAbsolute: "Moyennes arithmétiques pures — chaque saisie a le même poids.",
    correlationsModeHintWeighted: "Pondère score, fréquence et récence pour éviter qu'un cas isolé éclipse vos habitudes récentes.",
    correlationsWeightedBaseline: "Base pondérée",
    correlationsRawShort: "brut",
    correlationsWeightedCompareLabel: "Comparaison pondérée auto",
    correlationsWeightedCompareCustom: "Comparaison pondérée perso",
    correlationsLearnMore: "En savoir plus",
    correlationsHideInfo: "Masquer",
    correlationsInfoTitle: "Absolu vs Pondéré — Comment ça marche",
    correlationsInfoAbsTitle: "Absolu",
    correlationsInfoAbsBody: "Moyenne arithmétique pure où chaque saisie a le même poids. Un moment isolé à 10/10 ou 1/10 peut passer 1er ou dernier même s'il n'est arrivé qu'une seule fois.",
    correlationsInfoWgtTitle: "Pondéré",
    correlationsInfoWgtBody: "Combine la note, la fréquence d'apparition et la récence (les jours récents pèsent plus lourd). Les pics isolés restent proches de votre moyenne de base, mettant en avant vos habitudes et tendances récentes.",
    correlationsInfoExample: "Exemple : une seule saisie à 1/10 pèse moins dans le classement qu'une situation à 3.8/10 vécue 12 fois cette semaine.",
    predictionsTitle: "Prédictions",
    predictionsSubtitle: "7 prochains jours · selon votre historique qui, où, quoi",
    predictionsOfflineBadge: "7j hors ligne",
    predictionsNeedMore: "Enregistrez au moins 5 saisies sur différents jours et contextes (qui, où, quoi) pour débloquer les prédictions hors ligne.",
    predictionsLoggedShort: "saisies",
    predictionsStripLabel: "Tendance des 7 prochains jours",
    predictionsWatchHeader: "Jours à surveiller",
    predictionsSteadyTitle: "Semaine plutôt sereine",
    predictionsSteadyBody: "Aucun schéma récurrent de baisse d'humeur détecté pour les 7 prochains jours.",
    predictionsConfLow: "Confiance faible",
    predictionsConfMed: "Confiance moyenne",
    predictionsConfHigh: "Confiance élevée",
    predictionsDriversLabel: "Contextes déclencheurs récurrents",
    predictionsHelpsMost: "Point d'appui",
    predictionsDayNoData: "Pas encore assez de saisies ce jour de la semaine.",
    predictionsDaySteady: "Habituellement stable",
    guidePillLabel: "Guide",
    guideButtonDesc: "Guide de l'application et confidentialité",
    guideDialogTitle: "Comment utiliser MoodTrack",
    guideDialogSubtitle: "Tout fonctionne 100 % hors ligne sur votre appareil.",
    guideLogTitle: "1. Saisie (Bilan & événements passés)",
    guideLogBody: "Choisissez votre humeur de 1 à 10, indiquez le lieu, l'entourage et l'activité, puis ajoutez une note optionnelle. Touchez Maintenant pour saisir une date et une heure passées.",
    guideStatsTitle: "2. Stats (Graphiques, Corrélations & Prédictions)",
    guideStatsBody: "Filtrez par période et consultez votre badge Série ou l'Aperçu 7 jours. Explorez Radar & Activité 24h, Diagrammes, Calendrier mensuel, Corrélations Absolu vs Pondéré (dont mots-clés et contextes combinés) et Prédictions 7j hors ligne.",
    guideHistoryTitle: "3. Historique (Chronologie & Flèches)",
    guideHistoryBody: "Regroupez vos entrées par Tout, Jour ou Semaine et gérez vos saisies. Les flèches comparent chaque entrée à la précédente (hausse/baisse dès 2 points d'écart, stable entre -1 et +1).",
    guideSettingsTitle: "4. Réglages, Rappels & Sauvegardes",
    guideSettingsBody: "Personnalisez humeurs et tags, langue FR/EN, thème, alarmes quotidiennes, alerte série 18h et rappel sauvegarde 7j. Exportez/restaurez en JSON ou CSV, ou activez la copie auto quotidienne dans Downloads/MoodTrack.",
    guidePrivacyTitle: "5. Confidentialité & Zéro Internet",
    guidePrivacyBody: "Aucun compte, aucune permission réseau et aucun suivi : vos données restent sur votre appareil sauf export manuel ou sauvegarde locale dans Downloads/MoodTrack.",
    tutorialReplayBtn: "Revoir le tutoriel",
    tutorialOf: "sur",
    tutorialStepPrefix: "Étape",
    tutorialBtnNext: "Suivant",
    tutorialBtnFinish: "Terminer",
    tutorialBtnSkip: "Passer",
    tutorialStep1Title: "Guide & Confidentialité",
    tutorialStep1Body: "Découvrez le mode d'emploi complet de l'application et notre politique de confidentialité. Touchez le bouton d'information éclairé ci-dessus pour ouvrir le Guide, ou touchez Passer.",
    tutorialStep1Hint: "Touchez le bouton Guide éclairé pour continuer",
    tutorialStep2Title: "Statistiques & Insights",
    tutorialStep2Body: "Suivez l'évolution de votre humeur en un coup d'œil grâce aux graphiques de tendance, au calendrier mensuel, aux corrélations et aux prédictions 7 jours hors ligne.",
    tutorialStep3Title: "Historique des humeurs",
    tutorialStep3Body: "Parcourez et triez vos saisies enregistrées, consultez vos contextes et suivez les écarts par rapport à l'entrée précédente.",
    tutorialStep4Title: "Réglages & Sauvegardes",
    tutorialStep4Body: "Changez le thème et la langue, configurez vos rappels de notification, gérez vos sauvegardes hors ligne ou relancez ce tutoriel à tout moment.",
  },
  en: {
    appSubtitle: "Mood Tracking & Advanced Analytics",
    sectionMood: "How are you feeling today?",
    sectionPlace: "Where are you?",
    sectionPeople: "Who are you with?",
    sectionActivity: "What are you doing?",
    sectionDateTime: "Date & Time",
    now: "Now",
    pastEvent: "Past event",
    customDateLabel: "Select a past date and time:",
    pickDate: "Pick Date",
    pickTime: "Pick Time",
    sectionNote: "Personal Note (optional)",
    notePlaceholder: "Write a short note about this moment...",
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
    streakCurrent: "Current streak",
    streakBest: "Personal record",
    streakTotalDays: "Active days",
    streakLoggedToday: "Checked in today",
    streakNotLoggedToday: "Not logged yet today",
    streakLogNow: "Log mood now",
    btnClose: "Close",
    splashInitializing: "Preparing your journal…",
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
    avgPrefix: "Avg",
    deleteEntry: "Delete entry",
    remindersTitle: "Reminders & Notifications",
    dailyRemindersToggle: "Daily mood reminders",
    remindersSubtitle: "Set daily alarms to complete your check-in",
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
    hintMoodName: "Name",
    hintPlace: "Location name",
    hintPeople: "Companion name",
    hintActivity: "Activity name",
    githubLink: "View GitHub Project",
    updateCheckBtn: "Check for Updates",
    updateDialogTitle: "Check for Updates",
    updateCurrentVersionLabel: "Current installed version",
    updateOfflineNoteTitle: "100% Offline Check",
    updateOfflineNoteBody: "MoodTrack has no internet permission and never connects in the background. Open GitHub Latest Releases in your browser to compare versions safely.",
    updateHowToTitle: "How to update if a newer version exists",
    updateHowToStep1: "1. Compare the latest release tag on GitHub with your installed version (v{version}).",
    updateHowToStep2: "2. If a newer release is available, download its .apk asset and open it to update in place.",
    updateHowToStep3: "3. Your mood entries and preferences stay intact (exporting a JSON backup beforehand is optional).",
    updateOpenReleasesBtn: "Open Latest Releases",
    tabEntry: "Log",
    tabStats: "Stats",
    tabHistory: "History",
    tabSettings: "Settings",
    toastSaved: "Mood saved successfully!",
    toastImported: "Backup restored successfully!",
    toastImportError: "Invalid or unreadable backup file",
    toastExported: "Backup exported successfully!",
    toastReminderAdded: "Reminder scheduled",
    toastReset: "Application data reset",
    toastDeleted: "Entry deleted",
    distTop: "Top (8-10)",
    distPos: "Positive (6-7)",
    distNeu: "Neutral (4-5)",
    distDiff: "Difficult (1-3)",
    weekdays: ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
    noData: "No data",
    testNotifBtn: "Test Daily Mood Reminder",
    testStreakNotifBtn: "Test Streak Alert (18h)",
    streakAlertToggle: "Streak-risk reminder (18h)",
    streakAlertSubtitle: "Alert 18 hours after your latest entry if none was logged since",
    dailyActivityTitle: "Daily Activity Heat Map (24h)",
    dailyActivitySubtitle: "When you log moods across the day",
    peakHourLabel: "Peak habit",
    heatLess: "Less",
    heatMore: "More",
    logsShort: "logs",
    tapHourHint: "Tap or hover any hour slice",
    spiderTitle: "Mood Balance Radar",
    spiderSubtitle: "Average score out of 10 per axis",
    spiderDimWeekdays: "Weekdays",
    spiderDimActivity: "Activity",
    spiderDimPlace: "Location",
    spiderDimPeople: "Companion",
    spiderMinAxes: "At least 3 distinct items required to plot the spider chart",
    spiderTopAxis: "Top axis",
    statsTabRadar: "Radar & Activity",
    statsTabBars: "Bar Charts",
    statsTabCalendar: "Calendar",
    statsTabPredictions: "Predictions",
    summary7dTitle: "7-Day Summary",
    languageLabel: "Language",
    themeLabel: "Theme",
    systemAuto: "Auto (Android)",
    themeLight: "Light",
    themeDark: "Dark",
    weeklyBackupToggle: "Weekly backup reminder (7d)",
    weeklyBackupSubtitle: "Reminder every week to export a manual offline backup",
    weeklyBackupPausedSubtitle: "Paused while automatic offline backup is enabled",
    testWeeklyBackupBtn: "Test Weekly Backup Alert (7d)",
    autoBackupToggle: "Automatic offline backup",
    autoBackupSubtitle: "Daily silent JSON & CSV snapshot when new entries exist (no internet, no broad file access)",
    autoBackupDestLabel: "Folder",
    autoBackupFormats: "JSON + CSV",
    autoBackupLastLabel: "Last backup",
    autoBackupNever: "Not yet backed up",
    autoBackupNowBtn: "Back up now",
    toastAutoBackupDone: "Auto backup updated in Downloads/MoodTrack",
    toastAutoBackupEmpty: "Log at least one entry before backing up",
    privacyPolicyBtn: "Privacy Policy",
    fontCreditsTitle: "Bundled Fonts",
    calendarTitle: "Monthly Mood Calendar",
    calendarSubtitle: "At-a-glance overview by primary daily mood",
    calendarShortDays: ['M', 'T', 'W', 'T', 'F', 'S', 'S'],
    calendarLoggedDays: "logged days",
    calendarEmptyMonth: "No moods logged for this month",
    calendarTapHint: "Tap a day to see its mean and entries",
    calendarPrimaryMood: "Primary mood",
    calendarDayMean: "Mean",
    calendarNoEntriesDay: "No moods logged on this day",
    calendarEntriesShort: "entry(ies)",
    contextCombosTitle: "Combined Contexts (Who · What · Where)",
    contextCompareLabel: "Auto Comparison",
    contextCompareCustom: "Custom Comparison",
    contextCompareReset: "Reset",
    contextCompareHint: "Tap any context below to compare it against your best",
    contextNeedMore: "Log at least 2 distinct multi-tag contexts (who, what, where) to compare combinations.",
    contextShowAll: "Show all",
    contextShowLess: "Show less",
    notesCorrelationsTitle: "Notes & Context Correlations (Offline)",
    notesRecurringEmpty: "Recurring note keywords will appear here once a word repeats across 2+ entries.",
    notesAddMoreHint: "Add personal notes when logging moods to link words with your contexts.",
    notesBrightestLabel: "Highest noted moment",
    notesToughestLabel: "Lowest noted moment",
    notesOftenWith: "Often with",
    correlationsModeAbsolute: "Absolute",
    correlationsModeWeighted: "Weighted",
    correlationsModeHintAbsolute: "Pure arithmetic averages — every entry counts equally.",
    correlationsModeHintWeighted: "Balances score, frequency & recent days so 1-off spikes don't overshadow recurring patterns.",
    correlationsWeightedBaseline: "Weighted baseline",
    correlationsRawShort: "raw",
    correlationsWeightedCompareLabel: "Weighted Auto Comparison",
    correlationsWeightedCompareCustom: "Weighted Custom Comparison",
    correlationsLearnMore: "Learn more",
    correlationsHideInfo: "Hide",
    correlationsInfoTitle: "Absolute vs Weighted — How it works",
    correlationsInfoAbsTitle: "Absolute",
    correlationsInfoAbsBody: "Pure simple mean where every entry counts equally. A single 10/10 or 1/10 moment can become your #1 best or worst context even if it only happened once.",
    correlationsInfoWgtTitle: "Weighted",
    correlationsInfoWgtBody: "Combines score, repetition count, and recency (recent days carry more weight than older weeks). Rare 1-time spikes stay closer to your baseline so common habits and recent recurring trends stand out.",
    correlationsInfoExample: "Example: One isolated 1/10 entry has less ranking impact than a 3.8/10 situation repeated 12 times this week.",
    predictionsTitle: "Predictions",
    predictionsSubtitle: "Next 7 days · based on your who, where & what history",
    predictionsOfflineBadge: "7d offline",
    predictionsNeedMore: "Log at least 5 entries across different days and contexts (who, where, what) to unlock offline mood predictions.",
    predictionsLoggedShort: "logged",
    predictionsStripLabel: "Next 7 days outlook",
    predictionsWatchHeader: "Days to watch",
    predictionsSteadyTitle: "Steady outlook ahead",
    predictionsSteadyBody: "No recurring low-mood context patterns detected for the next 7 days.",
    predictionsConfLow: "Low confidence",
    predictionsConfMed: "Medium confidence",
    predictionsConfHigh: "High confidence",
    predictionsDriversLabel: "Recurring context triggers",
    predictionsHelpsMost: "Helps most",
    predictionsDayNoData: "Not enough logs on this weekday yet.",
    predictionsDaySteady: "Typically steady",
    guidePillLabel: "Guide",
    guideButtonDesc: "App guide and privacy",
    guideDialogTitle: "How to use MoodTrack",
    guideDialogSubtitle: "Everything runs 100% offline on your device.",
    guideLogTitle: "1. Log (Daily Check-in & Past Events)",
    guideLogBody: "Pick your 1–10 mood, tag where you are, who you are with, and what you are doing, then add an optional note. Tap Now to switch to a past date and time anytime.",
    guideStatsTitle: "2. Stats (Charts, Insights & Predictions)",
    guideStatsBody: "Filter by period and open your Streak badge or 7-Day Summary. Explore Radar & 24h Heat Map, Bar Charts, Monthly Calendar, Absolute vs. Weighted Correlations (including note keywords and combined contexts), and 7-day Offline Predictions.",
    guideHistoryTitle: "3. History (Timeline & Entry Arrows)",
    guideHistoryBody: "Group entries by All, Day, or Week, review tags or delete items. Arrows compare each entry to the single one right before it (up/down for a 2+ point shift, steady within ±1).",
    guideSettingsTitle: "4. Settings, Reminders & Offline Backups",
    guideSettingsBody: "Customize moods and tags, EN/FR language, theme, daily alarms, 18h streak-risk alerts, and 7-day backup reminders. Export/restore JSON or CSV manually, or opt in to silent daily auto-backup in Downloads/MoodTrack.",
    guidePrivacyTitle: "5. Privacy & Offline Guarantee",
    guidePrivacyBody: "No account, no internet permission, and no cloud tracking: your journal never leaves your device unless you export or enable local Downloads/MoodTrack backups.",
    tutorialReplayBtn: "Replay App Tour",
    tutorialOf: "of",
    tutorialStepPrefix: "Step",
    tutorialBtnNext: "Next",
    tutorialBtnFinish: "Done",
    tutorialBtnSkip: "Skip",
    tutorialStep1Title: "App Guide & Privacy",
    tutorialStep1Body: "Explore how every feature works and check our offline Privacy Policy. Tap the highlighted information button above to open the Guide, or tap Skip.",
    tutorialStep1Hint: "Tap the highlighted Guide button to continue",
    tutorialStep2Title: "Stats & Insights",
    tutorialStep2Body: "Track your mood trends at a glance with interactive charts, a monthly calendar, pattern insights, and 7-day offline predictions.",
    tutorialStep3Title: "Mood History",
    tutorialStep3Body: "Browse and sort your logged entries, inspect context tags, and track score shifts compared to your previous check-in.",
    tutorialStep4Title: "Settings & Backups",
    tutorialStep4Body: "Switch theme and language, configure notification reminders, manage offline backups, or replay this tutorial anytime.",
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

export function localizeEntry(entry: MoodEntry, lang: Language): MoodEntry {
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
  versionName: typeof __APP_VERSION_NAME__ !== 'undefined' ? __APP_VERSION_NAME__ : '1.1.0',
  versionCode: typeof __APP_VERSION_CODE__ !== 'undefined' ? __APP_VERSION_CODE__ : 11,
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
  weeklyBackupAlerts: true,
  soundEnabled: true,
  vibrateEnabled: true,
};

export const INITIAL_AUTO_BACKUP_SETTINGS: AutoBackupSettings = {
  enabled: false,
  lastBackupAt: null,
  lastDataModifiedAt: null,
};

// Sample local mood entries:
// { id, date: ISO, score: 1-10, place, people, activity, note }
const now = new Date();
const tMinus = (hours: number) => now.getTime() - 1000 * 60 * 60 * hours;

export const INITIAL_MOOD_ENTRIES: MoodEntry[] = [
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
    id: tMinus(28),
    date: new Date(tMinus(28)).toISOString(),
    score: 7,
    place: 'Travail',
    people: 'Collègues',
    activity: 'Travail',
    note: 'Bonne journée productive avec l équipe.',
  },
  {
    id: tMinus(52),
    date: new Date(tMinus(52)).toISOString(),
    score: 9,
    place: 'Extérieur',
    people: 'Amis',
    activity: 'Sport',
    note: 'Footing en forêt et soleil d automne.',
  },
  {
    id: tMinus(76),
    date: new Date(tMinus(76)).toISOString(),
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
