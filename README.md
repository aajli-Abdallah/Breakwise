# Breakwise

<p align="center">
  <strong>Offline, ad-free Android desk-break coach with guided eye, movement, and hydration breaks, smart exercise rotation, and local statistics.</strong>
</p>

<p align="center">
  <a href="https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.9.03"><img src="https://img.shields.io/badge/Release-v1.9.03-indigo.svg" alt="Version 1.9.03" /></a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9334)-blue.svg" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-blueviolet.svg" alt="Jetpack Compose & Material 3" />
  <img src="https://img.shields.io/badge/Internet-0%20Permissions%20(100%25%20Private)-success.svg" alt="No Internet Required" />
  <img src="https://img.shields.io/badge/License-Copyright%20%C2%A9%202026-amber.svg" alt="Copyright AAJLI Abdallah" />
</p>

---

**Breakwise** is a personal, 100% offline, ad-free Android application built for people who sit at a computer for 8 to 12 hours a day. Start a work session when you sit down, and Breakwise schedules exact-alarm guided breaks for your eyes, neck, shoulders, back, wrists, and knees—tracking streaks, desk hours, hydration, and portable JSON backups without accounts, telemetry, or internet permissions.

---

## 📖 Table of Contents
- [Highlights & Principles](#-highlights--principles)
- [Key Features](#-key-features)
  - [Work Sessions & Three Break Tiers](#-work-sessions--three-break-tiers)
  - [Smart Exercise Rotation & Pain Flags](#-smart-exercise-rotation--pain-flags)
  - [Profiles, Quiet Hours & Hydration](#-profiles-quiet-hours--hydration)
  - [Statistics & Analytical Charts](#-statistics--analytical-charts)
  - [Widget, Quick Settings Tile & Backups](#-widget-quick-settings-tile--backups)
- [Design & User Experience](#-design--user-experience)
- [Privacy & Offline First](#-privacy--offline-first)
- [Technical Architecture](#-technical-architecture)
- [Documentation & Blueprint](#-documentation--blueprint)
- [Changelog & Releases](#-changelog--releases)
- [Roadmap](#-roadmap)
- [Author](#-author)

---

## 💡 Highlights & Principles

- **100% Offline & Private:** Zero internet permissions, zero telemetry, zero ads, and zero cloud accounts. All sessions, break events, custom exercises, and backups stay strictly on your device.
- **Deterministic Alarm Engine (`BreakEngine`):** Uses a single armed exact alarm for the soonest break tier, automatically merges breaks due within 5 minutes (`Long > Movement > Eye`), shifts timers across pauses, and recovers after device reboots or app updates.
- **Pure-Kotlin Domain Logic:** Exercise picking, quiet-hour shifting, statistics calculations, and backup merge planning are isolated in pure Kotlin and covered by 38 JUnit 4 unit tests.
- **Immutable Session History:** Break records snapshot the exercise name and duration at the time of the break so historical stats are never distorted by later settings edits.

---

## 🎯 Key Features

### ⏱️ Work Sessions & Three Break Tiers
- **Session Controls:** Start, Pause/Resume (shifts stored break times by paused duration), and Stop (with confirmation), plus a log of the last 30 sessions.
- **Movement Breaks:** Default every 40 minutes for 60 seconds with guided step-by-step exercises.
- **Eye Breaks (20-20-20 Rule):** Every 20 minutes for 20 seconds (optional toggle).
- **Long Breaks ("Walk and Hydrate"):** Every 2 hours for 5 minutes (optional toggle); resets movement and eye timers.
- **Alerts & Escalation:** Heads-up and full-screen alerts, vibration, **Done / Snooze 5 min / Skip** actions (max 2 consecutive snoozes), and urgent repeat alerts after 2 and 4 minutes if unanswered.

### 🤸 Smart Exercise Rotation & Pain Flags
- **13 Built-In Exercises:** Covers eyes, neck, shoulders, back, wrists, knees, and hips with smart rotation serving the least recently used body area first.
- **Pain Flags:** Tap *"This hurts"* on a break screen to flag that body area for 7 days and avoid aggravating exercises.
- **Custom Exercises:** Add, edit, enable/disable, or delete custom exercises, and switch off individual built-in exercises.

### ⚙️ Profiles, Quiet Hours & Hydration
- **Preset Profiles:** Gentle (`60/20` min), Standard (`40/20` min), Strict (`30/20` min), or Custom intervals.
- **Quiet Hours & Long-Day Alert:** Alarms falling inside quiet hours automatically defer to the end of the window; optional long-day alert (default 10 h) triggers a forced long break.
- **Water Counter:** Built-in hydration tracker on Home (daily goal 8 glasses, toggleable in Settings).

### 📊 Statistics & Analytical Charts
- **Streaks & Completion:** Current streak, best streak, 7-day and 30-day completion rates, total desk time, and longest stretch without a completed break.
- **Visual Charts:** 14-day hours-per-day bar chart and breaks-by-hour-of-day chart (done vs. offered).

### 🧩 Widget, Quick Settings Tile & Backups
- **Home Widget & Quick Tile:** Live countdown widget and Android Quick Settings tile for one-tap Start, Pause, and Resume, plus an ongoing notification with countdown.
- **Portable JSON Backups:** Share JSON backups via `FileProvider`, import with preview (**Merge** or **Replace** mode), and automatic daily + end-of-session local backups (7-day retention).

---

## 🎨 Design & User Experience

- **Adaptive Material You Iconography:** Countdown ring with progress knob and two pause bars; adapts to Material You accent colors on Android 12+ (`drawable-v31`), provides a monochrome themed layer on Android 13+, and falls back to a teal gradient on older devices.
- **Bilingual Localization:** Full English (`values`) and French (`values-fr`) UI and notification support, with Light, Dark, and System themes.

---

## 🔒 Privacy & Offline First

Breakwise requests **zero internet permissions**. All Room database tables (`breakwise.db`), `SharedPreferences`, and automatic JSON backups remain strictly in local device storage.

---

## 🏗️ Technical Architecture

- **Language:** Kotlin `2.0.20` (JVM 17)
- **UI Toolkit:** Jetpack Compose (BOM `2024.09.00`) with Material 3
- **Local Persistence:** Room `2.6.1` with KSP (`2.0.20-1.0.25`), Schema v2 (migration 1 &rarr; 2 exported to `app/schemas/`)
- **Testing:** 38 JUnit 4 pure-Kotlin unit tests (`VersionCompare`, `QuietHours`, `ExercisePicker`, `BackupPlanner`, `StatsCalc`)
- **SDK Target:** Minimum SDK 26 (Android 8.0) &middot; Target SDK 34 (Android 14)
- **Application ID:** `com.aajli.breakwise` (`versionCode = 13`, `versionName = "1.9.03"`)

---

## 📚 Documentation & Blueprint

- [`TESTING.md`](TESTING.md) &ndash; Manual regression checklist for alarms, notifications, widget, tile, and UI.
- [`SIGNING.md`](SIGNING.md) &ndash; Release keystore configuration (`keystore.properties`).
- [`CHANGELOG.md`](CHANGELOG.md) &ndash; Detailed version history from `v1.0.0` to `v1.9.03`.

---

## 📦 Changelog & Releases

All packaged version archives (`Breakwise-v1.0.0.zip` through `Breakwise-v1.9.03.zip`) are stored in [`releases/`](releases/) and published under GitHub [Releases](https://github.com/aajli-Abdallah/Breakwise/releases):
- [Breakwise v1.9.03](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.9.03) &ndash; Material You adaptive icon & widget accent support (`versionCode 13`).
- [Breakwise v1.9.02](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.9.02) &ndash; Teal countdown-ring icon & monochrome themed layer (`versionCode 12`).
- [Breakwise v1.9.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.9.0) &ndash; 38 JUnit 4 unit tests, release signing, `TESTING.md` & `SIGNING.md`.
- [Breakwise v1.8.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.8.0) &ndash; Long break tier, long-day alert, water counter, and streaks.
- [Breakwise v1.3.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.3.0) &ndash; Statistics screen and bar charts.
- [Breakwise v1.2.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.2.0) &ndash; Eye break tier, tier merging, escalation, and snooze cap.
- [Breakwise v1.1.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.1.0) &ndash; Guided break screen and 13 built-in exercises.
- [Breakwise v1.0.0](https://github.com/aajli-Abdallah/Breakwise/releases/tag/v1.0.0) &ndash; Initial session timer, Room v1, exact alarms, and setup card.

---

## 🗺️ Roadmap

- [x] **v1.0.0 – v1.4.0:** Sessions, exact alarms, 13 guided exercises, eye breaks, stats charts, profiles, quiet hours, French localization.
- [x] **v1.5.0 – v1.8.0:** JSON backup/restore, Home widget & Quick Settings tile, smart rotation, pain flags, custom exercises, long breaks & hydration.
- [x] **v1.9.0 – v1.9.03:** 38 unit tests, release signing, Material You adaptive icon & widget styling (final version).

---

## 👤 Author

**AAJLI Abdallah**  
- 📧 Email: [ingenieur.aajli@gmail.com](mailto:ingenieur.aajli@gmail.com)  
- 🐙 GitHub: [@aajli-Abdallah](https://github.com/aajli-Abdallah)  
- 🌐 Website: [aajli.com](https://aajli.com)  

© 2026 AAJLI Abdallah. All rights reserved.
