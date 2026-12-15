# MoodTrack (Vibecoded Android App)

A 100% offline, privacy-first mood journal for Android built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

[English](#-english) | [Français](#-français)

| Log / Saisie | Stats | History / Historique | Settings / Réglages |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/tab_log.png" alt="MoodTrack Log screen" width="190" /> | <img src="docs/screenshots/tab_stats.png" alt="MoodTrack Stats screen" width="190" /> | <img src="docs/screenshots/tab_history.png" alt="MoodTrack History screen" width="190" /> | <img src="docs/screenshots/tab_settings.png" alt="MoodTrack Settings screen" width="190" /> |

<details>
<summary>📸 Extended Screenshots / Captures étendues (Log, Stats, Settings &amp; v1.4.0)</summary>

| Log (Full / Complet) | Stats (Full / Complet) | Settings (Data &amp; Backup) | Settings (Custom &amp; About) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/tab_log_full.png" alt="MoodTrack Log full screen" width="190" /> | <img src="docs/screenshots/tab_stats_full.png" alt="MoodTrack Stats full screen" width="190" /> | <img src="docs/screenshots/tab_settings_top.png" alt="MoodTrack Settings Data & Backup" width="190" /> | <img src="docs/screenshots/tab_settings_bottom.png" alt="MoodTrack Settings Customization & Version" width="190" /> |

</details>

---

## 🇬🇧 English

### How MoodTrack Works

- **Log (`Log`)** — Pick a 1–10 emoji mood, tag **Where**, **With Whom**, and **Activity**, add an optional note, or backdate past events via **Now**. Tap the **Guide** pill in the header anytime for the in-app manual and Privacy Policy.
- **Stats (`Stats`)** — Track your regularity with the header **Streak** badge and 7-day summary, scroll through your full-history **Mood Evolution** curve (*Entries*, *By Day*, *By Week*) or expand it into **landscape fullscreen**, and switch across 5 views: **Radar & 24h Activity**, **Bar Charts**, **Monthly Calendar**, **7-Day Predictions**, and **Correlations & Insights**.
- **History (`History`)** — Browse and sort your timeline (*All*, *By Day*, *By Week*), inspect context tags and backdated timestamps, and spot shifts against your previous entry with trend arrows (`↑`, `→`, `↓`).
- **Settings (`Settings`)** — Switch theme (*Auto / Light / Dark*) and language (*Auto / FR / EN*), set daily reminders, 18h streak-risk alerts and 7-day backup reminders, customize moods/tags, export or restore JSON/CSV backups (defaulting to `Downloads/MoodTrack`, with opt-in daily auto-backup keeping the last 3 days), and replay the app tutorial anytime.

### Privacy & Specifications

- **Zero Internet & Zero Tracking**: Requests no `INTERNET`, `ACCESS_NETWORK_STATE`, or broad storage permissions, and disables Android cloud Auto Backup (`android:allowBackup="false"`).
- **100% On-Device**: Entries, notes, reminders (`AlarmManager`), analytics, and optional scoped `Downloads/MoodTrack` backups never leave your phone.
- **Requirements**: Android 8.0 Oreo (API 26) or newer (targets Android 15 / API 35).

### License & Transparency

- **Built with Google AI Studio & Gemini**: Developed with AI assistance ("vibecoded"); Google claims no ownership over generated outputs while retaining the right to generate similar code for others under the [Gemini API Terms](https://ai.google.dev/gemini-api/terms) and [Generative AI Prohibited Use Policy](https://policies.google.com/terms/generative-ai/use-policy). MoodTrack is an independent personal journal (not a medical device or medical advice) and is not endorsed by Google.
- **Source-Available Non-Commercial**: Free for personal use and public inspection; commercial use or reuse of the code/assets requires prior permission and credit to **TheUnforgiven71** (see [`LICENSE`](LICENSE)).

---

## 🇫🇷 Français

### Fonctionnement de l'application

- **Saisie (`Saisie`)** — Notez votre humeur sur la grille 1–10 avec émojis, indiquez **Où**, **Avec qui** et **Activité**, ajoutez une note ou antidatez un moment passé via **Maintenant**. Touchez **Guide** en haut à droite pour ouvrir le mode d'emploi et la politique de confidentialité.
- **Statistiques (`Stats`)** — Suivez votre régularité via le badge **Série** et l'aperçu sur 7 jours, parcourez l'intégralité de la courbe d'**Évolution** par glissement horizontal (*Saisies*, *Par jour*, *Par semaine*) ou ouvrez-la en **plein écran paysage**, et explorez 5 onglets : **Radar & Activité 24h**, **Diagrammes**, **Calendrier mensuel**, **Prédictions 7j** et **Corrélations & Insights**.
- **Historique (`Historique`)** — Consultez et triez vos entrées (*Tout*, *Par jour*, *Par semaine*), retrouvez vos tags et saisies antidatées, et visualisez l'écart par rapport à l'entrée précédente grâce aux flèches de tendance (`↑`, `→`, `↓`).
- **Réglages (`Réglages`)** — Changez le thème (*Auto / Clair / Sombre*) et la langue (*Auto / FR / EN*), programmez vos rappels quotidiens, alertes série (18h) et rappels de sauvegarde (7j), personnalisez humeurs et tags, exportez/restaurez en JSON ou CSV (dossier `Downloads/MoodTrack` par défaut, avec copie auto optionnelle conservée 3 jours) et relancez le tutoriel à tout moment.

### Confidentialité & Prérequis

- **Zéro Internet & zéro suivi** : Aucune permission réseau (`INTERNET`, `ACCESS_NETWORK_STATE`) ni accès étendu aux fichiers ; sauvegarde cloud Android désactivée (`android:allowBackup="false"`).
- **100 % sur votre appareil** : Entrées, rappels (`AlarmManager`), analyses et sauvegardes locales dans `Downloads/MoodTrack` restent strictement hors ligne.
- **Compatibilité** : Android 8.0 Oreo (API 26) minimum — cible Android 15 (API 35).

### Licence & Transparence

- **Réalisée avec Google AI Studio & Gemini** : Application développée avec assistance IA (*vibecoded*) ; selon les [conditions Gemini API](https://ai.google.dev/gemini-api/terms) et la [politique d'utilisation générative](https://policies.google.com/terms/generative-ai/use-policy), Google ne revendique pas la propriété du code généré mais peut produire des résultats similaires pour d'autres utilisateurs. MoodTrack est un journal personnel indépendant (non affilié à Google, sans vocation médicale).
- **Source consultable & usage non commercial** : Gratuite pour un usage personnel ; toute utilisation commerciale ou réutilisation totale/partielle nécessite l'accord préalable et le crédit de **TheUnforgiven71** (voir [`LICENSE`](LICENSE)).
