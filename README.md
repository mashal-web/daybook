# Daybook

A native Android personal, academic and productivity workspace built with Kotlin and Jetpack Compose.

## Product principles

- Android-first and offline-first.
- Material 3 interface with light and dark themes.
- Local user-controlled data; no automatic cloud synchronization.
- Manual backup and restore.
- No preloaded personal records or demo data.

## Implemented modules

- **Home and profile:** editable display name, personalized greeting and persistent theme preference.
- **Planner:** internal calendar events, month/week/day navigation, all-day and timed events, overlap warnings, optional reminders and manual export through Android's calendar app chooser.
- **Tasks:** locally stored tasks with due-date validation.
- **Budget:** PKR transactions, income, expenses, transfers, refunds, accounts, categories, monthly/category limits, recurring rules and savings goals.
- **Prayer:** Adhan-based calculations, supported Pakistani cities, optional approximate device location, calculation method and Hanafi/Shafi settings, offsets and optional reminders.
- **Personal systems:** habits, routines, focus timer and basic focus history.
- **Backup:** versioned, user-initiated local export and restore.

## Important limitations

- Google Calendar support is currently a manual one-way export using Android's calendar insertion intent. Direct Google account OAuth, import and bidirectional/background sync are not implemented.
- Prayer and calendar alarms use Android's inexact scheduling APIs and can be delayed by battery management. Compare prayer times with a trusted local timetable.
- Focus history currently records completed sessions; durable recovery of an interrupted timer and the full requested analytics/streak calendar remain future work.
- Budget and backup persistence currently use versioned SharedPreferences JSON. This is not a relational database and multi-store restore is not atomic.
- Device-specific permission, reboot, alarm and restore behavior still requires physical-device testing.
- This project is a debug-stage build, not a signed Play Store release.

See [Product Requirements](docs/PRODUCT_REQUIREMENTS.md) and [Implementation Roadmap](docs/IMPLEMENTATION_ROADMAP.md) for scope and remaining verification.

## Android project

Open the native-android directory in Android Studio.

### Build locally

```bash
gradle -p native-android :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is generated at:

native-android/app/build/outputs/apk/debug/app-debug.apk

## Repository layout

```text
native-android/
  app/
    src/main/
      java/com/mashal/daybook/
      AndroidManifest.xml
  build.gradle.kts
  settings.gradle.kts
docs/
  PRODUCT_REQUIREMENTS.md
  IMPLEMENTATION_ROADMAP.md
```
