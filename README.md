# Daybook

A clean, native Android productivity app built with Kotlin and Jetpack Compose.

## Product principles

- Android-first, offline-first and free.
- Colorful, polished interface with light and dark themes.
- Unified workspace with independently accessible modules.
- No preloaded personal information or demo records.
- Users add their own classes, timetable, subjects, tasks, routines and goals.
- AI suggestions never change user data without explicit approval.
- Manual backup and restore.

## Android project

The native application lives in [`native-android/`](native-android/).

Open that directory in Android Studio. The project uses Kotlin, Jetpack Compose, Material 3 and Gradle Kotlin DSL.

## Build

Run the Gradle task:

```bash
gradle -p native-android :app:assembleDebug
```

The GitHub Actions workflow builds a debug APK on pushes to the native rebuild branch and on pull requests targeting `main`.

## Current implementation scope

The initial foundation includes:
- Custom light and dark color schemes.
- Home, Planner, Tasks and Insights navigation.
- Empty states without seeded personal data.
- A minimal Android build configuration.

Database persistence, functional task and calendar workflows, settings, notifications, backup, analytics and AI are not yet implemented. They will be added incrementally with tests.

## Repository layout

```text
native-android/
  app/
    src/main/
      java/com/mashal/daybook/
        MainActivity.kt
        ui/
        ui/theme/
      AndroidManifest.xml
  build.gradle.kts
  settings.gradle.kts
  gradle.properties
```
