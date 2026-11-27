# Changelog

All notable changes to **MoodTrack (Android)** are documented in this file.

## [1.0.8] - 2026-11-27

### Added
- **Weighted (*Pondéré*) vs Absolute Correlations Mode & Guide**: Added a segmented *Absolute / Weighted* toggle in *Correlations & Insights* combining Bayesian shrinkage toward your baseline with 14-day exponential recency decay so one-off extremes don't overshadow frequent or recent patterns, paired with an expandable *Learn more* explanation card.
- **Offline 7-Day Mood Predictions Tab**: Added `MoodPredictionEngine` to analyze recurring *who / where / what* context patterns and weekday trends completely on-device, highlighting upcoming days to watch, confidence badges, recurring context triggers, and top stabilizing anchors.
- **History Per-Entry Trend Indicator**: Added a dedicated trend arrow badge (`↑`, `→`, `↓`) underneath each History entry's emoji/score pill comparing its score against the average of the preceding 3 chronological entries (`±0.5` threshold), with localized TalkBack accessibility descriptions.

### Changed
- **Reorganized Statistics Sub-Navigation (5 Dedicated Tabs)**: Split *Stats* sub-views into a clean 2×2 grid (*Radar & Activity*, *Bar Charts*, *Calendar*, *Predictions*) plus a full-width *Correlations & Insights* tab.
- **Responsive Header Streak Badge**: Moved the daily streak and personal record from a full-width card into a compact, responsive badge in the right side of the *Stats* header (`MoodTrackRootNavigation.kt`), adapting automatically across screen widths.
- **Release Metadata**: Bumped `versionCode` to `9` and `versionName` to `1.0.8`.

### Fixed & Optimized
- **Lazy Tab Analytics Evaluation**: Scoped correlation, Bayesian weighting, and 7-day prediction computations to their active *Stats* tabs so switching filters or viewing *Radar*, *Bar Charts*, or *Calendar* skips unnecessary background calculations.
- **Faster History List Processing**: Pre-computed entry timestamps once per entry list in `HistoryScreen` rather than re-parsing ISO timestamps inside comparators, grouping loops, and individual cards.
- **Custom Date Range Clamping**: Automatically aligned `From` / `To` dates when picking a custom range in *Stats* so an inverted range cannot silently produce empty results.
- **Note Extremes Guard & Cleanup**: Prevented identical-score noted entries from displaying simultaneously as both highest and lowest noted moments in `ContextCorrelationEngine`, added `zone` to `DashboardScreen`'s `remember` key, and removed an unused `ChronoUnit` import.

## [1.0.7] - 2026-11-26

### Added
- **100% Offline Combined Contexts (`Who · What · Where`)**: Compares multi-tag combinations head-to-head on-device (e.g., *"with Friends doing Sports at Outdoors, mood averaged 9/10 — compared to with Colleagues doing Work at Work at 5.5/10"*) with interactive tap-to-compare and ranked combination cards inside *Bar Charts*.
- **100% Offline Notes & Context Correlations**: Deterministic on-device bilingual (FR/EN) keyword miner linking recurring words in personal notes with average scores and co-occurring context tags, plus highest/lowest noted moment snapshots.
- **Complete Notification Test Buttons in Settings**: Added test buttons for *Daily Mood Reminder*, *Streak Alert (18h)*, and *Weekly Backup Alert (7d)* alongside Android 13+ notification permission feedback if notifications are disabled at OS level.

### Changed
- **Strict Offline Privacy Hardening**: Disabled Android OS cloud Auto Backup (`android:allowBackup="false"`) in `AndroidManifest.xml` so local Room SQLite data and `SharedPreferences` are never backed up to cloud storage automatically.
- **Privacy Policy & Font Credits Organization**: Moved bundled `Plus Jakarta Sans` and `JetBrains Mono` font credits into *Privacy Policy* and updated local-storage wording to reflect disabled cloud Auto Backup.
- **Off-Thread Backup I/O**: Moved JSON/CSV backup export serialization, file writing, and backup import parsing in *Settings* onto `Dispatchers.IO` with guarded error handling and user toast feedback.
- **Release Metadata**: Bumped `versionCode` to `8` and `versionName` to `1.0.7`.

### Fixed
- Fixed dark-mode `surfaceVariant` and `outlineVariant` contrast in `Theme.kt` so Settings separators, notification test borders, and chart tracks remain crisp and clearly visible on Android APKs.
- Fixed score rounding truncation in `ContextCorrelationEngine.kt` (`roundToInt()` instead of `.toInt()`) and `contextCorrelations.ts` (`Math.round(n * 10)`) so comparison sentences match card averages accurately.

## [1.0.6] - 2026-11-26

### Added
- **Monthly Mood Calendar View**: Interactive calendar placed between *Streak & Regularity* and the statistics tabs, color-coding each day by its primary recorded mood (`8–10` green, `6–7` blue, `4–5` amber, `1–3` red) with month navigation and tap-to-inspect daily mean and individual entries.
- **7-Day Offline Pattern Summary**: Deterministic on-device summary card at the top of *Stats* highlighting recent mood trends, week-over-week shifts, consistency, and top contextual factors.
- **Statistics Sub-Tabs (*Radar & Activity* vs *Bar Charts*)**:
  - **Mood Balance Spider / Radar Chart**: Multi-axis balance diagram across *Weekdays*, *Activity*, *Location*, and *Companion* with score-zone radial coloring and vertex inspection.
  - **24-Hour Daily Activity Heat Map**: Interactive 24-hour polar heat map highlighting your peak check-in windows.
  - **Bar Charts** (*Diagrammes* in French): Dedicated tab for *Mood Distribution*, *Mood by Day of the Week*, and *Correlations & Insights*.
- **Weekly Offline Backup Reminder (7d)**: New notification toggle grouped with *Reminders & Notifications* that schedules a weekly Sunday reminder via `AlarmManager` to export an offline JSON or CSV backup (tapping the notification opens *Settings*).
- **Privacy Policy & Fair Use Screen**: Accessible from *Settings → Credits*, explaining local-only SQLite Room / SharedPreferences storage, zero network permissions, manual export control, and open-source fair-use terms.
- **Bundled Local Typography**: Embedded `Plus Jakarta Sans` and `JetBrains Mono` font files directly inside the app bundle.

### Changed
- **100% Offline Manifest & Assets**: Removed `INTERNET` and `ACCESS_NETWORK_STATE` permissions and eliminated all external font CDN requests so the app operates completely offline.
- **Notifications UI Polish**: Placed active daily reminder times directly under the *Daily mood reminders* toggle, aligned toggle typography and layout across all three reminder switches, and clarified the daily reminder test button label.
- **Release Metadata**: Bumped `versionCode` to `7` and `versionName` to `1.0.6`.

### Fixed
- Routed notification taps cleanly with `FLAG_ACTIVITY_SINGLE_TOP` and intent tracking so tapping a daily or weekly backup notification switches reliably to the target tab even while the app is open.
- Guarded external browser/system settings intents in *Settings* and *Privacy Policy* against missing activity handlers.
- Updated GitHub Actions workflow action versions (`checkout@v4`, `setup-java@v4`, `setup-gradle@v4`, `action-gh-release@v2`).
