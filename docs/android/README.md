# Daybook Android

Native Android application built with Kotlin, Jetpack Compose and Material 3.

## Product rules

- Android-first, offline-first and free.
- Colorful, polished interface with light and dark themes.
- No seeded personal data or fabricated sample records.
- User-controlled manual JSON backup and restore.
- Assistant actions that change user records must require explicit approval.
- No cloud sync or external AI requests are made by this build.

## Current modules

- Home dashboard, editable profile name and persistent light/dark theme preference.
- Tasks: create, edit, complete/reopen and delete, with optional due-date validation.
- Planner: create, edit and delete dated events, with ISO date and chronological time-range validation.
- Work: project tracking, academic courses, habits, daily routines, focus timer, wellbeing check-in, automatic prayer timetable and backup/assistant information.
- Insights: local activity summary.

Native storage is offline-first. Room stores structured records for database-backed features; DataStore and SharedPreferences remain in use for settings and compatibility with older Daybook data. Some dashboard views still read legacy preference snapshots, so the data-source consolidation described in the Phase 5 QA report remains unfinished.

## Backup and restore

Open **Work → Backup & AI**.

- Export creates a version-4 JSON backup through Android's document picker.
- Version 4 includes shared task/planner/work data, personal systems, profile/theme, budget and prayer settings.
- Restore validates the Daybook format/version and included stores before changing data, asks for confirmation and replaces the included records.
- Version-1, version-2 and version-3 backups remain importable with their original store coverage.
- Keep exported backups in a safe location. Anyone with access to an unencrypted backup file can read its contents.
- Restore should be tested with a real device backup before relying on it as the only copy.

## Prayer times

- Offline prayer calculations using the Adhan Kotlin library, with Karachi as the default city and calculation method.
- Manual selection of supported Pakistani cities or optional approximate device location (coarse location permission only).
- Hanafi/Shafi Asr selection, calculation method selection and per-prayer minute adjustments.
- Daily and 30-day timetable, next-prayer countdown and opt-in notifications.
- Reminder alarms are rescheduled after device boot, date changes and timezone changes. Android may delay inexact alarms; notification delivery depends on the user's notification permission and device settings.
- Prayer times can differ from a local mosque timetable; users should compare and adjust them where needed.

## AI status

The AI provider is not connected. The screen documents the approval-first policy but does not claim to provide live AI responses. A provider, secure backend/proxy and explicit action-review implementation are still required before enabling AI features. Do not place a private provider API key in the Android app.

## Build and verification

From this directory:

```bash
gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleAndroidTest
```

The application ID is `com.mashal.daybook`, with minimum Android 8.0 (API 26) and target/compile API 36. The default release version is `1.0.0` (version code `1`); override it with `-PdaybookVersionCode=...` and `-PdaybookVersionName=...`.

Run the Compose navigation smoke test on a connected Android device or emulator:

```bash
gradle :app:connectedDebugAndroidTest
```

GitHub Actions runs local JVM validation tests, compiles the debug APK and Android instrumentation-test APK, then boots an Android emulator and runs Compose UI tests. Passing CI is necessary but does not replace final physical-device QA.

GitHub Actions builds a debug APK for pushes to `rebuild/android-native` and pull requests targeting `main`. Download the `daybook-debug-apk` artifact from a successful workflow run.

A debug APK is for testing, not a signed production release.

## Release readiness checklist

- [ ] Confirm latest GitHub Actions build succeeds.
- [ ] Install and test on a physical Android device.
- [ ] Test task, event, project and course CRUD and persistence.
- [ ] Test habit/day rollover and focus timer lifecycle.
- [ ] Export a backup, clear app data, restore it and verify records.
- [ ] Test malformed and unsupported backup files.
- [ ] Verify responsive layout, dark mode, TalkBack labels and larger text.
- [x] Add automated date/time validation unit tests and Compose navigation/persistence UI tests (CI execution must pass).
- [ ] Configure secure AI provider integration and approval queue, if enabled.
- [ ] Configure release signing and produce a release APK/AAB.

## Dependency policy

Keep dependencies minimal. Add libraries only when production code uses them. Avoid duplicate UI frameworks, unused navigation/state packages and legacy web/Capacitor dependencies.


## Production release

See [Release checklist](RELEASE_CHECKLIST.md) and [Play Store listing draft](PLAY_STORE_LISTING.md). The release variant enables R8 minification and resource shrinking. Signing is optional for local/CI packaging and is configured only through the `DAYBOOK_UPLOAD_*` environment variables; never commit the upload keystore or passwords. Without all signing values, the workflow intentionally produces unsigned release outputs.

The public privacy policy is https://mashal-web.github.io/daybook/privacy-policy.html. It distinguishes the native Android app from the website/PWA.
