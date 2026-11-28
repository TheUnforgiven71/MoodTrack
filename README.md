# MoodTrack (Android)

[English](#-english) | [Français](#-français)

---

## 🇬🇧 English

**MoodTrack** is a privacy-first, **100% offline** mood tracking and personal analytics Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

### What's New in v1.0.9

- **Opt-In Offline Auto Backup (`Downloads/MoodTrack`)**: Daily silent dirty-checked backup (`AutoBackupManager` & `AutoBackupWorker`) writing both `moodtrack_auto_backup.json` and `moodtrack_auto_history.csv` via scoped `MediaStore` (`Downloads/MoodTrack` on Android 10+, zero `INTERNET` or broad file permissions), with on-demand *"Back up now"*, timestamp status, and automatic pausing/restoring of the 7-day weekly backup reminder.
- **Startup Splash & Room SQLite Pre-Warming**: Branded startup splash sequence that pre-warms Room database connections and DAO queries on `Dispatchers.IO` for snappy first interaction.
- **Interactive Header Streak Dialog**: Moved *Personal Record* out of the compact header badge into a tappable *Streak & Regularity* dialog displaying *Current Streak*, *Personal Record*, *Active Days*, today's check-in state, and a quick *"Log mood now"* action.
- **History & Preview Optimizations**: Pre-computed `Map` lookups for `HistoryScreen` badges, resume-synced backup timestamps in *Settings*, responsive full-viewport Material 3 web preview with `localStorage` persistence, and unused asset/code cleanup.
- **Builds on v1.0.8**: *Weighted vs Absolute Correlations*, *Offline 7-Day Predictions*, *5 Dedicated Stats Tabs*, and *History 3-Entry Trend Arrows*.

See [CHANGELOG.md](CHANGELOG.md) for the full release notes.

### Capabilities & Features

- **Fast & Flexible Mood Logging**
  - **1–10 Mood Grid**: Visual emoji scale from *Terrible (1)* to *Awesome (10)*.
  - **Context Tags (with Icons)**: Track **Where** (*Home, Work, Outdoors, Transit, Café / Diner*), **Who** (*Alone, Family, Friends, Partner, Colleagues*), and **What** (*Work, Meals, Rest, Sports, Hobbies, Tasks, Walk, Other / Misc*).
  - **Custom Date & Time**: Log events happening right now or backdate past moments with native date & time pickers.
  - **Optional Notes**: Add personal reflections to any entry.
- **Analytics & Insights Dashboard**
  - **7-Day Pattern Summary**: Compact on-device digest summarizing recent trends, stability, and top contextual highlights.
  - **Timeframe Filters**: Analyze *Today*, *This Week*, *This Month*, *Last 30 Days*, *All Time*, or a *Custom Date Range*.
  - **Evolution Chart**: Interactive mood curve opening on *Latest entries* by default, with switching to *By Day* or *By Week*, plus quick access to your latest recorded mood.
  - **Header Streak Badge & Details Dialog**: Compact current-streak pill in the *Stats* header opening a *Streak & Regularity* dialog with *Current Streak*, *Personal Record*, *Active Days*, and today's check-in shortcut.
  - **5 Dedicated Statistics Tabs**:
    - **Radar & Activity**: Interactive *Mood Balance Radar* across weekdays/activities/locations/companions alongside the *24-Hour Daily Activity Heat Map*.
    - **Bar Charts**: *Mood Distribution* donut breakdown and *Mood by Day of the Week*.
    - **Calendar**: Color-coded *Monthly Mood Calendar* (`8–10`, `6–7`, `4–5`, `1–3`) with tap-to-inspect daily mean and entry list.
    - **Predictions**: 7-day offline forecast analyzing recurring *who, where & what* patterns to flag days to watch and top stabilizing contexts.
    - **Correlations & Insights**: Activity/Location/Companion rankings, *Combined Contexts (`Who · What · Where`)* comparison, and *Notes & Context Correlations*, with an **Absolute vs Weighted** toggle and *Learn more* guide.
- **Timeline History**
  - View all entries or group them **By Day** / **By Week** with group averages and a **3-entry trend arrow** (`↑`, `→`, `↓`) beneath each mood score badge.
  - Entries logged using a custom past date/time are highlighted with a **History** clock icon next to their timestamp.
- **Smart Offline Reminders & Privacy**
  - Reliable `AlarmManager` exact alarms (`BOOT_COMPLETED`, app-update, and time-change safe) that still fire when the app is closed from recents.
  - **18-Hour Streak-Risk Reminder**: Optional alert (togglable inside *Reminders & Notifications*) fired 18 hours after your latest entry if you haven't logged yet, automatically reset whenever a new entry is saved.
  - **Weekly Backup Reminder (7d)**: Optional weekly alert prompting a manual JSON/CSV offline export (automatically paused while offline auto-backup is active).
  - Scheduled notifications strictly follow the **in-app language** setting across all Android versions (including Android 8–12).
  - **Lock-Screen Privacy (`VISIBILITY_PRIVATE`)**: Respects Android's system privacy setting—automatically hides notification content on a secured lock screen when *Hide sensitive notification content* is enabled.
- **Customization, Privacy & Backup / Restore**
  - Add or remove custom moods, places, companions, and activities.
  - Switch between **Auto (Android)**, **FR 🇫🇷**, and **EN 🇬🇧**, and **Auto / Light / Dark** themes.
  - **Complete Backup (JSON)**, **History Only Backup (CSV)**, and **Opt-In Daily Offline Auto Backup** to scoped `Downloads/MoodTrack` (with **Bilingual Backup Normalization** between English and French).
  - **Privacy Policy & Font Credits**: Built-in offline Privacy Policy, Fair Use notice, and bundled font author attributions in *Settings*.

### Privacy & Minimum Specifications

- **Zero Internet Permission & Cloud Backup Disabled**: MoodTrack requests no `INTERNET`, `ACCESS_NETWORK_STATE`, or broad external-storage permissions and sets `android:allowBackup="false"` in `AndroidManifest.xml`. Your data never leaves your device.
- **Minimum Android Version**: Android 8.0 Oreo (API 26) — Targets Android 15 (API 35).
- **Recommended Screen**: ≥ 320 dp width (standard smartphones & tablets).

---

## 🇫🇷 Français

**MoodTrack** est une application Android de suivi d'humeur et d'analyses personnelles **100 % hors ligne** et respectueuse de votre vie privée, conçue en **Kotlin**, **Jetpack Compose (Material 3)** et **Room SQLite**.

### Nouveautés de la v1.0.9

- **Sauvegarde auto hors ligne optionnelle (`Downloads/MoodTrack`)** : Vérification quotidienne silencieuse (`AutoBackupManager` & `AutoBackupWorker`) écrivant `moodtrack_auto_backup.json` et `moodtrack_auto_history.csv` dans le dossier scopé `Downloads/MoodTrack` (MediaStore Android 10+, sans permission Internet ni accès étendu aux fichiers), avec bouton *« Sauvegarder maintenant »*, horodatage et mise en pause automatique du rappel hebdomadaire (7j).
- **Écran de démarrage & pré-chargement Room SQLite** : Séquence de lancement avec logo MoodTrack pré-chauffant la base SQLite et le DAO sur `Dispatchers.IO` pour une première interaction instantanée.
- **Dialogue interactif Régularité & Série** : Le badge de série dans l'en-tête *Stats* reste compact et ouvre au toucher un dialogue complet affichant *Série en cours*, *Record personnel*, *Jours actifs*, statut du jour et raccourci *« Saisir maintenant »*.
- **Optimisations & Aperçu web responsive** : Indexation `Map` sur *Historique*, synchronisation de l'horodatage de sauvegarde au retour sur *Réglages*, aperçu web Material 3 adaptatif avec persistance `localStorage` et suppression des fichiers inutilisés.
- **Et toujours les nouveautés v1.0.8** : Mode *Pondéré vs Absolu*, *Prédictions sur 7 jours hors ligne*, *5 onglets Statistiques* et *flèches de tendance* dans l'Historique.

Consultez [CHANGELOG.md](CHANGELOG.md) pour l'historique détaillé des changements.

### Fonctionnalités & Possibilités

- **Saisie rapide et complète**
  - **Grille d'humeur 1–10** : Échelle visuelle avec émojis de *Très mal (1)* à *Au top (10)*.
  - **Contexte illustré par icônes** : Renseignez **Où** (*Maison, Travail, Extérieur, Transports, Café / Resto*), **Avec qui** (*Seul(e), Famille, Amis, Partenaire, Collègues*) et **Activité** (*Travail, Repas, Repos, Sport, Loisirs, Tâches, Balade, Divers/Autres*).
  - **Date & Heure personnalisées** : Enregistrez un moment présent ou antidaté via les sélecteurs natifs de date et d'heure.
  - **Notes personnelles** : Ajoutez librement un commentaire sur votre ressenti.
- **Tableau de bord Statistiques & Corrélations**
  - **Aperçu sur 7 jours** : Synthèse locale de votre semaine (tendance, régularité et facteurs marquants).
  - **Filtres temporels** : Analysez *Aujourd'hui*, *Cette semaine*, *Ce mois-ci*, *30 derniers jours*, *Toutes les données* ou une *Plage personnalisée*.
  - **Graphique d'évolution** : Courbe interactive ouverte par défaut sur *Récents*, avec bascule *Par jour* ou *Par semaine* et aperçu du dernier état enregistré.
  - **Régularité & Série** : Badge compact dans l'en-tête *Stats* ouvrant un dialogue avec série en cours, record personnel, jours actifs et statut du jour.
  - **5 onglets Statistiques dédiés** :
    - **Radar & Activité** : *Diagramme araignée (Équilibre)* multi-axes et *Activité quotidienne (24h)*.
    - **Diagrammes** : *Répartition des humeurs* et *Humeur par Jour de la Semaine*.
    - **Calendrier** : *Calendrier mensuel* coloré par humeur principale avec inspection détaillée d'un jour.
    - **Prédictions** : Tendances locales sur 7 jours repérant les journées à surveiller selon vos schémas *qui, où, quoi*.
    - **Corrélations & Insights** : Classements par activité, lieu et entourage, *Contextes combinés (`Qui · Quoi · Où`)* et *Corrélations Notes & Contextes* avec mode **Absolu / Pondéré**.
- **Historique détaillé**
  - Consultez toutes vos entrées ou regroupez-les **Par jour** / **Par semaine** avec la moyenne associée et une **flèche de tendance** (`↑`, `→`, `↓`) comparant chaque saisie aux 3 précédentes.
  - Les entrées saisies avec une **date/heure personnalisée** affichent l'icône **Historique** à côté de l'horodatage.
- **Rappels hors ligne & Confidentialité**
  - Alarmes exactes via `AlarmManager` (résistantes au redémarrage, aux mises à jour et aux changements d'heure), fonctionnelles même lorsque l'application est fermée des récents.
  - **Rappel de série à risque (18h)** : Alerte optionnelle déclenchée 18 heures après votre dernière entrée si aucune nouvelle saisie n'a été enregistrée entre-temps.
  - **Rappel de sauvegarde hebdo (7j)** : Alerte optionnelle chaque semaine pour exporter une sauvegarde JSON ou CSV hors ligne (automatiquement mise en pause lorsque la sauvegarde auto hors ligne est active).
  - Les notifications programmées respectent la **langue choisie dans l'application** sur toutes les versions d'Android (y compris Android 8 à 12).
  - **Confidentialité sur écran verrouillé (`VISIBILITY_PRIVATE`)** : Suit les réglages système Android.
- **Personnalisation, Confidentialité & Sauvegarde / Restauration**
  - Ajoutez ou supprimez vos propres humeurs, lieux, accompagnants et activités.
  - Choix de la langue (**Auto**, **FR 🇫🇷**, **EN 🇬🇧**) et du thème (**Auto**, **Clair**, **Sombre**).
  - **Sauvegarde complète (JSON)**, **historique seul (CSV)** et **sauvegarde auto quotidienne hors ligne** vers `Downloads/MoodTrack` avec traduction et migration automatiques entre français et anglais.
  - **Politique de confidentialité & Crédits des polices** intégrés dans *Réglages*.

### Confidentialité & Prérequis

- **Aucune permission réseau & zéro cloud** : L'application ne demande ni `INTERNET`, ni `ACCESS_NETWORK_STATE`, ni accès complet aux fichiers, et désactive la sauvegarde cloud Android (`android:allowBackup="false"`). Aucune donnée ne quitte votre téléphone.
- **Version Android minimale** : Android 8.0 Oreo (API 26) — Cible Android 15 (API 35).

---

## 🛠️ Building & GitHub Actions / Compilation & Secrets GitHub

### Local Build / Compilation locale
Anyone can build an APK locally without private signing keys using Gradle 9.9.2+ (or Android Studio). GitHub Actions automatically provisions the latest stable Gradle release (`current`):
```bash
gradle assembleRelease
```

### Signed Release Publishing via GitHub Repository Secrets
To build and publish officially signed Release APKs (`MoodTrack_<version>.apk`) on GitHub Actions, configure these **4 Repository Secrets** (**Settings → Secrets and variables → Actions → Repository secrets**):

| Secret Name | Description |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded PKCS12 `.p12` signing keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias |
| `KEY_PASSWORD` | Signing key password |

Push a version tag (e.g. `git tag v1.0.9 && git push origin v1.0.9`) or trigger **Publish GitHub Release** manually from the **Actions** tab to compile from source and automatically attach `MoodTrack_<version>.apk` to a GitHub Release (no debug APKs are released publicly).
