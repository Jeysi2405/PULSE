# PULSE — Personal Understanding of Life, Symptoms & Energy

[![Latest Release](https://img.shields.io/github/v/release/Jeysi2405/PULSE?label=Download%20APK&color=F9335D)](https://github.com/Jeysi2405/PULSE/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Jeysi2405/PULSE/actions/workflows/android-ci.yml)
[![License](https://img.shields.io/github/license/Jeysi2405/PULSE)](LICENSE)

PULSE is an Android cycle tracker designed to help you understand your body's patterns, symptoms, and energy.

## Features

- **100% Real-Data Adaptive Predictions & Accuracy Tracking**: Recency-weighted moving averages for cycle predictions based strictly on logged periods (no manual defaults required), prediction accuracy tracking with improvement prompts, and automatic cleanup of future period logs
- **Direct In-App Updates & Notifications**: Automatic background WorkManager update notifications paired with direct in-app APK download, live progress indicator, cancellation support, and seamless installer handoff
- **Calendar Dark Mode & Geometry**: Full Dark Mode theme parity across Month and Year views, true circular single-day highlights, clear Today ring, and Dark-safe Day Details sheet
- **Upgraded Cycle Ring & Home Feed**: True phase arc gaps, inset day indicator, horizontally scrollable daily logged summary pills, active quick-log badges, and a dynamic Edit Period CTA
- **Streamlined Quick-Log Sheets**: Single-row scrollable Flow selector, progressive 1–5 Energy bar, matched symptom iconography across logging and Insights, and cleaner Log Period sheet
- **Floating Month Calendar**: Connected period pill bands, a single-row legend, a crisp Today ring, and a crisp Year view
- **Interactive Insights**: Cycle Length chart, Phase Energy Wave, Top Symptoms with unified icons, formatted Cycle History, and a compact Prediction Accuracy badge
- **Profile & Reliability**: Biometric/PIN App Lock, WorkManager reminders, Light/Dark/System themes, JSON/PDF export, and in-app updater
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
