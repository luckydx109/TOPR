# Horizon

A clean, distraction-free, open-source student productivity app for Android — built with a **native Rust core** and a **frosted liquid glass Jetpack Compose UI**.

> Designed for every student — exams, university finals, projects, coding contests, or personal milestones.

## Features

- **Precision Countdowns** — Set start date/time and target date/time for any milestone. View large remaining **days** with live ticking **hours, minutes, and seconds** directly underneath, plus elapsed progress.
- **Resizable Home Screen Widget** — Frosted glass widget supporting compact, standard, and large sizes (`resizeMode="horizontal|vertical"`). Uses Android's native `Chronometer` for smooth second-by-second countdowns without draining battery, plus exact rollover alarms calculated by Rust. Choose a different countdown per placed widget.
- **Syllabus File Explorer** — Organize **Subjects → Chapters → Topics** with breadcrumbs, completion checkmarks, automatic progress rollups, instant search, and per-topic **text notes** and **PNG/image attachments** (with pinch-to-zoom preview).
- **Focus Timer** — Four clean modes: **Standard Pomodoro**, **Infinite Pomodoro**, **Custom Pomodoro**, and **Stopwatch** (with laps & session logging). Runs accurately in the background via a foreground service with subtle alerts.
- **Daily Review Calendar** — Anchored at the bottom of the Manage tab. Auto-saves silently on edit debounce, back navigation, and backgrounding (no "Save?" popups). Organized like a calendar across **Day · Week · Month · Year** views with focus activity indicators.
- **Extra Utilities** — System / Light Glass / Dark Glass themes, 6 muted accent tints, adjustable glass frost depth, Rust-validated JSON backup/import, Markdown study summary share, and full local-first privacy.

## Architecture

- **`rust_core/` (`libhorizon_core.so`)** — Compiled for `arm64-v8a`, `armeabi-v7a`, and `x86_64` with Android NDK and 16 KB page alignment:
  - Exact countdown breakdown & widget rollover math
  - Deterministic Pomodoro & Stopwatch state machine
  - Hierarchical syllabus progress rollup
  - Civil calendar grid, year heatmap, and streak calculator
  - Backup JSON schema validator
- **`app/` (Kotlin + Jetpack Compose + Material 3)** — Edge-to-edge non-bouncy UI, hardware `RenderEffect` ambient blur on Android 12+, WAL-mode SQLite persistence, Storage Access Framework backups, and responsive `AppWidgetProvider`.

## Building from Source

### Prerequisites
- JDK 17 or 21
- Android SDK (API 35) & NDK r27+
- Rust toolchain with Android targets:
  ```bash
  rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
  ```

### Build Steps
1. Run Rust unit tests & cross-compile native `.so` libraries:
   ```bash
   cargo test --manifest-path rust_core/Cargo.toml
   ./scripts/build_rust.sh
   ```
2. Build the release APK:
   ```bash
   gradle :app:assembleRelease
   ```
   Output APK: `app/build/outputs/apk/release/app-release.apk`

## License

MIT License — see [LICENSE](LICENSE).
