# Daybook Android

Native Android rebuild using Kotlin, Jetpack Compose and Material 3.

## Product rules

- Android-first, offline-first and free.
- Colorful, polished UI with light and dark themes.
- No seeded personal data or demo records.
- Users add their own classes, timetable, subjects, tasks, routines and goals.
- AI actions that modify user data require explicit approval.
- Manual backup and restore are required.

## Build

Open this directory in Android Studio, or run:

```bash
gradle :app:assembleDebug
```

The GitHub Actions workflow builds a debug APK on the rebuild branch.

## Current scope

The current code is the UI and build foundation only. Home, Planner, Tasks and Insights navigation are present. Their empty states are intentional. Database persistence and feature workflows will be added in separate, tested implementation phases.

## Dependency policy

Keep dependencies minimal. Add a library only when production code uses it. Avoid duplicate UI frameworks, unused navigation/state packages and legacy web/Capacitor dependencies.
