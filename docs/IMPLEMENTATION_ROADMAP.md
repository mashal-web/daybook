# Daybook Implementation Roadmap

**Branch:** `rebuild/android-native`  
**Base:** `main`  
**Rule:** Keep `main` unchanged until the user explicitly approves merging.  
**Status:** Planning baseline; phase completion must be verified against code and tests.

## Current verified baseline

The native Android baseline now includes local SharedPreferences-backed CRUD for tasks, planner events, projects and courses; profile/theme preferences; personal-system screens; versioned manual backup; and initial validation/UI tests. This is an implementation inventory, not proof of milestone completion. Phase 1 remains open until CI unit and emulator UI tests pass and backup/restore is exercised end-to-end.

## Phase 0 — Foundation audit and architecture
1. Inspect the complete Android source tree and existing workflows.
2. Reconcile README claims with actual screens, stores and tests.
3. Establish persistent storage, repositories, domain models and migration strategy.
4. Define shared date/time, currency/amount and notification abstractions.
5. Add unit-test and CI coverage before expanding features.

**Exit criteria:** app builds; navigation works; data layer and schema are tested; documentation matches reality.

## Phase 1 — Core productivity and persistence
1. Implement reliable local persistence.
2. Implement tasks, projects/work and planner events.
3. Add and persist profile/theme preferences.
4. Validate task due dates, planner dates and event time ranges; provide loading, empty and error states.
5. Ensure manual backup includes every current local data store and supports safe legacy restore.

**Exit criteria:** create/read/update/delete flows survive app restarts; tests cover critical operations.

## Phase 2 — Full budget management
1. Define transaction, category, budget-period, recurring-rule and savings-goal models.
2. Build income/expense/transfer/refund entry and transaction history.
3. Add monthly and category budgets, remaining amounts and rollover controls.
4. Add recurring transactions, savings goals and summaries.
5. Add filters, search and optional budget alerts.
6. Add export coverage to manual backup.

**Exit criteria:** totals and budget calculations are tested; transactions persist offline; recurrence and month boundaries are tested; no bank-account permission is needed.

## Phase 3 — Prayer-time calculation and prayer reminders
1. Select and document a reliable calculation implementation and license.
2. Implement location configuration: Karachi default, manual city/location and optional permission-based device location.
3. Add calculation method, Hanafi/Shafi Asr setting, offsets and manual corrections.
4. Build daily and monthly prayer timetable.
5. Implement notification scheduling, rescheduling and per-prayer preferences.
6. Test date, timezone, location and calculation-setting changes.

**Exit criteria:** calculations are validated against known test cases; manual fallback works; notification permission denial does not break the timetable; precise alarms are used only where justified.

## Phase 4 — Internal calendar and Google Calendar
1. Build Daybook month/week/day views and local event storage.
2. Add recurrence, all-day events, editing, reminders and conflict detection.
3. Link events with courses, tasks and projects.
4. Add optional Google Calendar integration with explicit account/calendar selection and clear import/export/sync semantics.
5. Handle duplicates, edits, deletions, revoked access and offline changes.

**Exit criteria:** internal calendar works entirely offline; external integration is optional; permission and conflict behavior is tested and documented.

## Phase 5 — Academic and personal systems
1. Courses, semesters, timetable and attendance.
2. Assignments, exams, marks and GPA/CGPA calculations.
3. Habits, routines, focus sessions, sleep and wellbeing.
4. Add focus analytics and streak calculations (current/best focus streak, configurable daily target, session totals and calendar history).
5. Add per-habit streaks and consistency summaries; optional study streaks must be based on explicitly logged study activity, not app opens.
6. Add the personalized Home greeting (for example, “Hey, Emir”) using the user's editable display name and local-time greeting where enabled.
7. Insights derived from real persisted data.

**Exit criteria:** each module has persistent CRUD, validation and calculation tests; insights never rely on demo records.

## Phase 6 — Manual backup, restore and data portability
1. Define a versioned backup schema covering all modules.
2. Export through Android document picker.
3. Validate imports before changing local data.
4. Show restore scope and require confirmation.
5. Add migration handling, corruption/partial-file tests and recovery guidance.
6. Add CSV export for budget transactions if useful; backup remains the full-fidelity restore format.

**Exit criteria:** user-initiated export/import works offline; invalid files cannot corrupt existing data; restore behavior is tested. No automatic cloud sync.

## Phase 7 — Polish, security and release readiness
1. Accessibility, responsive layouts, performance and battery checks.
2. Review all Android permissions and remove unused declarations.
3. Add app lock only if implemented with secure platform-backed storage.
4. Review dependency vulnerabilities and app behavior.
5. Configure release signing securely; never commit signing keys or secrets.
6. Diagnose Play Protect warnings from the exact artifact and warning text; do not instruct users to disable protection.
7. Verify release build, install, upgrade, backup/restore and clean-device behavior.
8. Update README, privacy disclosures and release notes.

**Exit criteria:** clean release build; tested install/upgrade; no unnecessary permissions; documented data handling; no unresolved critical defects.

## Cross-phase rules
- Work on `rebuild/android-native`; do not push feature work to `main`.
- Build and test after each coherent phase.
- Do not mark a phase complete based only on UI screens.
- Preserve user data during schema migrations and restore operations.
- Keep core functionality offline; Google Calendar and AI remain optional network-dependent integrations.
- No automatic cloud synchronization under the approved manual-sync decision.
