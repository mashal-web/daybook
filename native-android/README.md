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

- Home dashboard and light/dark theme toggle.
- Tasks: create, edit, complete/reopen and delete.
- Planner: create, edit and delete dated events.
- Work: project tracking, academic courses, habits, daily routines, focus timer, wellbeing check-in, prayer-time editor and backup/assistant information.
- Insights: local activity summary.

All current user records are stored locally using Android SharedPreferences. This is a lightweight first implementation; migration to a more robust database is a future hardening task.

## Backup and restore

Open **Work → Backup & AI**.

- Export creates a JSON backup through Android's document picker.
- Restore validates the Daybook format/version, asks for confirmation and replaces the app's supported preference records.
- Keep exported backups in a safe location. Anyone with access to an unencrypted backup file can read its contents.
- Restore should be tested with a real device backup before relying on it as the only copy.

## AI status

The AI provider is not connected. The screen documents the approval-first policy but does not claim to provide live AI responses. A provider, secure backend/proxy and explicit action-review implementation are still required before enabling AI features. Do not place a private provider API key in the Android app.

## Build and verification

From this directory:

```bash
gradle :app:assembleDebug :app:assembleAndroidTest
```

Run the Compose navigation smoke test on a connected Android device or emulator:

```bash
gradle :app:connectedDebugAndroidTest
```

GitHub Actions compiles both the debug APK and Android instrumentation-test APK. The hosted workflow does not currently boot an emulator, so the instrumentation test must still be executed on a device/emulator before physical-device QA is considered complete.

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
- [ ] Add automated unit/UI tests.
- [ ] Configure secure AI provider integration and approval queue, if enabled.
- [ ] Configure release signing and produce a release APK/AAB.

## Dependency policy

Keep dependencies minimal. Add libraries only when production code uses them. Avoid duplicate UI frameworks, unused navigation/state packages and legacy web/Capacitor dependencies.
