# PULSE — Personal Understanding of Life, Symptoms & Energy

[![Latest Release](https://img.shields.io/github/v/release/Jeysi2405/PULSE?label=Download%20APK&color=F9335D)](https://github.com/Jeysi2405/PULSE/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Jeysi2405/PULSE/actions/workflows/android-ci.yml)
[![License](https://img.shields.io/github/license/Jeysi2405/PULSE)](LICENSE)

PULSE is an Android cycle tracker designed to help you understand your body's patterns, symptoms, and energy.

## Features

- **Matte Obsidian Dark UI & Plus Jakarta Sans**: Dark-mode-only obsidian (`#0A090C`) and matte surface (`#16151A`) design with bundled Plus Jakarta Sans typography and unified Lucide iconography across the entire app
- **Minimalist Plain-English Home Screen**: Vertically centered hero display with plain-English cycle and fertility predictions, borderless progress bars, compact logged chips, and a clean 3-column matte action dock
- **100% Real-Data Adaptive Predictions & Accuracy Tracking**: Recency-weighted moving averages for cycle predictions based strictly on logged periods (no manual defaults required), prediction accuracy tracking with improvement prompts, and automatic cleanup of future period logs
- **Direct In-App Updates & Notifications**: Automatic background WorkManager update notifications paired with direct in-app APK download, live progress indicator, cancellation support, and seamless installer handoff
- **Floating Month & Year Calendar**: Connected period pill bands, a single-row legend, clear Today ring, and Dark-safe Day Details sheet
- **Streamlined Quick-Log Sheets**: Single-row 5-column Flow selector, progressive 1–5 Energy bar, matched Lucide symptom iconography across logging and Insights, and equal-width quick date chips
- **Interactive Insights**: Cycle Length chart, Phase Energy Wave, Top Symptoms with unified icons, formatted Cycle History, and a compact Prediction Accuracy badge
- **Profile & Privacy**: Biometric/PIN App Lock, WorkManager reminders, JSON/PDF export, and in-app updater
- **Home Screen & Polish**: Jetpack Glance home screen widget, 2-step onboarding, Splash Screen, haptics, and accessibility support

## Screenshots

| Home | Calendar | Insights | Profile |
| --- | --- | --- | --- |
| ![Home](docs/screenshots/home.png) | ![Calendar](docs/screenshots/calendar.png) | ![Insights](docs/screenshots/insights.png) | ![Profile](docs/screenshots/profile.png) |

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Room
- WorkManager
- Glance
- Core SplashScreen & Google Fonts

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/Jeysi2405/PULSE.git
   ```
2. Open the project in **Android Studio**.
3. Sync Gradle and run the app on an emulator or physical Android device.

## License

PULSE is licensed under the [MIT License](LICENSE).
