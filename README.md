# MoodTrack (Android)

[English](#-english) | [Français](#-français)

---

## 🇬🇧 English

**MoodTrack** is a privacy-first, **100% offline** mood tracking and personal analytics Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

### What's New in v1.0.7

- **100% Offline Combined Contexts (`Who · What · Where`)**: Automatically compares multi-tag combinations on-device (*"with X doing Y at Z"* vs *"with X2 doing Y2 at Z2"*) with interactive tap-to-compare in *Bar Charts*.
- **Offline Notes & Context Correlations**: On-device bilingual keyword & sentiment correlation linking recurring words in personal notes with context tags and extreme moments—zero internet required.
- **Privacy & Theme Hardening**: Disabled OS cloud Auto Backup (`android:allowBackup="false"`), moved bundled font credits inside *Privacy Policy*, fixed dark-mode divider contrast, added all 3 notification test buttons, and moved backup export/import onto `Dispatchers.IO`.
- **Builds on v1.0.6**: *Monthly Mood Calendar*, *7-Day Offline Pattern Summary*, *Radar & 24h Heatmap* vs *Bar Charts* tabs, and *Weekly Backup Reminder (7d)*.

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

- **Zero Internet Permission & Cloud Backup Disabled**: MoodTrack requests no `INTERNET` or `ACCESS_NETWORK_STATE` permissions and sets `android:allowBackup="false"` in `AndroidManifest.xml`. Your data never leaves your device.
- **Minimum Android Version**: Android 8.0 Oreo (API 26) — Targets Android 15 (API 35).
- **Recommended Screen**: ≥ 320 dp width (standard smartphones & tablets).

---

## 🇫🇷 Français

**MoodTrack** est une application Android de suivi d'humeur et d'analyses personnelles **100 % hors ligne** et respectueuse de votre vie privée, conçue en **Kotlin**, **Jetpack Compose (Material 3)** et **Room SQLite**.

### Nouveautés de la v1.0.7

- **Contextes combinés 100 % hors ligne (`Qui · Quoi · Où`)** : Compare automatiquement vos combinaisons complètes sur l'appareil (*« avec X en faisant Y à Z »* contre *« avec X2 en faisant Y2 à Z2 »*) avec sélection interactive dans *Diagrammes*.
- **Corrélations Notes & Contextes hors ligne** : Analyse locale bilingue reliant vos mots-clés récurrents et notes personnelles à vos contextes et moments marquants, sans connexion Internet.
- **Confidentialité, thème sombre & performances** : Sauvegarde cloud Android désactivée (`android:allowBackup="false"`), crédits des polices déplacés dans *Politique de confidentialité*, contraste corrigé en mode sombre, 3 boutons de test de notification et imports/exports déportés sur `Dispatchers.IO`.
- **Et toujours les nouveautés v1.0.6** : *Calendrier mensuel*, *Aperçu sur 7 jours*, onglets *Radar & Activité* / *Diagrammes* et *Rappel de sauvegarde hebdo (7j)*.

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

- **Aucune permission réseau & zéro cloud** : L'application ne demande ni `INTERNET` ni `ACCESS_NETWORK_STATE`, et désactive la sauvegarde cloud Android (`android:allowBackup="false"`). Aucune donnée ne quitte votre téléphone.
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

Push a version tag (e.g. `git tag v1.0.7 && git push origin v1.0.7`) or trigger **Publish GitHub Release** manually from the **Actions** tab to compile from source and automatically attach `MoodTrack_<version>.apk` to a GitHub Release (no debug APKs are released publicly).
