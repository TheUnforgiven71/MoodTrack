# Changelog

All notable changes to **MoodTrack (Android)** are documented in this file.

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
- **Bundled Local Typography & Credits**: Embedded `Plus Jakarta Sans` and `JetBrains Mono` font files directly inside the app bundle with font author credits and reference links in *Settings*.

### Changed
- **100% Offline Manifest & Assets**: Removed `INTERNET` and `ACCESS_NETWORK_STATE` permissions and eliminated all external font CDN requests so the app operates completely offline.
- **Notifications UI Polish**: Placed active daily reminder times directly under the *Daily mood reminders* toggle, aligned toggle typography and layout across all three reminder switches, and clarified the daily reminder test button label.
- **Release Metadata**: Bumped `versionCode` to `7` and `versionName` to `1.0.6`.

### Fixed
- Routed notification taps cleanly with `FLAG_ACTIVITY_SINGLE_TOP` and intent tracking so tapping a daily or weekly backup notification switches reliably to the target tab even while the app is open.
- Guarded external browser/system settings intents in *Settings* against missing activity handlers.
- Updated GitHub Actions workflow action versions (`checkout@v4`, `setup-java@v4`, `setup-gradle@v4`, `action-gh-release@v2`).
