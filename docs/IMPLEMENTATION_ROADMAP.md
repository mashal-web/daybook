# Daybook Implementation Roadmap

**Implementation branch:** feature branches based on the latest verified main  
**Integration:** Changes are reviewed and merged through pull requests into main.

## Phase 2 — Budget management (implementation complete; device verification remains)

- Integer-paisa transaction, account, category, monthly category-limit, recurring-rule and savings-goal models.
- Offline persistence, account balances, monthly cash-flow and category-limit calculations.
- Transaction create/edit/delete, search, income, expense, transfer and refund flows.
- Account/category management, spending limits, recurring budget rules and savings goals.
- Manual backup includes the budget preference store.

**Verification:** Android unit tests, emulator tests, backup/restore round-trip and physical-device persistence checks must pass before release.

## Phase 3 — Prayer-time calculation and reminders (implementation complete; device verification remains)

- Offline Adhan-based calculation with Karachi default, supported Pakistani cities and optional approximate device location using coarse permission.
- Calculation method, Hanafi/Shafi Asr, per-prayer minute adjustments and persistent settings.
- Daily and 30-day timetable, next-prayer countdown and opt-in notifications.
- Alarm rescheduling after boot, system date changes and timezone changes.

**Verification:** Android build and emulator tests, permission denial, unavailable location, timezone/date changes, physical-device notification delivery and comparison against trusted local timetables. Inexact alarms may be delayed by Android power management.

## Phase 4 — Internal calendar and Google Calendar-compatible exchange

- Offline Daybook month, week and day views; Monday-first month grid, selected-day agenda and event markers.
- Backward-compatible local event storage, all-day and timed events, event editing/deletion and overlap warnings.
- Per-event reminders (10 minutes, 30 minutes, 1 hour or 1 day before), with notification permission requested only when a reminder is enabled.
- Reminder rescheduling on app launch and removal of stale alarms after bulk import/restore. Android inexact alarms may be delayed by Doze and battery policies.
- Manual iCalendar (.ics) import/export through Android's scoped document picker. No broad calendar read/write permission is requested.
- Google Calendar-compatible file exchange: export an .ics file from Google Calendar and import it into Daybook, or export Daybook's .ics file and import it into Google Calendar. Each transfer is user-initiated.
- Stable external event UIDs allow repeated imports to update matching imported records instead of creating duplicates. Local-only Daybook events are preserved.
- Event reminders remain local to Daybook and are rescheduled after successful import.

**Known boundaries:** This does not use Google OAuth or the Google Calendar API, does not access a Google account directly, and does not run automatic/background sync. Recurring, multi-day timed and unsupported iCalendar events are skipped with an explicit count rather than silently flattened. Native recurrence editing and recurring-instance expansion remain future work. Emulator/device verification is required for file-picker import/export, persistence, duplicate merge, reminder rescheduling and permission denial.

## Phase 5 — Academic and personal systems

- Courses, semesters, timetable, attendance, assessments and GPA.
- Focus analytics, habits, routines, sleep and wellbeing.
- Streaks based on explicit completed activity, not app opens.

## Phase 6 — Backup and portability

- Versioned backup/restore with preflight validation and recovery tests.
- Optional CSV budget export; no automatic cloud sync.

## Phase 7 — Polish and release

- Accessibility, performance, permission and dependency audits.
- Secure release signing and install/upgrade verification.

## Cross-phase rules

- Use pull requests for changes to main and require successful automated checks.
- Never mark a phase complete based on UI appearance alone.
- Preserve existing user data during migration and restore.
