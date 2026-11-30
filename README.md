# PULSE — Personal Understanding of Life, Symptoms & Energy

[![Latest Release](https://img.shields.io/github/v/release/Jeysi2405/PULSE?label=Download%20APK&color=F9335D)](https://github.com/Jeysi2405/PULSE/releases/latest)
[![Build Status](https://github.com/Jeysi2405/PULSE/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Jeysi2405/PULSE/actions/workflows/android-ci.yml)
[![License](https://img.shields.io/github/license/Jeysi2405/PULSE)](LICENSE)

PULSE is an Android cycle tracker designed to help you understand your body's patterns, symptoms, and energy.

## Features (v3.3)

- **Redesigned Flat Tonal Insights**: Modern flat tonal cards with subtle borders across all Insights cards and charts
- **KPI Source Badges & Ghosted Chart Empty State**: `Default` and `Logged` tonal pills on Avg Cycle and Avg Period cards, plus faded preview bars when fewer than 2 cycles are logged
- **Upgraded Energy Trend & Phase Energy Wave**: Simplified 5-dot Energy Trend score and Phase Energy Wave with 1/3/5 Y-axis gridlines, cohesive phase colors, and hollow unlogged phase dots
- **Polished Top Symptoms & Cycle History**: Leading symptom icons, compact count pills (`1x`, `3x`), soft rounded frequency tracks, clean date ranges, and `Ongoing` status badges
- **Floating Month Calendar View**: Open layout floating on theme background with subtle dividers and single-row legend
- **Continuous Pill Bands**: Connected horizontal period and predicted flow bands with rounded caps and active flow predictions
- **Crisp Today Ring Indicator**: Distinct 2.dp outer contrast ring around Today's date cell and floating "Today" jump chip
- **Aligned Month & Year Controls**: Grid-aligned weekday headers, context-aware Year switcher, and uniform 3-column Year cards
- **Unclipped Year View Cards**: Unclipped mini dates with fixed square cell boxes and 6 fixed week rows per month
- **Redesigned Floating Cycle Ring**: Clean floating canvas ring with cohesive phase colors, rounded arc gaps, and active period day status
- **Flat Tonal Action Squircles**: Modern quick-action buttons with subtle borders and icon updates
- **Upgraded Quick-Log Bottom Sheets**: Material 3 date pickers, leading symptom icons, 5-segment energy bar, and full-width tonal sex option cards
- **Guided Onboarding**: Smooth initial setup flow for last period date, cycle preferences, and reminders
- **Plus Jakarta Sans Typography**: Modern typography powered by Google Fonts downloadable fonts with offline fallback
- **Interactive Pure-Compose Charts**: Interactive cycle length bar chart and phase energy wave chart
- **Android SplashScreen API**: Seamless system splash screen matching theme palette
- **Motion, Spring Animations & Haptics**: Spring scale interactions, tab transitions, and haptic feedback
- **Swipeable Week Strip**: Horizontal pager week navigation with a "Today" quick-return chip
- **Tap-to-Range Period Logging**: Direct calendar grid range selection for fast period logging
- **Undo Support**: Instant restoration for deleted cycle records via snackbar actions
- **Predictive Back & Accessibility**: Full Android Predictive Back support and WCAG AA contrast compliance
- **Cycle & Health Tracking**: Month/year calendar views, daily symptom/flow/sex/energy logging, and predictions
- **Reminders & Security**: WorkManager notifications, biometric and PIN app lock
- **Data Mobility**: Local JSON backup/restore and PDF cycle report exporter
- **Widget & System Themes**: Jetpack Glance home screen widget and Light/Dark mode themes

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
