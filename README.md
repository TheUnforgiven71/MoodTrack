# MoodTrack (Android)

[English](#-english) | [Français](#-français)

---

## 🇬🇧 English

**MoodTrack** is a privacy-first, **100% offline** mood tracking and personal analytics Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

### What's New in v1.0.6

- **Monthly Mood Calendar**: At-a-glance monthly overview placed between *Streak & Regularity* and the analytics tabs, color-coded by each day's primary recorded mood with tap-to-inspect daily mean and individual entries.
- **7-Day Offline Pattern Summary**: Deterministic on-device weekly summary card at the top of *Stats*.
- **Radar & Activity vs Bar Charts Tabs**: Split statistics into **Radar & Activity** (*Mood Balance Spider Chart* + *24-Hour Daily Activity Heat Map*) and **Bar Charts** (*Distribution*, *Weekdays*, *Correlations*).
- **Weekly Backup Reminder (7d)**: Optional weekly notification via `AlarmManager` reminding you to export a manual offline JSON/CSV backup.
- **Bundled Typography & 100% Offline Guarantee**: Embedded `Plus Jakarta Sans` & `JetBrains Mono` locally, removed all network permissions, and added a dedicated **Privacy Policy & Fair Use** screen in *Settings*.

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
  - **Streak & Regularity**: Current daily streak and all-time personal record.
  - **Monthly Mood Calendar**: Color-coded calendar by primary daily mood (`8–10`, `6–7`, `4–5`, `1–3`) with tap-to-inspect daily mean and entry list.
  - **Radar & Activity Tab**: Interactive *Mood Balance Radar* across weekdays/activities/locations/companions alongside the *24-Hour Daily Activity Heat Map*.
  - **Bar Charts Tab**: *Mood Distribution*, *Mood by Day of the Week*, and *Correlations* across activities, locations, and companions.
- **Timeline History**
  - View all entries or group them **By Day** / **By Week** with group averages.
  - Entries logged using a custom past date/time are highlighted with a **History** clock icon next to their timestamp.
- **Smart Offline Reminders & Privacy**
  - Reliable `AlarmManager` exact alarms (`BOOT_COMPLETED`, app-update, and time-change safe) that still fire when the app is closed from recents.
  - **18-Hour Streak-Risk Reminder**: Optional alert (togglable inside *Reminders & Notifications*) fired 18 hours after your latest entry if you haven't logged yet, automatically reset whenever a new entry is saved.
  - **Weekly Backup Reminder (7d)**: Optional weekly alert prompting a manual JSON/CSV offline export.
  - Scheduled notifications strictly follow the **in-app language** setting across all Android versions (including Android 8–12).
  - **Lock-Screen Privacy (`VISIBILITY_PRIVATE`)**: Respects Android's system privacy setting—automatically hides notification content on a secured lock screen when *Hide sensitive notification content* is enabled.
- **Customization, Privacy & Backup / Restore**
  - Add or remove custom moods, places, companions, and activities.
  - Switch between **Auto (Android)**, **FR 🇫🇷**, and **EN 🇬🇧**, and **Auto / Light / Dark** themes.
  - **Complete Backup (JSON)** & **History Only Backup (CSV)** with **Bilingual Backup Normalization** between English and French.
  - **Privacy Policy & Font Credits**: Built-in offline Privacy Policy, Fair Use notice, and bundled font author attributions in *Settings*.

### Privacy & Minimum Specifications

- **Zero Internet Permission**: MoodTrack requests no `INTERNET` or `ACCESS_NETWORK_STATE` permissions in `AndroidManifest.xml`. Your data never leaves your device.
- **Minimum Android Version**: Android 8.0 Oreo (API 26) — Targets Android 15 (API 35).
- **Recommended Screen**: ≥ 320 dp width (standard smartphones & tablets).

---

## 🇫🇷 Français

**MoodTrack** est une application Android de suivi d'humeur et d'analyses personnelles **100 % hors ligne** et respectueuse de votre vie privée, conçue en **Kotlin**, **Jetpack Compose (Material 3)** et **Room SQLite**.

### Nouveautés de la v1.0.6

- **Calendrier mensuel** : Vue mensuelle placée entre *Régularité & Série* et les onglets statistiques, colorée selon l'humeur principale du jour, avec moyenne du jour et détail des entrées au toucher.
- **Aperçu sur 7 jours** : Résumé hebdomadaire hors ligne affiché en haut de l'onglet *Stats*.
- **Onglets Radar & Activité vs Diagrammes** : Séparation claire entre **Radar & Activité** (*Diagramme araignée d'équilibre* + *Activité quotidienne 24h*) et **Diagrammes** (*Répartition*, *Jours de la semaine*, *Corrélations*).
- **Rappel de sauvegarde hebdo (7j)** : Alerte hebdomadaire via `AlarmManager` pour penser à exporter une sauvegarde JSON ou CSV hors ligne.
- **Polices intégrées & Confidentialité** : Polices `Plus Jakarta Sans` et `JetBrains Mono` embarquées localement, zéro permission réseau et écran dédié **Politique de confidentialité** dans *Réglages*.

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
  - **Régularité & Série** : Suivi du nombre de jours consécutifs et record personnel.
  - **Calendrier mensuel** : Aperçu mensuel coloré par humeur principale avec inspection détaillée d'un jour (moyenne et entrées).
  - **Onglet Radar & Activité** : *Diagramme araignée (Équilibre)* multi-axes et *Activité quotidienne (24h)*.
  - **Onglet Diagrammes** : *Répartition des humeurs*, *Humeur par Jour de la Semaine* et *Corrélations* (activités, lieux, entourage).
- **Historique détaillé**
  - Consultez toutes vos entrées ou regroupez-les **Par jour** / **Par semaine** avec la moyenne associée.
  - Les entrées saisies avec une **date/heure personnalisée** affichent l'icône **Historique** à côté de l'horodatage.
- **Rappels hors ligne & Confidentialité**
  - Alarmes exactes via `AlarmManager` (résistantes au redémarrage, aux mises à jour et aux changements d'heure), fonctionnelles même lorsque l'application est fermée des récents.
  - **Rappel de série à risque (18h)** : Alerte optionnelle déclenchée 18 heures après votre dernière entrée si aucune nouvelle saisie n'a été enregistrée entre-temps.
  - **Rappel de sauvegarde hebdo (7j)** : Alerte optionnelle chaque semaine pour exporter une sauvegarde JSON ou CSV hors ligne.
  - Les notifications programmées respectent la **langue choisie dans l'application** sur toutes les versions d'Android (y compris Android 8 à 12).
  - **Confidentialité sur écran verrouillé (`VISIBILITY_PRIVATE`)** : Suit les réglages système Android.
- **Personnalisation, Confidentialité & Sauvegarde / Restauration**
  - Ajoutez ou supprimez vos propres humeurs, lieux, accompagnants et activités.
  - Choix de la langue (**Auto**, **FR 🇫🇷**, **EN 🇬🇧**) et du thème (**Auto**, **Clair**, **Sombre**).
  - **Sauvegarde complète (JSON)** et **historique seul (CSV)** avec traduction et migration automatiques entre français et anglais.
  - **Politique de confidentialité & Crédits des polices** intégrés dans *Réglages*.

### Confidentialité & Prérequis

- **Aucune permission réseau** : L'application ne demande ni `INTERNET` ni `ACCESS_NETWORK_STATE`. Aucune donnée ne quitte votre téléphone.
- **Version Android minimale** : Android 8.0 Oreo (API 26) — Cible Android 15 (API 35).

---

## 🛠️ Building & GitHub Actions / Compilation & Secrets GitHub

### Local Build / Compilation locale
Anyone can build an APK locally without private signing keys using Gradle 8.10.2 (or Android Studio):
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

Push a version tag (e.g. `git tag v1.0.6 && git push origin v1.0.6`) or trigger **Publish GitHub Release** manually from the **Actions** tab to compile from source and automatically attach `MoodTrack_<version>.apk` to a GitHub Release (no debug APKs are released publicly).
