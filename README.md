# Daybook — Native Android

Daybook is an offline-first native Android productivity application built with Kotlin, Jetpack Compose and Material 3. This repository contains the Android application only; the former web/PWA and Capacitor application has been retired from this branch.

## Requirements

- Android Studio with support for Android Gradle Plugin 9.4.0.
- JDK 21.
- Android SDK Platform 36 and Android SDK Build Tools 36.0.0.
- Gradle 9.6.0 for command-line builds. The original project did not include a Gradle Wrapper; CI installs the pinned Gradle distribution. Do not substitute an arbitrary Gradle version.

## Open and build

1. Clone the repository and check out `rebuild/android-native`.
2. Open the repository root in Android Studio (the root contains `settings.gradle.kts`).
3. Install Android SDK Platform 36 and accept the SDK licences.
4. Set Gradle JDK to JDK 21 in Android Studio.
5. Sync Gradle, then run the app configuration on an Android 8.0+ device or emulator.

Command-line build from the repository root:

```bash
gradle --version
gradle clean
gradle :app:assembleDebug
```

The application ID remains `com.mashal.daybook`; minimum SDK is 26 and target/compile SDK is 36. Version defaults to code `1` and name `1.0.0`; override with `-PdaybookVersionCode=...` and `-PdaybookVersionName=...`.

## Tests and quality checks

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleAndroidTest
gradle :app:lintDebug
gradle :app:connectedDebugAndroidTest
```

- Unit tests run on the JVM.
- Instrumentation tests require a connected device or emulator; CI provisions an Android emulator.
- Lint runs the Android Gradle Plugin's debug lint checks.
- Release configuration is validated with `gradle :app:assembleRelease`. Release signing is configured only through the four `DAYBOOK_UPLOAD_*` environment variables documented in [release guidance](docs/android/RELEASE_CHECKLIST.md). Never commit signing material.

## Debug APK

Build with `gradle :app:assembleDebug`. The APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

The Android CI workflow also uploads this APK as the `daybook-debug-apk` artifact on successful builds. A debug APK is for testing and is not a Play Store release.

## Architecture

- **UI:** Jetpack Compose + Material 3, navigation and theme.
- **Application:** `DaybookApplication`, `MainActivity`, application container.
- **Data:** Room database, DAOs/entities, repositories, DataStore and SharedPreferences.
- **Background work:** WorkManager, reminder schedulers, broadcast receivers and native notifications.
- **Device integration:** Glance home-screen widgets, Android document picker backup/restore, deep links and optional coarse location for prayer calculations.
- **Tests:** JVM unit tests and Android instrumentation tests, including database, legacy-preference migration, navigation, reminders/widgets and backup/restore coverage.

The project intentionally retains its existing implementation rather than recreating screens or data layers. The root Gradle project uses the existing `:app` module.

## Existing functionality

The native implementation includes the Today dashboard, tasks, planner/calendar, projects, academic courses, habits, routines, focus sessions, wellbeing check-ins, prayer timetable and reminders, budget tools, backup/restore, widgets, notifications, deep links and light/dark themes. Refer to [native feature and release notes](docs/android/README.md).

## Data safety and compatibility

The Room database name, application ID, database version and historical migrations are retained. The SharedPreferences compatibility snapshot/import logic and versioned backup readers are retained. No destructive migration or data reset is part of repository cleanup. See [privacy](docs/android/PRIVACY.md), [migration architecture](docs/phase-1/STORAGE_AND_MIGRATION_PLAN.md) and [Phase 2 legacy compatibility plan](docs/phase-2/LEGACY_COMPATIBILITY_PLAN.md).

## CI

[Android CI](.github/workflows/android.yml) is the single active build workflow. It runs JVM tests, Android lint, debug and release build validation, assembles the instrumentation APK, runs device tests on an emulator and uploads the debug APK and test reports. The workflow is scoped to this native-only branch and pull requests targeting it.

## Documentation

- [Native application overview](docs/android/README.md)
- [Cleanup audit and preservation report](docs/android/PHASE_0_CLEANUP_REPORT.md)
- [Release checklist](docs/android/RELEASE_CHECKLIST.md)
- [Privacy notes](docs/android/PRIVACY.md)
- [Play Store listing draft](docs/android/PLAY_STORE_LISTING.md)
- [Product requirements](docs/PRODUCT_REQUIREMENTS.md)
- [Implementation roadmap](docs/IMPLEMENTATION_ROADMAP.md)
