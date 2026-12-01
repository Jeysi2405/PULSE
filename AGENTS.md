# AGENTS.md — PULSE (Period Tracker Android App)

## 1. Project Overview

* **App Name:** PULSE (**P**ersonal **U**nderstanding of **L**ife, **S**ymptoms & **E**nergy)

* **Repository:** `Jeysi2405/PULSE`

* **Core Purpose:** Offline-first, privacy-focused Android menstrual cycle, symptom, flow, intimacy, and energy tracking app.

* **Tech Stack:**

  * **Language:** Kotlin

  * **UI Toolkit:** Jetpack Compose (Material 3), Google Fonts (`Plus Jakarta Sans`), Android `SplashScreen` API

  * **Architecture:** MVVM with Unidirectional Data Flow (`StateFlow<PulseUiState>`)

  * **Local Storage:** Room (`PulseDatabase` with KSP & explicit schema migrations)

  * **Background Work:** WorkManager (`PeriodReminderWorker`, `UpdateCheckWorker`)

  * **Home Screen Widget:** Jetpack Glance (`PulseWidget`)

  * **Security & Privacy:** Biometric / 4-digit SHA-256 PIN App Lock (`FragmentActivity`), `android:allowBackup="false"`, zero analytics/tracking

## 2. Project Structure

* `PULSE_APK/`: Local release archive folder in the project root storing all signed release APKs (`PULSE-v1.0.apk`, `PULSE-v2.0.apk`, ..., `PULSE-v5.0.apk`).

* `app/src/main/java/.../data/local/`:

  * `entity/`: `PeriodLogEntity`, `DailyLogEntity`, `UserSettingsEntity`

  * `PulseDao.kt`, `PulseDatabase.kt` (contains sequential Room `Migration` definitions)

* `app/src/main/java/.../data/repository/`: `PulseRepository.kt` (handles DB transactions, date normalization/merging, and widget updates)

* `app/src/main/java/.../data/update/`: `UpdateChecker.kt` (GitHub Releases API), `AppUpdater.kt` (multi-stream parallel chunk APK downloader & `FileProvider` installer)

* `app/src/main/java/.../domain/`: `CycleCalculator.kt` (real-data cycle predictions, phase classification, fertility windows, and accuracy scoring)

* `app/src/main/java/.../ui/`:

  * `theme/`: `Color.kt`, `Theme.kt`, `Type.kt` (`PulseFontFamily`)

  * `navigation/`: `PulseNav` / bottom bar routes (`Home`, `Calendar`, `Insights`, `Profile`)

  * `screens/`: `HomeScreen.kt`, `CalendarScreen.kt`, `InsightsScreen.kt`, `ProfileScreen.kt`, `OnboardingScreen.kt`

  * `components/`: `CycleRing.kt`, `CycleLengthChart.kt`, `EnergyPhaseChart.kt`, `EmptyStateView.kt`, `MotionModifiers.kt`, `LogPeriodSheet.kt`, `SymptomsEnergySheet.kt`, `SexLogSheet.kt`

  * `viewmodel/`: `PulseViewModel.kt`

* `app/src/main/java/.../worker/`: `PeriodReminderWorker.kt`, `UpdateCheckWorker.kt`, `UpdateCheckScheduler.kt`

* `app/src/main/java/.../widget/`: `PulseWidget.kt`, `PulseWidgetReceiver.kt`

## 3. Build, Lint & Test Commands

* **Run Unit Tests:** `./gradlew testDebugUnitTest`

* **Build Debug APK:** `./gradlew assembleDebug`

* **Run Lint Checks:** `./gradlew lint`

* **Full Pre-Release Verification & Signed APK:** `./gradlew lint testDebugUnitTest clean assembleRelease`

* **CI Workflow:** `.github/workflows/android-ci.yml` runs `./gradlew testDebugUnitTest assembleDebug` on pushes and PRs to `main`.

## 4. Core Domain & Logic Rules (CRITICAL)

1. **No Future-Date Logging:**

   * Users may log Period, Symptoms, Flow, Energy, or Sex ONLY on `LocalDate.now()` or past dates (`!date.isAfter(LocalDate.now())`).

   * Material 3 `DatePickerDialog` `SelectableDates` must compare against UTC midnight of `LocalDate.now()` so positive timezones (e.g., `UTC+8`) never block Today.

2. **Continuous Period Merging & Priority:**

   * Adjacent or overlapping period logs (`<= 1` day gap) must always be normalized/merged into continuous `PeriodLogEntity` ranges (`startDate..endDate`).

   * Logging any date during an active/predicted period immediately converts it into a solid logged period day (`isOngoing` extended through `loggedDate`), overriding dotted predicted circles.

   * Completed periods (`!isOngoing`) must never have trailing predicted days attached immediately after `endDate`.

3. **100% Real-Data Predictions (No Manual Defaults in UI):**

   * Do not reintroduce manual default cycle/period length steppers in `ProfileScreen` or `OnboardingScreen` (keep legacy columns in `UserSettingsEntity` untouched for migration safety).

   * Compute cycle length and period duration using recency-weighted moving averages over the last 6 valid cycles (filtering cycle gaps outside `15..90` days and extreme outliers).

   * **Ovulation & Fertility Math:** Exactly **1** peak ovulation day per cycle (`nextPeriodStart.minusDays(14)`) and **6** fertile days (`-5..-1` and `+1` around ovulation), never overlapping logged period days.

4. **Database & State Safety:**

   * **NEVER** use `fallbackToDestructiveMigration()`. Always increment `PulseDatabase` version and write an explicit `Migration` with `ALTER TABLE`.

   * Always update `PulseWidget().updateAll(context)` whenever period logs, daily logs, or settings change.

   * Keep `BiometricPrompt` compatibility by ensuring `MainActivity` extends `FragmentActivity`.

## 5. UI, Theme & Design Conventions

* **Anti-Slop Design & Copy Rules (`anti-slop.md`):**

  * Before modifying any UI, typography, color, or copy, you MUST read and strictly obey `anti-slop.md` in the project root.

* **Theme Parity (Light, Dark & System):**

  * Never hardcode light or dark colors (`SurfaceWhite`, `BlushBackground`, `InkBlack`, `Color.White`, `Color.Black`, `DarkBackground`) in screens, dialogs, PIN inputs, or `ModalBottomSheet`s.

  * Always use `MaterialTheme.colorScheme` tokens (`background`, `surface`, `surfaceVariant`, `onBackground`, `onSurface`, `onSurfaceVariant`, `outlineVariant`).

  * Route theme selection strictly through `UserSettingsEntity.themeMode` (`"SYSTEM"`, `"LIGHT"`, `"DARK"`) at the root in `MainActivity.kt` and sync status/navigation bar icon appearance via `WindowInsetsControllerCompat`.

* **Flat Tonal Card System:**

  * Use flat tonal surfaces (`RoundedCornerShape(20.dp)`, `1.dp` `outlineVariant` border, `0.dp` shadow elevation) rather than heavy drop shadows.

* **Cohesive Phase Palette:**

  * Menstrual: `PulsePink` (`#F9335D`)

  * Follicular: Soft Rose (`#F497AD`)

  * Ovulation: Warm Peach (`#F6B089`) / Calendar Peak Teal (`#16A394` / `#4DD0C4`)

  * Luteal: Dusty Plum (`#9C6B9E`)

* **Bottom Sheets & Accessibility:**

  * Always use `rememberModalBottomSheetState(skipPartiallyExpanded = true)`, `navigationBarsPadding()`, `imePadding()`, and a pinned bottom `"Save Log"` button.

  * Enforce `48.dp` minimum touch targets and descriptive `contentDescription` / `semantics` labels.

  * Never pass adaptive mipmap XMLs (`R.mipmap.ic_launcher`) directly to `painterResource()`.

## 6. Security, Signing & Release Boundaries

* **Release APK Output Folder (`PULSE_APK/`):**

  * Whenever building a new signed release APK (`assembleRelease`), always copy/output the signed APK into the `PULSE_APK/` folder in the project root named `PULSE-v<versionName>.apk` (e.g., `PULSE_APK/PULSE-v5.1.apk`), creating `PULSE_APK/` if it does not exist.

* **NEVER commit or expose:** `*.jks`, `*.keystore`, `keystore.properties`, `PULSE_APK/`, or `*.apk` files. Ensure `.gitignore` includes `PULSE_APK/` and `*.apk`, and verify `git status` before every commit.

* **In-Place Upgrade Continuity:** Never change `applicationId` or `signingConfigs.release` (`pulse-release.jks`), and always increment `versionCode` by 1 so existing users can update in place via the in-app updater without losing Room data.

* **ProGuard / R8:** Keep `isMinifyEnabled = true` and `isShrinkResources = true` in `release`, ensuring `proguard-rules.pro` preserves Room entities/DAOs and JSON models.

* **GitHub Releases:** Publish the signed APK from `PULSE_APK/PULSE-vX.Y.apk` to `Jeysi2405/PULSE` via `gh release create vX.Y PULSE_APK/PULSE-vX.Y.apk ...` so `UpdateChecker` and `AppUpdater` can serve direct in-app updates.