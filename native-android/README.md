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
- Planner: offline month/week/day calendar, event CRUD, all-day and timed events, overlap warnings, reminders and calendar file exchange.
- Work: project tracking, academic courses, habits, daily routines, focus timer, wellbeing check-in, automatic prayer timetable and backup/assistant information.
- Insights: local activity summary.

All current user records are stored locally using Android SharedPreferences. This is a lightweight first implementation; migration to a more robust database is a future hardening task.

## Calendar and Google Calendar-compatible file exchange

The internal Daybook calendar works offline and does not require a Google account.

- Use **Import .ics** to select an iCalendar file through Android's document picker.
- Review the import summary before applying it. Matching external UIDs update previously imported events; local-only Daybook events remain unchanged.
- Use **Export .ics** to save all current Daybook events to a standard iCalendar file.
- Google Calendar exchange is manual: export an iCalendar file from Google Calendar and import it into Daybook, or export from Daybook and import the file into Google Calendar.
- No broad Android calendar permission, Google OAuth, Google Calendar API access or background synchronization is used.
- All-day and same-day timed events are supported. Recurring events, multi-day timed events and malformed/unsupported records are skipped and counted instead of being silently converted into one-off events.
- Calendar event reminders remain local to Daybook and are rescheduled after an import. Android inexact alarms may be delayed by Doze and battery policies.
- The file import is limited to 2 MB and 5,000 event records per file.

For Google Calendar, use its calendar settings/export tools to obtain an .ics file. To send Daybook events to Google Calendar, save the exported .ics file and use Google Calendar's import flow. The user controls both transfers.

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

A debug APK is for testing, not a signed production release.

## Release readiness checklist

- [ ] Confirm latest GitHub Actions build succeeds.
- [ ] Install and test on a physical Android device.
- [ ] Test task, event, project and course CRUD and persistence.
- [ ] Test .ics import/export using a Google Calendar export and a Daybook export.
- [ ] Test duplicate event import and confirm local-only events are preserved.
- [ ] Test calendar reminders, permission denial, device reboot and time changes.
- [ ] Test habit/day rollover and focus timer lifecycle.
- [ ] Export a backup, clear app data, restore it and verify records.
- [ ] Test malformed and unsupported backup files.
- [ ] Verify responsive layout, dark mode, TalkBack labels and larger text.
- [x] Add automated date/time validation and calendar interchange unit tests (CI execution must pass).
- [ ] Configure secure AI provider integration and approval queue, if enabled.
- [ ] Configure release signing and produce a release APK/AAB.

## Dependency policy

Keep dependencies minimal. Add libraries only when production code uses them. Avoid duplicate UI frameworks, unused navigation/state packages and legacy web/Capacitor dependencies.
