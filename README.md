# Daybook

A native Android personal, academic and productivity workspace built with Kotlin and Jetpack Compose.

## Product principles

- Android-first, offline-first and free.
- Polished Material 3 interface with light and dark themes.
- Unified workspace for planning, tasks, academic work, budgeting, prayer times and personal routines.
- No preloaded personal information or demo records.
- AI suggestions must be approved before changing user data.
- Manual backup and restore; no automatic cloud synchronization.

## Approved product decisions

- **Budget:** full budget management.
- **Prayer times:** automatic calculation, configurable location and calculation settings; Karachi is the initial default.
- **Calendar:** internal Daybook calendar plus optional Google Calendar integration.
- **Data synchronization:** user-initiated manual backup and restore.

See [Product Requirements](docs/PRODUCT_REQUIREMENTS.md) and [Implementation Roadmap](docs/IMPLEMENTATION_ROADMAP.md).

## Android project

The native application lives in [`native-android/`](native-android/). Open that directory in Android Studio.

## Build

```bash
gradle -p native-android :app:assembleDebug
```

The GitHub Actions workflow builds the Android app on configured branch pushes and pull requests.

## Current implementation status

The approved requirements describe the intended product, not completed functionality. The current baseline documented for this branch is the initial native foundation (theme, navigation and empty states). Feature completion must be verified against implementation and tests before being described as available.

## Repository layout

```text
native-android/
  app/
    src/main/
      java/com/mashal/daybook/
      AndroidManifest.xml
  build.gradle.kts
  settings.gradle.kts
  gradle.properties
docs/
  PRODUCT_REQUIREMENTS.md
  IMPLEMENTATION_ROADMAP.md
```
