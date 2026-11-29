# Daybook Implementation Roadmap

**Implementation branch:** `rebuild/android-native`  
**Integration:** Changes are reviewed and merged through pull requests into `main`.

## Phase 2 — Budget management (feature implementation complete; verification required)

- Integer-paisa transaction, account, category, monthly category-limit, recurring-rule and savings-goal models.
- Offline persistence for transactions, categories, accounts, category limits, recurring rules and savings goals in the version-3 budget preference store.
- Monthly cash-flow and category-limit calculations; transfers are excluded from income/expense totals.
- Account balances account for opening balances, income, expenses, refunds and transfers, with currency matching.
- Transaction create/edit/delete, search, income, expense, transfer and refund flows.
- Refund references are validated against original expenses; aggregate refunds cannot exceed the original expense. Editing or deleting an expense with linked refunds is blocked until the refunds are removed.
- Account creation and archiving; custom category creation and archiving.
- Monthly and category spending limits with rollover and removal controls.
- Recurring rules support create/edit/pause/resume/delete and deterministic occurrence IDs.
- Savings goals support create, contributions/withdrawals and deletion.
- Manual backup version 3 includes the budget preference store.

**Remaining phase-2 verification:** run unit tests, APK assembly and emulator UI tests; verify backup/restore round-trip and data persistence on a device. SharedPreferences JSON remains the MVP store; it is not a relational database or a multi-store atomic transaction.

## Phase 3 — Prayer-time calculation and reminders (feature implementation complete; device verification required)

- Offline Adhan-based calculation with Karachi default, six supported Pakistani cities and optional approximate device location using coarse permission.
- Calculation method, Hanafi/Shafi Asr, per-prayer minute adjustments and persistent settings.
- Daily and 30-day timetable, next-prayer countdown and opt-in notifications.
- Alarm rescheduling after boot, system date changes and timezone changes.
- Location lookup has a bounded timeout, single-shot callback handling and manual-city fallback.
- Calculation tests cover ordered times, madhab differences, method differences, custom coordinates and adjustments.

**Remaining phase-3 verification:** pass Android build and emulator tests; verify permission denial, location provider unavailable/timeout, timezone/date changes and notification delivery on physical Android devices; compare calculated times against trusted local timetables. Inexact alarms may be delayed by Android power management; exact delivery is not promised.

## Phase 4 — Internal calendar and calendar-app integration (feature implementation complete; verification required)

- Offline month, week and day views; Monday-first month grid, selected-day agenda and event markers.
- Existing event records remain backward compatible; reminder metadata is optional when loading older records.
- All-day and timed event support, with overlap warnings before saving.
- Per-event reminders (10 minutes, 30 minutes, 1 hour or 1 day before); notification permission is requested when a reminder is enabled.
- Calendar reminders are rescheduled on app launch, device reboot, date changes and timezone changes. The scheduler tracks event IDs and removes stale alarms after bulk restore/replacement. Alarms use Android's inexact scheduling API and may be delayed by Doze/battery policies.
- Manual one-way export opens the Android calendar insertion flow. The user chooses an installed calendar app and account; Google Calendar can be used if installed and configured. Daybook does not request broad calendar read/write permissions.
- Calendar events and reminder settings remain part of the existing Daybook backup store.

**Remaining phase-4 verification and scope:** run emulator tests for reminder creation/edit/deletion, permission denial, reboot/time changes, overlap warnings, all-day events and calendar export. This is manual one-way handoff, not bidirectional Google Calendar sync, background sync, or calendar import. Direct Google Calendar API/OAuth sync is not implemented.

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

- Use pull requests for changes to `main` and require successful automated checks.
- Never mark a phase complete based on UI appearance alone.
- Preserve existing user data during migration and restore.
