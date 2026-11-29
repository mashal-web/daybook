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
- Work: project tracking, academic semesters/courses, weekly class timetable, attendance, assessments, credit-weighted GPA, habits and explicit completion streaks, daily routines, focus timer/history, manual sleep logs, wellbeing check-in, automatic prayer timetable and backup/assistant information.
- Insights: local activity summary.

All current user records are stored locally using Android SharedPreferences. This is a lightweight first implementation; migration to a more robust database is a future hardening task.

## Backup and restore

Open **Work → Backup & AI**.

- Export creates a password-encrypted backup through Android's document picker. The encrypted envelope uses AES-256-GCM and PBKDF2-HMAC-SHA256 (310,000 iterations); choose a password of at least 12 characters and keep it separately. Daybook cannot recover a forgotten password.
- Version 4 includes shared task/planner/work data, academic semesters/courses/timetable/attendance/assessments, personal habits/routines/focus/sleep/wellbeing records, profile/theme, budget and prayer settings. New academic and sleep records use the already-backed-up preference files, so no backup format bump is required.
- Restore unlocks encrypted backups before validating the Daybook payload, then validates the format/version and every included preference store before changing data. It asks for confirmation and retains a pre-restore snapshot for rollback if a store commit fails.
- Existing unencrypted backup versions 1–4 remain importable. The app warns before restoring an unencrypted file.
- Version-1, version-2 and version-3 backups remain importable with their original store coverage.
- **Export budget transactions (CSV)** creates a user-selected UTF-8 CSV file with transaction dates, types, exact decimal amounts, currencies, category/account names, transfer endpoints, refund references and notes. Commas, quotes and line breaks are escaped for CSV compatibility.
- JSON backup and CSV export are manual only. Daybook does not upload files or sync data to a cloud service. New backups are encrypted; CSV and older plaintext backups are not encrypted and must be protected.
- Keep encrypted backups and their password separately. Anyone with access to an unencrypted CSV or legacy backup can read its contents.
- Restore should be tested with a real device backup before relying on it as the only copy.

## Security\n\nSee [docs/SECURITY.md](../docs/SECURITY.md) for the threat model, encryption details, permissions and reporting guidance. Local app records remain in Android app-private storage; individual SharedPreferences values are not independently encrypted by Daybook.\n\n## Prayer times

- Offline prayer calculations using the Adhan Kotlin library, with Karachi as the default city and calculation method.
- Manual selection of supported Pakistani cities or optional approximate device location (coarse location permission only).
- Hanafi/Shafi Asr selection, calculation method selection and per-prayer minute adjustments.
- Daily and 30-day timetable, next-prayer countdown and opt-in notifications.
- Reminder alarms are rescheduled after device boot, date changes, manual clock changes and timezone changes. Device-location settings refresh their timezone when the system timezone changes; manually selected cities keep their own timezone.
- Reminder planning excludes sunrise, orders future prayers chronologically, and rolls forward to the next day's Fajr. Automated JVM tests cover ordering, exact-time boundaries, day rollover and location-timezone date selection.
- Android may delay inexact alarms; notification delivery depends on the user's notification permission and device settings.
- Prayer times can differ from a local mosque timetable; users should compare and adjust them where needed.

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

GitHub Actions runs local JVM validation tests, compiles the debug APK and Android instrumentation-test APK, then boots an Android emulator and runs Compose UI tests. Passing CI is necessary but does not replace final physical-device QA.

GitHub Actions builds a debug APK for pushes to `rebuild/android-native` and pull requests targeting `main`. Download the `daybook-debug-apk` artifact from a successful workflow run.

A debug APK is for testing, not a signed production release.

## Release readiness checklist

- [ ] Confirm latest GitHub Actions build succeeds.
- [ ] Install and test on a physical Android device.
- [ ] Test task, event, project and course CRUD and persistence.
- [ ] Test habit/day rollover, streak calculations, sleep log persistence and focus timer lifecycle.
- [ ] Verify GPA and attendance calculations against the university's official grading and attendance policies.
- [ ] Export a backup, clear app data, restore it and verify records.
- [ ] Test malformed and unsupported backup files and recovery on a physical device.
- [ ] Export CSV containing income, expenses, refunds and transfers; open it in a spreadsheet and verify quoting and amounts.
- [ ] Verify responsive layout, dark mode, TalkBack labels and larger text.
- [x] Add automated date/time validation unit tests and Compose navigation/persistence UI tests (CI execution must pass).
- [ ] Configure secure AI provider integration and approval queue, if enabled.
- [ ] Add the four release-signing Actions secrets and manually run the Signed Android release workflow from main.
- [ ] Install and verify the signed minified release APK/AAB on physical devices.

## Release process\n\nSee docs/RELEASE_CHECKLIST.md for accessibility, performance, permission, dependency and device sign-off. The manual signed release workflow uses a private keystore supplied through GitHub Actions secrets; no signing key is stored in this repository.\n\n## Dependency policy

Keep dependencies minimal. Add libraries only when production code uses them. Avoid duplicate UI frameworks, unused navigation/state packages and legacy web/Capacitor dependencies.
