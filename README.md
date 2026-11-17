# MoodTrack (Android)

[English](#-english) | [Français](#-français)

---

## 🇬🇧 English

**MoodTrack** is a privacy-first, **100% offline** mood tracking and personal analytics Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

### Capabilities & Features

- **Fast & Flexible Mood Logging**
  - **1–10 Mood Grid**: Visual emoji scale from *Terrible (1)* to *Awesome (10)*.
  - **Context Tags (with Icons)**: Track **Where** (*Home, Work, Outdoors, Transit, Café / Diner*), **Who** (*Alone, Family, Friends, Partner, Colleagues*), and **What** (*Work, Meals, Rest, Sports, Hobbies, Tasks, Walk, Other / Misc*).
  - **Custom Date & Time**: Log events happening right now or backdate past moments with native date & time pickers.
  - **Optional Notes**: Add personal reflections to any entry.
- **Analytics & Insights Dashboard**
  - **Timeframe Filters**: Analyze *Today*, *This Week*, *This Month*, *Last 30 Days*, *All Time*, or a *Custom Date Range*.
  - **Evolution Chart**: Interactive mood curve grouped by *Latest entries*, *By Day*, or *By Week*, plus quick access to your latest recorded mood.
  - **Distribution & Weekday Trends**: Breakdown into *Top (8–10)*, *Positive (6–7)*, *Neutral (4–5)*, and *Difficult (1–3)* alongside average mood per day of the week.
  - **Streak & Regularity**: Current daily streak and all-time personal record.
  - **Correlations**: Discover how activities, locations, and companions influence your average mood.
- **Timeline History**
  - View all entries or group them **By Day** / **By Week** with group averages.
  - Entries logged using a custom past date/time are highlighted with a **History** clock icon next to their timestamp.
- **Smart Offline Reminders & Privacy**
  - Reliable `AlarmManager` exact alarms (`BOOT_COMPLETED`, app-update, and time-change safe) that still fire when the app is closed from recents.
  - Scheduled notifications strictly follow the **in-app language** setting across all Android versions (including Android 8–12).
  - **Lock-Screen Privacy (`VISIBILITY_PRIVATE`)**: Respects Android's system privacy setting—automatically hides notification content on a secured lock screen when *Hide sensitive notification content* is enabled.
- **Customization & Backup / Restore**
  - Add or remove custom moods, places, companions, and activities.
  - Switch between **Auto (Android)**, **FR 🇫🇷**, and **EN 🇬🇧**, and **Auto / Light / Dark** themes.
  - **Complete Backup (JSON)**: Exports entries, custom options, and reminder schedules.
  - **History Only Backup (CSV)**: Standard RFC-4180 CSV export for spreadsheets.
  - **Bilingual Backup Normalization**: Restored built-in tags and older entries adapt seamlessly when switching between English and French with zero duplicates.

### Privacy & Minimum Specifications

- **Zero Internet Permission**: MoodTrack does not request `INTERNET` in `AndroidManifest.xml`. Your data never leaves your device.
- **Minimum Android Version**: Android 8.0 Oreo (API 26) — Targets Android 15 (API 35).
- **Recommended Screen**: ≥ 320 dp width (standard smartphones & tablets).

---

## 🇫🇷 Français

**MoodTrack** est une application Android de suivi d'humeur et d'analyses personnelles **100 % hors ligne** et respectueuse de votre vie privée, conçue en **Kotlin**, **Jetpack Compose (Material 3)** et **Room SQLite**.

### Fonctionnalités & Possibilités

- **Saisie rapide et complète**
  - **Grille d'humeur 1–10** : Échelle visuelle avec émojis de *Très mal (1)* à *Au top (10)*.
  - **Contexte illustré par icônes** : Renseignez **Où** (*Maison, Travail, Extérieur, Transports, Café / Resto*), **Avec qui** (*Seul(e), Famille, Amis, Partenaire, Collègues*) et **Activité** (*Travail, Repas, Repos, Sport, Loisirs, Tâches, Balade, Divers/Autres*).
  - **Date & Heure personnalisées** : Enregistrez un moment présent ou antidaté via les sélecteurs natifs de date et d'heure.
  - **Notes personnelles** : Ajoutez librement un commentaire sur votre ressenti.
- **Tableau de bord Statistiques & Corrélations**
  - **Filtres temporels** : Analysez *Aujourd'hui*, *Cette semaine*, *Ce mois-ci*, *30 derniers jours*, *Toutes les données* ou une *Plage personnalisée*.
  - **Graphique d'évolution** : Courbe interactive *Récents*, *Par jour* ou *Par semaine* avec aperçu du dernier état enregistré.
  - **Répartition & Tendances** : Répartition par niveaux (*Top 8–10*, *Positif 6–7*, *Neutre 4–5*, *Difficile 1–3*) et humeur moyenne par jour de la semaine.
  - **Régularité & Série** : Suivi du nombre de jours consécutifs et record personnel.
  - **Corrélations** : Identifiez l'impact moyen de vos activités, lieux et accompagnants sur votre humeur.
- **Historique détaillé**
  - Consultez toutes vos entrées ou regroupez-les **Par jour** / **Par semaine** avec la moyenne associée.
  - Les entrées saisies avec une **date/heure personnalisée** affichent l'icône **Historique** à côté de l'horodatage.
- **Rappels hors ligne & Confidentialité**
  - Alarmes exactes via `AlarmManager` (résistantes au redémarrage, aux mises à jour et aux changements d'heure), fonctionnelles même lorsque l'application est fermée des récents.
  - Les notifications programmées respectent la **langue choisie dans l'application** sur toutes les versions d'Android (y compris Android 8 à 12).
  - **Confidentialité sur écran verrouillé (`VISIBILITY_PRIVATE`)** : Suit les réglages système Android (masque le contenu sur écran verrouillé si le masquage des notifications sensibles est activé).
- **Personnalisation & Sauvegarde / Restauration**
  - Ajoutez ou supprimez vos propres humeurs, lieux, accompagnants et activités.
  - Choix de la langue (**Auto**, **FR 🇫🇷**, **EN 🇬🇧**) et du thème (**Auto**, **Clair**, **Sombre**).
  - **Sauvegarde complète (JSON)** : Exporte l'historique, les options personnalisées et les horaires de rappels.
  - **Sauvegarde historique seul (CSV)** : Export CSV standard compatible tableur.
  - **Traduction & migration automatiques** : Les sauvegardes restaurées (y compris d'anciennes versions) s'adaptent automatiquement entre français et anglais sans doublons.

### Confidentialité & Prérequis

- **Aucune permission réseau** : L'application ne demande pas la permission `INTERNET`. Aucune donnée ne quitte votre téléphone.
- **Version Android minimale** : Android 8.0 Oreo (API 26) — Cible Android 15 (API 35).

---

## 🛠️ Building & GitHub Actions / Compilation & Secrets GitHub

### Local Build / Compilation locale
Anyone can build a Debug APK locally without private signing keys:
```bash
./gradlew assembleDebug
```

### Signed Release Builds via GitHub Repository Secrets
To build officially signed Release APKs on GitHub Actions, configure these **4 Repository Secrets** (**Settings → Secrets and variables → Actions → Repository secrets**):

| Secret Name | Description |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded PKCS12 `.p12` signing keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias |
| `KEY_PASSWORD` | Signing key password |

Push a version tag (e.g. `git tag v1.0.5 && git push origin v1.0.5`) or trigger **Publish GitHub Release** manually from the **Actions** tab to compile and attach signed APKs to a GitHub Release.
