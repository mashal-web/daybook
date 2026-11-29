# Daybook Implementation Roadmap

**Branch:** `rebuild/android-native`  
**Base:** `main`  
**Rule:** Keep `main` unchanged until the user explicitly approves merging.

## Phase 2 — Budget management (implementation in progress; CI verification required)

- Integer-paisa transaction, account, category, monthly category-limit, recurring-rule and savings-goal models.
- Offline persistence for transactions, categories, accounts, category limits, recurring rules and savings goals in the version-3 budget preference store.
- Monthly cash-flow and category-limit calculations; transfers are excluded from income/expense totals.
- Account balance calculations include income, expense, refunds and transfers.
- Recurring occurrence generation uses deterministic IDs and month-end-safe date calculation; generating the same period twice produces the same transaction IDs.
- Refund validation links the original expense and rejects refunds larger than the original transaction.
- Manual backup version 3 includes the budget preference store.

**Remaining phase-2 UI/verification work:** wire account/category-limit/recurring/savings-goal management into the Compose screen; add full transaction edit/delete/filters; test backup round-trip and persistence; pass unit, assemble and emulator UI CI before marking complete.

## Phase 3 — Prayer-time calculation and reminders (implementation in progress; CI verification required)
- Offline Adhan-based calculation with Karachi default, six supported Pakistani cities and optional approximate device location using coarse permission.
- Calculation method, Hanafi/Shafi Asr, per-prayer minute adjustments and persistent settings.
- Daily and 30-day timetable, next-prayer countdown and opt-in notifications.
- Alarm rescheduling after boot, system date changes and timezone changes.
- Added calculation tests for ordered times, madhab differences, method differences, custom coordinates and adjustments.

**Remaining phase-3 verification:** pass Android build and emulator tests; verify permission denial, location provider unavailable, timezone/date changes and notification delivery; compare times against trusted local timetables. Do not mark complete until CI and device QA pass.

## Phase 4 — Internal calendar and Google Calendar (implementation in progress)
- Replaced the chronological-only Planner list with offline month, week and day views.
- Monday-first month grid, week navigation, day navigation, selected-day agenda and event markers.
- Existing event records retain their current JSON schema; no event migration is required.
- Calendar storage now reports malformed data and disables writes rather than silently treating corrupt records as an empty calendar.
- Save operations use synchronous commit checks; failed mutations are rolled back in UI state.
- Added unit tests for month-grid and week-date calculations.

**Remaining phase-4 work:** calendar reminders with reboot/time-change rescheduling; calendar event conflict and all-day semantics; optional device-calendar/Google Calendar account selection with explicit read/write permission and one-way/manual sync choices; persistence, restore and emulator UI tests. Do not claim Google Calendar integration until it is implemented and verified.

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
- Keep all work on `rebuild/android-native`; do not change `main` without explicit approval.
- Never mark a phase complete based on UI appearance alone.
- Preserve existing user data during migration and restore.
