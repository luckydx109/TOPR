<div align="center">

<img src="assets/logo.png" width="112" alt="TOPR Logo" style="border-radius: 26px;" />

# TOPR

**Precision Student Productivity · Emerald Liquid Glass UI · Native Rust Core**

*Made by **luckyXdevelopers***

[![Download APK](https://img.shields.io/badge/Download%20APK-v2.0.0%20(Release)-2F7D63?style=for-the-badge&logo=android&logoColor=white)](https://github.com/luckydx109/TOPR/raw/main/releases/TOPR-v2.0.0-release.apk)
[![License: MIT / Apache-2.0](https://img.shields.io/badge/License-MIT%20%7C%20Apache--2.0-05553C?style=for-the-badge)](LICENSE-MIT)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–35)-0B7A54?style=for-the-badge&logo=android&logoColor=white)](https://github.com/luckydx109/TOPR/releases)

<br/>

**[⬇️ Direct Download — TOPR-v2.0.0-release.apk](https://github.com/luckydx109/TOPR/raw/main/releases/TOPR-v2.0.0-release.apk)**  
*(Fast direct install for Android 8.0+ · `arm64-v8a`, `armeabi-v7a`, `x86_64` · 16 KB page aligned)*

<br/>

<img src="assets/preview.png" alt="TOPR App Preview Screens" width="100%" />

</div>

---

## Why TOPR?

**TOPR** is a fast, clutter-free, open-source productivity companion designed for **every student** — school exams, university finals, competitive prep, coding contests, research deadlines, or personal goals. Built with a **native Rust calculation engine** and a seamless **graphite-emerald optical liquid glass Jetpack Compose UI** with live backgrounds, real light-bending lens refraction, synced home screen widget glass, and unified material controls.

## Key Features

- **Precision Countdowns** — Set exact start and target date/time for any milestone. Displays bold remaining **days** above live ticking **HRS : MIN : SEC** with tabular numerals and elapsed progress.
- **Unified Tasks · To-Do · Daily Notes Hub** — One clean workspace combining **Tasks** (with priority cycle indicator), **To-Do**, and **Daily Quick Notes** (with silent auto-save). Quick-swap items between `Task ↔ To-Do`, collapse/clear completed items, and stay organized without clutter.
- **3 Resizable Glass-Synced Home Screen Widgets** *(Upgraded in v2.0.0)* —
  - Live **`glassTint`** syncs your section bar's glass gradient, border thickness, corners, and depth straight onto all 3 widgets (with safe Binder IPC bitmap sizing and `System / Light / Dark` support).
  - **`TOPR Countdown`** — Compact, standard, and large layouts with native `Chronometer` second-by-second ticking and exact Rust rollover alarms.
  - **`TOPR Tasks & Notes`** — Switch live between **`Tasks | To-Do | Notes`** tabs right on the home screen, **tick/complete items directly without opening the app**, and jump straight to the active tab with **`+`**.
  - **`TOPR Focus Timer`** — Switch between **Standard Pomodoro (`Std`)**, **Infinite Pomodoro (`Inf`)**, and **Stopwatch (`Watch`)** live on the home screen with **Start / Pause / Reset** controls and a live ticking `Chronometer`. Tap **`Custom`** to open the app straight into Custom interval setup.
- **Seamless Optical Glass, Live FX & Unified Appearance Studio** *(Upgraded in v2.0.0)* —
  - **Scroll-Reactive Light Refraction & Liquid Press Morph** — Dynamic light ribbons bend with scroll velocity, plus tunable **Light Bend**, **Liquid Press Morph**, **UI Animation Speed**, **Outer Soft Glow**, **Edge Light Refraction**, and **Wallpaper Light Width**.
  - **Crystal-Clear Exterior Shadows & Soft Merged Highlights** — Uses `ClipOp.Difference` exterior-only shadows (zero dark square bleeding inside translucent cards) and full-surface directional gradients (zero harsh oval glare stickers or double seams).
  - **4 Soft Live Animated Backgrounds** (`Live Bg ON/OFF`, Intensity & Speed) — **`Aurora`**, **`Mesh`**, **`Waves`**, and **`Bokeh`**, dynamically tinted with your custom theme colors and refracted live through the glass bottom bar.
  - **Master `Apply Bar Style to All UI` Tick Box** — One checkbox automatically syncs your section bar's opacity, frost, 3D depth, glow, tint, and even your home screen widgets (or uncheck for per-layer tuning).
  - **Real AGSL Thick-Glass Lens Shader (Android 13+)** — Light actually bends, magnifies, and splits subtly into prism edges behind the floating section bar (`mota kanch`).
- **Syllabus Explorer + Optional Subtopics** — Navigate smoothly with breadcrumbs:
  `Subject › Chapter › Topic › Subtopic (optional)`  
  Completion checkboxes roll up automatically across nested levels in Rust.
- **Unified Notes Studio** — One clean **`Notes`** button on any Topic or Subtopic opens a rich distraction-free editor featuring:
  - **Bold, Italic, Underline, Text Color, Font Size, Alignment, Bullet / Numbered / Checklist**
  - **Undo / Redo** & multi-page notes with silent auto-save (zero `"Save?"` popups)
  - Built-in **Doodle Pad** (brush colors, size slider, eraser, undo/redo, light/dark dot-grid paper, saves PNG straight into the note)
  - **Insert Any Image** (`image/*` — PNG, JPG, WEBP, GIF, etc.) with pinch-to-zoom preview
- **Focus Timer** — Four modes: **Standard Pomodoro**, **Infinite Pomodoro**, **Custom Pomodoro**, and **Stopwatch** (with laps & session logging), running accurately in the background via a foreground notification service synced live with the **`TOPR Focus Timer`** widget.
- **Calendar Daily Review + 10 PM Reminder** — Anchored at the bottom of **Manage**. Auto-saves silently across **Day · Week · Month · Year** views with focus activity heatmaps, plus an automatic nightly **10:00 PM `"Review your day"`** notification (customizable time & toggle).
- **Live Mobile Storage Backup (`TOPR/`)** — Connect any real `TOPR/` folder via Android's Storage Access Framework so every folder, task, note, image, doodle, review, and backup mirrors live:
  ```text
  TOPR/
  ├── Countdowns/countdowns.json
  ├── Tasks/
  │   ├── tasks.json
  │   └── quick_notes.json
  ├── Focus/sessions.json
  ├── DailyReview/
  │   ├── reviews.json
  │   └── YYYY-MM-DD.txt
  ├── Syllabus/<Subject>/<Chapter>/<Topic>/
  │   ├── notes/ (<note>.txt, <image/doodle>.png)
  │   └── <OptionalSubtopic>/notes/
  └── backup/topr_backup.json
  ```
  - **App Uninstall / Clear Data:** Never deletes your `TOPR/` folder. Reinstall anytime and tap **Restore from TOPR Folder**.
  - **Reset Progress:** Resets completion checkmarks to `0%` in both app and `TOPR/` storage while keeping all syllabus folders, notes, and images safe.
  - **Clear All Permanently:** Wipes both in-app data and all mirrored `TOPR/` storage folders (double confirmation required).

---

## Architecture

| Layer | Technology | Responsibility |
| --- | --- | --- |
| **Native Core** | **Rust** (`rust_core/` → `libhorizon_core.so`) | Exact countdown math, Pomodoro/Stopwatch state machine, recursive syllabus progress (incl. optional subtopics), civil calendar grid & streaks, backup JSON validation |
| **UI & OS** | **Kotlin + Jetpack Compose + Material 3** | Liquid glass components, Notes Studio + Doodle Pad, Foreground Service, Resizable AppWidget, SAF Live Folder Mirroring, 10 PM Daily Reminder |
| **Storage** | **SQLite (WAL) + SAF Mirror** | Offline-first local speed + persistent user-owned `TOPR/` backup folder |

## Building from Source

```bash
# 1. Run Rust tests & cross-compile native .so libraries
cargo test --manifest-path rust_core/Cargo.toml
./scripts/build_rust.sh

# 2. Build the release APK
gradle :app:assembleRelease
```

APK output: `app/build/outputs/apk/release/app-release.apk`

## License

Dual-licensed under either of:
- **MIT License** ([LICENSE-MIT](LICENSE-MIT))
- **Apache License, Version 2.0** ([LICENSE-APACHE](LICENSE-APACHE))

at your option.

---

<div align="center">
  <sub>Made with precision by <strong>luckyXdevelopers</strong></sub>
</div>
