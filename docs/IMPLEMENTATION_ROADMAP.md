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

## Phase 3 — Prayer-time calculation and reminders
- Karachi default, manual location and optional device location.
- Calculation method, Hanafi/Shafi Asr, offsets and corrections.
- Daily/monthly timetable and reminders.
- Validate timezones, date boundaries and permission denial.

## Phase 4 — Internal calendar and Google Calendar
- Offline month/week/day calendar, event CRUD and reminders.
- Optional Google Calendar integration with explicit account and sync semantics.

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
