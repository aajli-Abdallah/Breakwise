# Changelog

## 1.9.03
- Icon now interprets the phone theme: Android 12+ uses the Material You accent palette for the icon background and knob (`drawable-v31`), Android 13+ has a dedicated monochrome layer for themed icons, older phones keep the teal gradient. The widget background follows the phone accent on Android 12+.
- No code or behavior change. versionName 1.9.03 (correction of 1.9.02), versionCode 13.

## 1.9.02
- New app icon in the app's design: teal gradient, countdown ring with a progress knob, two pause bars. Adaptive icon with a monochrome layer (Android 13 themed icons), same design for the round icon.
- Status-bar notification icon redrawn with the same ring and bars; widget background uses the same gradient.
- No code or behavior change. versionName 1.9.02 (correction of 1.9.01), versionCode 12.

## 1.9.01
- Documentation release and final version of the project. README rewritten as the full reference; blueprint and specs published in the Claude Doc.
- No code or behavior change. versionName 1.9.01 (correction of 1.9.0), versionCode 11.
- The v2.0.0 idea (NFC start tag) was not built: the project is closed at this version.

## 1.9.0
- Unit tests (JUnit 4, `app/src/test`): version compare, quiet hours, exercise picker, backup merge planning, statistics (38 tests). The pure logic was also compiled and run outside Android before packaging; all passed.
- Release signing through `keystore.properties` (see SIGNING.md); without it the release build falls back to the debug key.
- Removed dead code (old fixed-order rotation index) and unused strings.
- Added TESTING.md (full manual test pass) and SIGNING.md.
- No schema change (database stays at version 2).

## 1.8.0
- Long break tier: 5 min "Walk and hydrate", every 2 h by default (toggle and interval in Settings). Merges with nearby breaks, resets the other timers, pauses and resumes with the session.
- Long-day alert after 10 h (configurable) with a notification and a long break.
- Water counter on Home (+1 glass / -1, daily goal 8, can be hidden in Settings).
- Streak shown on Home; best streak in Stats.
- Backup settings now include long-break, hydration and long-day settings.
- French strings for all new text. No schema change.

## 1.7.0
- Smart rotation: covers body areas evenly (least recently served area first), replaces the fixed order.
- Pain flags per area (7 days) in Settings > Exercises, and a "This hurts: avoid this area" button on the break screen.
- Custom exercises: add, edit, enable/disable, delete with undo. Built-in exercises can be switched off.
- Database version 2 with migration 1 to 2 (new table `custom_exercises`). Backups include custom exercises and disabled built-ins.
- French strings for all new screens.

## 1.6.0
- Home-screen widget (status, live countdown, Start / Pause / Resume button).
- Quick Settings tile (start, pause, resume).
- Notification polish: the ongoing notification now counts down to the next break (session start shown as sub-text) and has a Pause / Resume action.
- No schema change (database stays at version 1).

## 1.5.0
- Backup screen: share a backup file (FileProvider), import from a file, preview before importing (new / updated / unchanged), Merge or Replace (Replace asks for confirmation and is blocked while a session runs).
- Automatic local backup once a day (and at the end of each session), last 7 kept; each can be previewed and imported.
- Reminder card on Home when no backup has been shared outside the phone for 7 days.
- Opening a JSON backup from another app opens the import preview (intent filter for JSON and octet-stream).
- Backup JSON carries `appVersion`; ordered upgrade hook; backups from newer versions are refused. Pure merge and version-compare logic in `data/Backup.kt`.
- No schema change (database stays at version 1).

## 1.4.0
- Settings screen: profiles (Gentle 60/20, Standard 40/20, Strict 30/20 min, or Custom), movement interval 15-90 min, eye break toggle and interval 10-40 min, quiet hours, theme (system/light/dark), language (system/English/French).
- Pause / Resume a session: timers stop and resume with the remaining time kept. Pause does not remove the paused time from desk-time stats.
- Quiet hours: an alarm falling inside the window is moved to the end of the window.
- French translation (values-fr). Language change restarts the screen; notifications use the chosen language too.
- The interval stepper and eye toggle moved from Home to Settings. Session records now store the profile name.
- Pure quiet-hours logic in `data/QuietHours.kt`. No schema change (database stays at version 1).

## 1.3.0
- Stats screen (button "Stats" on Home): streak, completion rate (7 and 30 days), sessions and time at the desk (30 days), longest stretch without a completed break, bar chart of hours per day (14 days), bar chart of breaks by hour of day (done vs offered).
- Pure statistics logic in `data/Stats.kt` (no Android code, ready for unit tests in v1.9.0). Day rule: a day is "good" with at least one done break and at least half of offered breaks done; streak counts good days up to today (from yesterday if today is not good yet).
- No schema change (database stays at version 1).

## 1.2.0
- Eye break tier: 20 s look-away every 20 min (toggle on Home). Own short guided screen.
- Tier merging: a movement break also resets the eye timer; if the other tier is due within 5 min they merge into one movement break.
- Escalation: an unanswered alert repeats after 2 min and 4 min on a louder "urgent" channel (alarm sound, longer vibration).
- Snooze cap: 2 snoozes in a row, then the Snooze button disappears (screen and notification).
- Engine keeps two stored times (movement, eye) and one alarm for the soonest; recovery after reboot/app open handles both.

## 1.1.0
- Guided break screen replaces the break card on Home: exercise name, emoji, steps, Start button, 60 s countdown with progress bar, vibration at the end, then Done. Snooze 5 min and Skip before starting, Skip while running.
- Exercise library (13 built-in exercises: eyes, neck, shoulders, back, wrists, knees and hips), rotated in a fixed order that alternates body areas. Stored as code plus string resources.
- Break notification now names the exercise; the exercise name and duration are saved on each break record (no schema change, database stays at version 1).
- Screen stays on during a break.

## 1.0.0
- First version (not compiled by the author, built by the owner).
- Start/stop a work session, with a live elapsed timer and a log of recent sessions.
- Break alert every N minutes (default 40, range 20-60, step 5), changeable on Home.
- Foreground service with an ongoing notification (chronometer and next break time).
- Exact alarms (falls back to inexact if the permission is missing).
- Break notification: heads-up, vibration, full-screen intent, actions Done / Snooze 5 min / Skip.
- Same three actions on the Home screen while a break is pending.
- Recovery after reboot or app update, and a self-check every time the app opens.
- Room database v1 (sessions, break_events) with exported schema; UUID ids; exercise name stored as snapshot.
- Setup card for notifications, exact alarms, full-screen alerts, battery optimization.
- Copyright footer on Home. UI text is in string resources (English).
