# Changelog

All notable changes to **MoodTrack (Android)** are documented in this file.

## [1.6.0] - 2026-12-29

### Added
- **System (Material You) Adaptive Launcher Icon**: Added a dedicated `.LauncherSystem` adaptive icon variant using `@android:color/system_accent1_100` on Android 12+ (with a Violet fallback on older versions), so all **16/16** palette options (System + 15 presets) now have a matching launcher icon.

### Fixed & Optimized
- **Background-Deferred Launcher Icon Switching**: Deferred `PackageManager` launcher alias updates until `MainActivity.onStop()` (excluding configuration changes) so picking a new accent color updates the theme and in-app icon instantly without closing the app.
- **Centered Settings Customization Chips**: Replaced misaligned `AssistChip` + `IconButton` combos for reminder times, moods, places, people, and activities with a unified `RemovableSettingChip` component (`48.dp` min height) centering icons/emojis, labels, and delete buttons vertically.
- **Release Cleanup & Optimization**: Removed an unused `IconButton` import in `SettingsScreen.kt`, hoisted FR/EN `DateTimeFormatter` constants in `MonthlySummaryCard.kt`, updated `metadata.json` to `v1.6.0`, and bumped `versionCode` to `16` and `versionName` to `1.6.0`.

## [1.5.0] - 2026-12-28

### Added
- **Custom Colors & Adaptive Launcher Icons**: Added an Android-style tri-tone color carousel with **System** (Material You, Android 12+), **15 preset palettes** including **Lavender, Sky, Mint, Peach, and Magenta** (Violet remains the default), and a **pencil button** opening a custom color picker (hue and saturation sliders) with live tri-tone and icon preview.
- **Monthly Recap & Offline Sharing**: Added a dedicated **Monthly Summary** tab in *Stats* featuring the **top 3 moments**, plus offline sharing for both weekly and monthly summaries.
- **Enhanced Statistics & Streak Goals**: Added period-over-period comparison badge, enriched 7-day summary, and a configurable streak goal that automatically advances to the next milestone when reached (header badge shows only the day count).
- **Improved History**: Added entry editing and deletion with confirmation and *Undo*, search and advanced filters, direct navigation from *Stats* and *Calendar* to filtered *History*, and reordered tabs: **Day · Month · All · Filters** (*Day* by default).
- **Privacy & Feel**: Added an optional 4-digit **PIN lock** (off by default, stored as a salted SHA-256 hash) and a dedicated **haptics** toggle.

### Changed
- **Complete Backup & Restore**: JSON backups now include all app preferences (theme, accent palette and custom shade, haptics, language, streak goal, and reminders), excluding the PIN code.
- **Release Metadata & Optimization**: Audited unused strings/resources, removed unused imports, hoisted `DateTimeFormatter` instances, consolidated launcher icon syncing during backup restores, and bumped `versionCode` to `15` and `versionName` to `1.5.0`.

## [1.4.0] - 2026-12-15

### Added
- **Horizontally Scrollable Full-History Evolution Chart**: Replaced the capped 12-point view on the *Stats* **Evolution** curve with a horizontally scrollable plot across all entries (`Entries`, `By Day`, `By Week`) anchored to a fixed Y-axis scale (`0–10`) and interactive tap-to-inspect tooltips, automatically scrolled to the latest entries.
- **Immersive Landscape Fullscreen Evolution View**: Added a fullscreen toggle button on the *Evolution* card opening `EvolutionFullscreenOverlay` in landscape mode with hidden system bars, timeframe & grouping controls, point inspection, and system back / toolbar arrow dismissal back to the classic portrait layout.

### Changed
- **Launcher & Notification Icon Polish**: Restored a soft lavender adaptive launcher icon background (`#DFD2FF`) without black framing in the app drawer, updated the notification small icon to a clean monochrome white vector tinted with MoodTrack purple (`#6750A4`), and aligned launcher adaptive icon descriptors into `mipmap-anydpi/`.
- **Evolution Grouping Label**: Renamed the first Evolution grouping chip from *Latest / Récents* to *Entries / Saisies* to match full-history browsing.
- **Release Metadata**: Bumped `versionCode` to `14` and `versionName` to `1.4.0` across `app/build.gradle.kts`, GitHub Actions workflow defaults, README, and project metadata.

### Fixed & Optimized
- **Android Lint & KTX Cleanups**: Fixed three `StringFormatInvalid` errors on `"100 %"` French strings (`formatted="false"`), resolved `UnusedResources` and `ObsoleteSdkInt` warnings (`ic_launcher_background`, `MoodTrackApp`, `mipmap-anydpi`), adopted Android KTX (`String.toUri()`, `SharedPreferences.edit { }`), and replaced ASCII range hyphens/ellipses with typographic characters.
- **Settings Modularization**: Extracted Storage Access Framework document contracts and backup file URI I/O helpers from `SettingsScreen.kt` into `BackupDocumentHelper.kt` for cleaner separation and maintainability.

## [1.3.0] - 2026-12-09

### Added
- **Rolling 3-Day Automatic Backup Retention**: Daily automatic offline backups now write dated snapshots (`moodtrack_auto_backup_YYYY-MM-DD.json` and `moodtrack_auto_history_YYYY-MM-DD.csv`) in `Downloads/MoodTrack` and automatically remove older auto-backups from day 4 onward (including legacy un-dated auto-backup files once past 3 days), while always preserving manual backups.
- **Default `Downloads/MoodTrack` Folder for Manual Backups & Imports**: Manual JSON/CSV exports (`ACTION_CREATE_DOCUMENT`) and backup restores (`ACTION_OPEN_DOCUMENT`) now open directly inside `Downloads/MoodTrack` by default via `DocumentsContract.EXTRA_INITIAL_URI` when available, while still letting you choose any other folder.
- **Unit Test Coverage**: Added local JVM tests covering 3-day auto-backup retention, legacy auto-backup pruning, manual backup preservation, and quote-aware CSV/JSON backup compatibility.

### Changed
- **Material 3 Adaptive Icon & Visual Polish**: Updated launcher and in-app icon assets to transparent-background adaptive icons paired with full Material 3 styling across screens and dialogs.
- **Native Android Codebase Architecture**: Modularized large Compose screens into focused component packages (`ui/components/stats/`, `ui/components/settings/`, and `MoodTrackDialogsAndTour.kt`) for maintainability and cleaner recomposition boundaries.
- **Release Metadata**: Bumped `versionCode` to `13` and `versionName` to `1.3.0` across `app/build.gradle.kts`, GitHub Actions workflow defaults, and project metadata.

### Fixed & Optimized
- **Multi-Line CSV Backup Restore**: Replaced line-by-line CSV splitting with a quote-aware CSV record parser in `AutoBackupManager` so personal notes containing line breaks restore cleanly without splitting rows.
- **Build & Repository Hygiene**: Removed obsolete preview/web scaffold files (`public/`), commented out unused Compose tooling and instrumented test dependencies in `app/build.gradle.kts`, updated `.gitignore` to exclude local build caches and debug keystores, and resolved all Kotlin compiler warnings.

## [1.2.0] - 2026-12-04

### Added
- **Offline Check for Updates Button & Popup**: Added a **Check for Updates** button under *Settings → Credits* that opens a zero-permission popup displaying the current `BuildConfig.VERSION_NAME`, explaining how the offline check works with step-by-step APK update instructions, and linking directly to GitHub's latest releases page in the browser.
- **2-Step Y-Axis on Evolution Chart (`0, 2, 4, 6, 8, 10`)**: Added Y-axis score tick labels in 2-point steps with aligned horizontal gridlines and X-axis label padding on the *Stats* Mood Evolution chart.

### Changed
- **README Title**: Updated the repository README heading to `# MoodTrack (Vibecoded Android App)`.
- **Release Metadata**: Bumped `versionCode` to `12` and `versionName` to `1.2.0` across `app/build.gradle.kts`, release workflow defaults, Vite Gradle-synced preview config, and project metadata.

### Fixed & Optimized
- **Gradle & Preview Cleanup**: Removed unused Android dependencies (`lifecycle-viewmodel-compose`, `navigation-compose`), removed unused preview `I18N` keys (`appTitle`, `enable`, `appVersionLabel`, `activeHoursLabel`), and reused `fontCreditsTitle` in the Privacy Policy dialog.
- **Chart Memoization & Modal Dismissal**: Memoized Y-axis tick text measurements outside the `Canvas` draw pass in `EvolutionLineChart`, dynamically synced the web preview version from `app/build.gradle.kts` via Vite, and added outside backdrop-click dismissal to Settings dialogs in the web preview.

## [1.1.0] - 2026-11-29

### Added
- **In-Place Privacy Policy Popup (`PrivacyPolicyDialog`)**: Converted *Privacy Policy* from a standalone sub-screen into a modal popup that opens directly over *Log* (via the Guide dialog) or *Settings*, keeping bottom-bar navigation and tutorial continuity intact.
- **Seamless Orientation Switching & State Preservation**: Added `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"` on `MainActivity` paired with `rememberSaveable` across root navigation, dialogs, and all four screen tabs (*Log*, *Stats*, *History*, *Settings*), plus adaptive dialog/tooltip height limits and `verticalScroll` for landscape screens.
- **Concise Bilingual README with Real App Screenshots**: Rewrote `README.md` from scratch in compact EN/FR sections grounded in the interactive tutorial and privacy specifications, accompanied by real Android screenshots across *Log*, *Stats*, *History*, and *Settings* (`docs/screenshots/`) and bundled in the exported project ZIP.

### Changed
- **Release Metadata**: Bumped `versionCode` to `11` and `versionName` to `1.1.0` across `app/build.gradle.kts`, release workflow defaults, web preview metadata, and project export config.

### Fixed & Optimized
- **Tutorial Continuity & Dialog Scrolling**: Fixed step 1 Privacy Policy exploration interrupting the interactive spotlight tour, preserved tour state across configuration changes, and added `heightIn`/`verticalScroll` overflow guards for short landscape viewports in both Compose and the web preview.
- **Off-Main-Thread Startup Activity Migration**: Moved `PreferencesManager.getActivities` reading after legacy activity migration inside `withContext(Dispatchers.IO)` in `MoodTrackRootNavigation.kt`.
- **Daily Grouping & Preview Memoization**: Fixed daily grouping in Preview *Stats* evolution chart (`DashboardScreen.tsx`) and *History* list (`HistoryScreen.tsx`) to key on `YYYY-MM-DD` (preventing cross-month/cross-year label collisions) and memoized `latestMoodEmoji`.
- **Dead Code, Strings & Duplicate Asset Purge**: Removed unused `AutoBackupManager.triggerImmediateCheck` / `AutoBackupWorker.KEY_FORCE`, 4 unused EN/FR string keys (`pick_date`, `calendar_avg_short`, `enable`, `credits_title`), unused `React` import in `App.tsx`, empty `src/assets/`, and duplicate attachment PNGs in `public/assets/`.

## [1.0.9] - 2026-11-28

### Added
- **Opt-In Offline Automatic Backup (`Downloads/MoodTrack`)**: Added `AutoBackupManager` and `AutoBackupWorker` (WorkManager) enabling a daily silent battery-aware check that writes `moodtrack_auto_backup.json` (full settings + localized history) and `moodtrack_auto_history.csv` (history-only snapshot) to scoped `MediaStore.Downloads` (`Downloads/MoodTrack` on Android 10+, or private `App Documents/MoodTrack` on Android 8–9) with zero internet and zero broad storage permissions—plus an on-demand *"Back up now"* action and last-backup timestamp in *Settings*.
- **Startup Splash Screen & Non-Blocking Room Pre-Warming**: Added a branded splash overlay (`MainActivity.kt`) synced with `MoodTrackApp.isDatabaseReady` that opens SQLite and warms `MoodDao` statements on `Dispatchers.IO` off the main thread for faster first interaction.
- **Interactive Streak & Regularity Dialog**: Clicking the header streak badge in *Stats* opens a detailed *Streak & Regularity* dialog showing *Current Streak*, *Personal Record*, *Active Days*, today's check-in status, and a direct *"Log mood now"* shortcut when you haven't logged yet today.

### Changed
- **Automatic Weekly Reminder Coordination**: Enabling *Automatic offline backup* non-destructively pauses the 7-day *Weekly backup reminder* (`AlarmManager`) and automatically restores it when auto-backup is disabled.
- **Cleaner Header Streak Badge**: Removed the inline best-score text from the *Stats* header pill so it stays compact on all widths while surfacing the full *Personal Record* inside the interactive streak dialog.
- **Responsive Material 3 Web Preview**: Replaced the fixed phone-bezel wrapper with a full-viewport responsive Material 3 web app backed by `localStorage` persistence and parity across *Log*, *Stats*, *History*, *Settings*, and *Privacy Policy*.
- **Release Metadata**: Bumped `versionCode` to `10` and `versionName` to `1.0.9`.

### Fixed & Optimized
- **History Lookup Maps (`HistoryScreen`)**: Pre-computed `associateBy` / `Map` lookups for moods and Place/People/Activity icons via `remember` (`useMemo` in Preview) to eliminate repeated per-card linear scans while scrolling.
- **Settings Resume Sync & Scoped MediaStore Query**: Refreshed `lastAutoBackupMillis` inside `SettingsScreen`'s `ON_RESUME` lifecycle observer so completed background backups appear immediately, and tightened `AutoBackupManager`'s `MediaStore` `RELATIVE_PATH` filter to match `Downloads/MoodTrack` exactly.
- **Preview Rendering & Dead Code Purge**: Memoized SVG Bezier evolution paths in `DashboardScreen.tsx`, memoized mood sorting in `EntryScreen.tsx`, aligned numeric timestamp comparison in `App.tsx`, removed unused `MoodDao.deleteById` and unused `record_label` / `record` strings, and purged `664 KB` of unreferenced leftover image assets.

## [1.0.8] - 2026-11-27

### Added
- **Weighted (*Pondéré*) vs Absolute Correlations Mode & Guide**: Added a segmented *Absolute / Weighted* toggle in *Correlations & Insights* combining Bayesian shrinkage toward your baseline with 14-day exponential recency decay so one-off extremes don't overshadow frequent or recent patterns, paired with an expandable *Learn more* explanation card.
- **Offline 7-Day Mood Predictions Tab**: Added `MoodPredictionEngine` to analyze recurring *who / where / what* context patterns and weekday trends completely on-device, highlighting upcoming days to watch, confidence badges, recurring context triggers, and top stabilizing anchors.
- **History Per-Entry Trend Indicator**: Added a dedicated trend arrow badge (`↑`, `→`, `↓`) underneath each History entry's emoji/score pill comparing its score against the average of the preceding 3 chronological entries (`±0.5` threshold), with localized TalkBack accessibility descriptions.

### Changed
- **Reorganized Statistics Sub-Navigation (5 Dedicated Tabs)**: Split *Stats* sub-views into a clean 2×2 grid (*Radar & Activity*, *Bar Charts*, *Calendar*, *Predictions*) plus a full-width *Correlations & Insights* tab.
- **Responsive Header Streak Badge**: Moved the daily streak and personal record from a full-width card into a compact, responsive badge in the right side of the *Stats* header (`MoodTrackRootNavigation.kt`), adapting automatically across screen widths.
- **Gradle 9 & AGP 9 Build Toolchain Alignment**: Updated the GitHub Actions release workflow to `gradle-version: current`, aligned the Gradle wrapper descriptor to `9.9.2`, and migrated the build setup to Android Gradle Plugin `9.5.0` (built-in Kotlin `2.4.21`), KSP `2.3.14`, Room `2.8.5`, and `kotlinx-serialization-json` `1.13.0`.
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
