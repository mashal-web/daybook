# Daybook

Daybook is a local-first personal, academic and productivity app. This repository preserves the existing web/PWA application and adds a native Android implementation.

## Platforms

- **Web/PWA:** existing HTML, CSS and JavaScript application at the repository root. It retains the installable/offline web experience and existing browser verification scripts.
- **Native Android:** Kotlin and Jetpack Compose application in `native-android/`. This is a separate implementation; it does not replace the PWA source.

## Product principles

- Offline-first and user-controlled local data.
- No automatic cloud synchronization.
- Manual backup and restore.
- No preloaded personal records or fabricated activity.
- Material 3 light/dark themes in the native Android app.

## Native Android modules

- Home/profile with editable display name and saved theme preference.
- Planner with timed and all-day events, overlap warnings, optional reminders and manual calendar-app export.
- Tasks with due-date validation.
- Budget with PKR income, expenses, transfers, refunds, accounts, categories, limits, recurring rules and savings goals.
- Prayer calculations, supported Pakistani cities, optional approximate device location, Hanafi/Shafi settings, offsets and optional reminders.
- Habits, routines, focus timer and basic focus history.
- Versioned, user-initiated backup and restore.

## Known limitations

- Native Google Calendar support is a manual one-way export through Android's calendar intent. OAuth, import and bidirectional sync are not implemented.
- Prayer and calendar alarms use inexact Android scheduling and may be delayed by battery management.
- Focus history records completed sessions; interrupted timer recovery and the full requested analytics/streak calendar remain incomplete.
- Native budget and backup storage use versioned SharedPreferences JSON; this is not a relational database and multi-store restore is not atomic.
- Permission, reboot, alarm and restore flows still require physical-device verification.
- The Android project is a debug-stage build, not a signed Play Store release.

## Build the native Android app

Open `native-android/` in Android Studio, or run:

```bash
gradle -p native-android :app:testDebugUnitTest :app:assembleDebug
```

Debug APK output:

`native-android/app/build/outputs/apk/debug/app-debug.apk`

## Documentation

- [Native Android README](native-android/README.md)
- [Product requirements](docs/PRODUCT_REQUIREMENTS.md)
- [Implementation roadmap](docs/IMPLEMENTATION_ROADMAP.md)
- Existing web/PWA implementation and release documentation remain in the repository.
