# Daybook Android

A clean native Android rebuild of Daybook using Kotlin and Jetpack Compose.

## Product rules

- Android-first, offline-first, free.
- No preloaded personal data.
- No default classes, subjects, assignments, routines, prayer records, or timetable entries.
- Users create and configure all personal information themselves.
- AI-proposed changes require explicit user approval.
- Manual backup and restore are required product capabilities.

## Open the project

Open the `native-android` directory in Android Studio.

## Current foundation

- Native Kotlin Android application.
- Jetpack Compose and Material 3.
- Custom colorful light/dark color schemes.
- Initial Home, Planner, Tasks, and Insights navigation.
- Empty-state-first screens; no user-specific academic content is bundled.

## Build

Use Android Studio with a compatible Android Gradle Plugin 9.4 toolchain and JDK 17 or the JDK version required by that toolchain. Build the `:app:assembleDebug` task.

## Product implementation status

This is the initial UI and build foundation, not a complete productivity app. Database, task CRUD, planner CRUD, settings persistence, backup, notifications, analytics, and AI will be implemented in later phases with tests.


## CI

The `Native Android build` workflow installs Android platform 36 and Gradle 9.6, then assembles a debug APK. The APK is published as a GitHub Actions artifact after a successful build.
