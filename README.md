# CycleCare

**Understand Your Cycle, Understand Your Body.**

CycleCare is an offline-first, privacy-focused native Android menstrual health management and cycle prediction application built with Kotlin, Jetpack Compose, Material Design 3, Room Database, DataStore, WorkManager, and Android Keystore encryption.

## Key Features

- **5-Step Welcoming Onboarding**: Collects optional cycle baseline details, reminder preferences, and explicit privacy/health consent with zero account requirement.
- **Home Dashboard**: Time-of-day greeting, circular cycle progress visualization, next estimated period countdown, prediction confidence indicator, period start confirmation prompt (never auto-assumes predicted periods), today's logged symptoms, and quick actions.
- **Interactive Cycle Calendar**: Monthly grid with distinct indicators for actual periods (dark pink), predicted periods (light pink), estimated ovulation (purple, when sufficient history exists), estimated fertile window, today, and selected date details.
- **Period Management**: Log, edit, and delete periods with flow intensity (`Spotting`, `Light`, `Medium`, `Heavy`), encrypted personal notes, and validation against overlapping or future dates.
- **Daily Symptom & Wellness Tracker**: Track physical and emotional symptoms with `Mild`/`Moderate`/`Severe` intensity, sleep quality, energy level, appetite, flow, and personal notes.
- **Deterministic Statistical Prediction Engine**: Calculates consecutive cycle lengths, mean, median, min, max, sample standard deviation, recent trend, prediction intervals, confidence categories (`Preliminary`, `Moderate`, `Limited reliability`), and cycle phase estimates without generative AI or randomness.
- **Cycle & Health Insights**: Custom Compose Canvas line chart for cycle trends, symptom frequency bar chart, symptoms by estimated cycle phase, mood patterns, pain intensity trends, and monthly summaries.
- **Local Notifications (WorkManager)**: Discreet lock-screen reminders for upcoming periods, daily symptom check-ins, period start confirmation, and custom personal reminders with `BOOT_COMPLETED` rescheduling.
- **Privacy & Data Control**: Local-only Room persistence, Android Keystore AES-256-GCM note encryption, CSV and JSON export/import via Storage Access Framework and Share Sheet, and full local record deletion.

## Architecture

- `data/database/` — Room entities, TypeConverters, DAOs, and `CycleCareDatabase`
- `data/preferences/` — Jetpack DataStore launch & privacy flags
- `data/repository/` — `CycleCareRepository` with date/overlap validation, encryption, and CSV/JSON serialization
- `domain/model/` — Domain enums and cycle analysis models
- `domain/prediction/` — `CyclePredictionEngine` deterministic statistical engine
- `domain/usecase/` — `CycleAnalyticsCalculator`
- `notifications/` — `NotificationHelper`, `ReminderWorker`, `ReminderScheduler`, `BootReceiver`
- `security/` — `KeystoreCryptoManager`
- `presentation/` — `CycleCareViewModel` and Compose screens (`onboarding`, `dashboard`, `calendar`, `tracking`, `insights`, `settings`, `navigation`)
- `ui/theme/` & `ui/components/` — Material 3 theme (light & dark), custom typography, and Canvas components

## Build & Test Instructions

### Open in Android Studio
1. Open the project root directory in Android Studio (Meerkat / Ladybug or newer with JDK 17/21 and Android SDK 36).
2. Allow Gradle sync to complete.
3. Run the `app` configuration on an Android Emulator or physical Android device (minSdk 24, targetSdk 36).

### Command Line Build & Tests
```bash
# Build debug APK
gradle :app:assembleDebug

# Run all unit, Room database, and Robolectric Compose UI tests
gradle :app:testDebugUnitTest
```
