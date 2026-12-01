# PULSE — Personal Understanding of Life, Symptoms & Energy

[![Latest Release](https://img.shields.io/github/v/release/Jeysi2405/PULSE?label=Download%20APK&color=F9335D)](https://github.com/Jeysi2405/PULSE/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Jeysi2405/PULSE/actions/workflows/android-ci.yml)
[![License](https://img.shields.io/github/license/Jeysi2405/PULSE)](LICENSE)

PULSE is an Android cycle tracker designed to help you understand your body's patterns, symptoms, and energy.

## Features

- **Ultra-Minimal Dark Onboarding**: 3-step onboarding with circular PULSE logo, inline custom dark calendar, and staggered entrance animations
- **Matte Obsidian Dark UI & Tabler Icons**: Dark-mode-only obsidian (`#0A090C`) and borderless matte surface (`#141318`) design with bundled Plus Jakarta Sans typography and unified Tabler outline iconography across the entire app
- **Minimalist Plain-English Home Screen**: Vertically centered single-line animated hero transitions, spring-animated progress tracks and segmented dashes, compact logged chips, and a 3-column matte action dock
- **Borderless Quick-Log Sheets & Custom Date Picker**: Matte `#111015` / `#1A1820` sheets with an inline custom dark calendar, single-row 5-option Flow selector, crystal-clear 5-segment Energy selector, and unified Tabler icons
- **Tactile Micro-Interactions & Fast Launch**: Tap-scale spring animation (`0.85f` to `1.0f`) on clickable icons with haptic feedback, plus a fast app-opening splash and entrance reveal (`<= 240ms`, zero startup delay)
- **100% Real-Data Adaptive Predictions & Accuracy Tracking**: Recency-weighted moving averages for cycle predictions based strictly on logged periods (no manual defaults required), prediction accuracy tracking with improvement prompts, and automatic cleanup of future period logs
- **Direct In-App Updates & Notifications**: Automatic background WorkManager update notifications paired with a redesigned flat Update Dialog, direct in-app APK download, live progress indicator, cancellation support, and seamless installer handoff
- **Matte Obsidian Month & Year Calendar**: Borderless Month and unclipped 12-month Year views, connected period bands, circular mini-date markers, single-row legend, cached calendar date sets, and a 3-column matte Day Details action dock
- **Minimal Insights**: Flat borderless cards, plain-English cycle stages (Period, After Period, Ovulation, Before Period), simplified Cycle Length and Energy trend charts, Top Symptoms, and clean Cycle History
- **Redesigned Profile, App Lock & Security Hardening**: Personal Cycle Profile summary card, borderless settings sections, redesigned App Lock keypad screen, salted PBKDF2 PIN hashing, `FLAG_SECURE` privacy protection, 5 MB validated JSON backup imports, `usesCleartextTraffic="false"`, WorkManager reminders, PDF export, and off-main-thread IO/calculations
- **Home Screen & Polish**: Jetpack Glance home screen widget, Splash Screen, and accessibility support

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
