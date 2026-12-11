# Phase 4 — Deep Android Integration

## Implemented on `rebuild/android-native`

- Native notification channels for task, timetable, prayer and focus categories.
- User-controlled notification preferences with Android 13+ runtime permission request handling. Notifications are safely suppressed when permission or app-level notification access is denied.
- Task due-date, calendar and prayer reminders using idle-aware, inexact AlarmManager scheduling. Date-only task reminders default to 9:00 AM local time and fire at most once per task per local date; reminders can be delayed by Doze and OEM battery policy.
- Task notification actions: open the task or mark it complete. Completion is written to Room and task completion history.
- WorkManager reconciliation for reminder rescheduling and widget refresh. WorkManager is used for deferrable work; AlarmManager is used for time-sensitive reminders.
- Five separate Jetpack Glance home-screen widgets: today's tasks, today's timetable, next prayer, focus summary and daily progress. They read Room, local planner storage and the saved prayer calculation settings.
- Widget refresh on application start, app return to foreground, periodic WorkManager refresh and reminder reconciliation.
- Native deep links for task, calendar and focus destinations.
- Native Android calendar insertion and text sharing chooser from the planner.
- Android document picker for backup export and import.
- System theme option (follow Android, dark or light) and haptic feedback for task interactions.
- Focus timer state is checkpointed locally and resumes after process recreation.
- Version 5 JSON backup includes all Room tables and supported local preference stores. The export reads a consistent Room transaction; restore validates the payload and schema before replacing Room rows in a single Room transaction. Versions 1–4 remain importable.
- Local-first privacy: no cloud sync, analytics, network permission or embedded API keys. Android automatic backup is disabled. No secrets are stored in preference files.

See [PRIVACY.md](PRIVACY.md) for storage, permissions, sharing and backup details.

## Platform behavior and guarantees

- AlarmManager reminders use `setAndAllowWhileIdle`; exact alarm access is not requested and exact delivery is not promised.
- WorkManager is deferrable. It does not replace AlarmManager for time-sensitive reminders.
- Widget updates are not instantaneous; launcher and OEM background policies can defer rendering.
- Room replacement is transactional. SharedPreferences are committed after the Room transaction because Android does not offer one atomic transaction across those stores.
- Android notification channel importance remains user-controlled in system settings.

## Automated coverage

- Room backup round-trip and malformed-backup preservation instrumentation tests.
- Task reminder scheduling/cancellation integration test without exact-alarm access.
- Glance refresh integration test for the five widget types.
- Existing Compose navigation, Room migration and feature unit/instrumentation suites remain in the workflow.

## Device-only checks still required

- Pin and resize each widget on the target launcher; verify actual rendering and refresh on a physical Android device.
- Reboot a device and verify task, timetable and prayer reminders are rescheduled.
- Change date, time and timezone and verify reminder times.
- Deny notification permission and verify all screens remain usable and reminders fail safely.
- Enable Doze, battery saver and OEM background restrictions and measure reminder/widget delays.
- Import a real backup, then import a malformed file and verify the database remains intact.
- Verify calendar provider chooser and share sheet behavior on the target device.
