<div align="center">

<img src="assets/logo.png" width="112" alt="TOPR Logo" style="border-radius: 26px;" />

# TOPR

**Precision Student Productivity · Emerald Liquid Glass UI · Native Rust Core**

*Made by **luckyXdevelopers***

[![Download APK](https://img.shields.io/badge/Download%20APK-v2.8.0%20(Release)-2F7D63?style=for-the-badge&logo=android&logoColor=white)](https://github.com/luckydx109/TOPR/raw/main/releases/TOPR-v2.8.0-release.apk)
[![License: MIT / Apache-2.0](https://img.shields.io/badge/License-MIT%20%7C%20Apache--2.0-05553C?style=for-the-badge)](LICENSE-MIT)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–35)-0B7A54?style=for-the-badge&logo=android&logoColor=white)](https://github.com/luckydx109/TOPR/releases)

<br/>

**[⬇️ Direct Download — TOPR-v2.8.0-release.apk](https://github.com/luckydx109/TOPR/raw/main/releases/TOPR-v2.8.0-release.apk)**  
*(Fast direct install for Android 8.0+ · `arm64-v8a`, `armeabi-v7a`, `x86_64` · 16 KB page aligned)*

<br/>

<img src="assets/TOPR%20Study%20Planner%20Showcase.png" alt="TOPR App Preview Screens" width="100%" />

</div>

---

## Why TOPR?

**TOPR** is a fast, clutter-free, open-source productivity companion designed for **every student** — school exams, university finals, competitive prep, coding contests, research deadlines, or personal goals. Built with a **native Rust calculation engine**, **Apple iOS-inspired soft bold rounded typography (Nunito, SIL OFL 1.1)**, **creative per-tab choreography**, **11 presets (Default + Minimal + 5 Dark + 4 Light)**, **WCAG Auto Contrast Lock**, and a **real light-bending optical glass Jetpack Compose UI**.

## Key Features

- **Glass Auto-Inset, Stability Hardening, UI Alignment & Live Studio Sync** *(New in v2.8.0)* —
  - **Auto-adjusting glass thickness:** Increasing glass thickness or border width on any shape, card, button, switch, segmented control, progress bar, bottom nav pill, or home widget now automatically scales inner padding, icon size, and track height so text, symbols, and bars never spill past glass boundaries.
  - **App-wide crash & freeze hardening:** Guarded all SharedPreferences reads/writes, JNI calls (with full JVM fallbacks), AGSL shaders (NaN/Infinity safe), foreground timer service transitions (`startForeground` safety), SQLite transactions, bitmap/PNG compression, SAF streaming I/O, backup validation before clearing data, and widget/notification/picker `PendingIntent` & launcher calls.
  - **Synced Appearance Studio & presets:** All 11 templates derive their 6 shape styles from each preset's own tuned parameters; master Lens/Depth/Motion sliders and Quick Intensity presets propagate cleanly to shapes; HSV sliders stay synced with swatches, resets, and presets; added a live progress bar inside the Shapes preview card.
  - **Clean responsive alignment:** Adaptive countdown & focus dial sizing, safe bottom navigation insets across sheets & Daily Review, scrollable swatch rows, ellipsis/padding protection for narrow screens and large system fonts, and responsive `TimePicker` / `Doodle Pad` / Image Viewer dialogs.
- **New `Default` & Ultra-Light `Minimal` Templates, 15 Shape Controls & Battery Fixes** *(v2.7.0)* —
  - New signature **`Default`** template (`#090B14 → #000000` OLED midnight slate with deep sapphire `#133E6A` glass, tuned optical lens & scroll edges, zero idle background animations) ships out of the box and sits right alongside **`Minimal`**, **`Logo`**, **`Obsidian`**, **`Crystal`**, **`Lens`**, **`Nebula`**, **`Frost`**, **`Daylight`**, **`Pearl`**, and **`Sand`**.
  - New **`Minimal`** template turns **OFF** all liquid glass effects, shaders, blurs, live backgrounds, ambient orbs, light rays, scroll edge warps, bounce, morph, and touch ripples for maximum battery life and cool thermals.
  - Upgraded all 6 shape categories (`Selector`, `Bars`, `Boxes`, `Switches`, `Controls`, `Widgets`) with **15 direct bar-grade controls** (zero muffled blending), progressive **`Touch Ripple` / `Outer Glow` / `Bounce`** curves (`0% = off/soft · 50% = medium · 100% = harsh`), and smart `backdropLayer` / capsule shader skipping to eliminate idle GPU drain.
  - Added **`Ambient Idle Animations`** battery toggle in **Appearance Studio → Motion**.
- **Unified Shape Materials Studio, 3D Liquid Switch & Refracting Selector** *(v2.6.0)* —
  - New **`Shapes`** tab in **Appearance Studio** groups every UI element into **common categories** (`All`, `Selector`, `Bars`, `Boxes`, `Switches`, `Controls`, `Widgets`) so you can customize **all shapes together** in one sweep or tune each category individually.
  - Per-category controls for **Thickness**, **Opacity / Heavy**, **3D Depth**, **Inner Light**, **Light Bend** *(real optical bevel & subtle prism edge dispersion — zero waves)*, **Magnification**, **Bounce**, and feathered **Touch Ripple**, plus **`Clear / Thick / Liquid / Heavy`** presets and a live interactive preview.
  - Moving **`Selector`** pill inside both the floating bottom section bar and every segmented control (Focus, Tasks, Manage) now renders its own thick-glass optical bevel, bounce elasticity, touch ripple, and live AGSL lens bending/magnification (Android 13+) — edited separately from background **`Bars`**.
  - App-wide bespoke 3D **`GlassLiquidSwitch`** replaces every toggle switch with an elastic droplet thumb, optical glass rim, and tap ripple. **`Boxes`** and all 3 home screen **`Widgets`** default to thicker, heavier sculpted glass.
- **Dynamic Pill-Shaped Bar Mask, PNG-8 Compression, Image Download & Light Ray Toggle** *(v2.5.0)* —
  - Content now flows directly **behind** the floating bottom section bar so the AGSL thick-glass lens bends real UI pixels *aar-paar*, while a live `cornerScale`-synced pill mask (`opticalSectionBarShapeMask`) strictly erases everything below or outside its exact curved lower rim.
  - Notes image uploads automatically compress from **MB → KB** via a pure-Kotlin adaptive **PNG-8** encoder (`PngCompressor.kt`, **always `.png` — never JPEG**), with a one-tap **`Download`** button inside the full-screen image viewer (`Pictures/TOPR/`) and auto-expanding Notes editor height so every line of text stays visible.
  - Added a battery-saving **`Shining Light Ray`** on/off toggle (`sheenSweepEnabled`, default `false` — stops idle `rememberInfiniteTransition`) inside **Appearance Studio** (`Depth` & `Motion` tabs).
- **Scroll & Slide Liquid Glass Controls** *(v2.4.0)* —
  - Dedicated **`Scroll & Slide Liquid Glass`** card inside **Appearance Studio** (100% independent of bottom Section Bar settings) with **`Off / Soft / Liquid / Deep`** presets plus sliders for **Direction (Inward ↔ Outward)**, **Intensity**, **Bend Amount**, **Morph / Arch**, **Depth Roll**, **Soft Blur**, **Size / Reach (`18–96 dp`)**, **Alpha Fade**, and a **Horizontal Strips** toggle.
- **Seamless Inward Liquid-Glass Scroll Edges** *(v2.3.0)* —
  - Single-pass AGSL shaders (`LIQUID_SCROLL_WARP_AGSL` + `HORIZONTAL_LIQUID_AGSL`, Android 13+) with **zero tint, zero grey smudge, and zero seam lines**, plus clean **`Waves`** & scroll-light removal and transparent edge-to-edge navigation bar.
- **Pinned Headers & Strict Section Bar Boundary** *(v2.2.0)* —
  - All section headers (`Dates`, `Tasks`, `Syllabus`, `Focus`, `Manage`, `Daily Review`, `Appearance Studio`) stay pinned cleanly at the top while pages scroll underneath.
  - Strict bottom scroll boundary locked to the floating section bar's lower rim, unclipped 3D glass badges across `Manage`, and crisp white icons on saturated iOS accents (`#0A84FF` Blue, Emerald, Indigo, etc.).
- **Creative Liquid Animations** —
  - **Unique Per-Tab Transitions** (`Unique`, `Morph`, `3D Fold`, `Slide`), **Elastic Mercury Bottom Bar & Segmented Pills**, **Staggered Card Cascade**, **Odometer Rolling Digit Flips**, **Path-Drawn Checkmark + 8-Ray Spark Burst**, **Focus Orbit Halo Comet**, **Hero Glass Sheen Sweep**, and **Living Empty-State Orbs**.
- **Soft Bold iOS Typography & Auto Contrast Lock** — Bundled static **Nunito** weights (`500–800`), concise low-clutter labels, symmetrical `20.dp` grid alignment, and automatic luminance checking (`onAccent`, `accentText`, `resolveWidgetDark`).
- **9 Dark & Light Glass Templates + Expanded Studio** —
  - **5 Dark Templates** (`Logo`, `Obsidian`, `Crystal`, `Lens`, `Nebula`) + **4 Light Templates** (`Frost`, `Daylight`, `Pearl`, `Sand`) with **`All / Dark / Light`** filter and live visual swatch cards.
  - **Quick Intensity Boost** (`Subtle / Balanced / Pro / Ultra`), **4 Soft Live Backgrounds** (`Aurora`, `Mesh`, `Bokeh`, `Silk`), **AGSL Thick-Glass Lens Shader (Android 13+)**, **Spacing Density**, **Keep Screen On**, separated **Haptics / Sound** toggles, and a **7-Day Focus Bar Chart** in Manage.
- **Precision Countdowns** — Set exact start and target date/time for any milestone. Displays bold remaining **days** above live ticking **HRS : MIN : SEC** with rolling digits and elapsed progress.
- **Unified Tasks · To-Do · Daily Notes Hub** — One clean workspace combining **Tasks** (with priority cycle indicator), **To-Do**, and **Daily Quick Notes** (with silent auto-save). Quick-swap items between `Task ↔ To-Do`, collapse/clear completed items, and stay organized without clutter.
- **3 Resizable Glass-Synced Home Screen Widgets** —
  - Live **`glassTint`** syncs your section bar's glass gradient, border thickness, corners, and depth onto all 3 widgets with luminance-matched text polarity (`resolveWidgetDark`), safe Binder IPC bitmap sizing, closed DB handles, and async `goAsync()` widget task toggles.
  - **`TOPR Countdown`** — Compact, standard, and large layouts with native `Chronometer` ticking and Rust rollover alarms.
  - **`TOPR Tasks & Notes`** — Switch live between **`Tasks | To-Do | Notes`** tabs right on the home screen and tick/complete items directly.
  - **`TOPR Focus Timer`** — Switch between **Standard Pomodoro (`Std`)**, **Infinite Pomodoro (`Inf`)**, and **Stopwatch (`Watch`)** live with **Start / Pause / Reset** controls. Tap **`Custom`** to open Custom setup.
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
