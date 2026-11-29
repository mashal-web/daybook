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

## Phase 5 — Academic and personal systems (implementation complete; CI and device verification required)

- Semester management with optional date ranges; deleting a semester with linked courses is blocked.
- Course records with code, instructor, credit hours, notes and manually entered 0.00–4.00 grade points.
- Weekly course timetable with 24-hour time validation and same-semester overlap detection.
- Attendance records by course/date with present, absent, late and excused statuses; same-day entries update rather than duplicate.
- Assessment records for quizzes, assignments, labs, midterms and finals, including marks and course weight. Course assessment weights are capped at 100%.
- Semester GPA is credit-hour weighted and uses only grade points explicitly entered by the user. No institution-specific letter-grade conversion is assumed.
- Attendance percentage counts present and late as attended and excludes excused sessions from the denominator; this rule is shown in-app and must be checked against the user's university policy.
- Existing legacy course records are migrated into an “Imported courses” semester on first load. Original legacy records are retained; project data remains untouched.
- Manual sleep log records bedtime/wake time and calculates overnight duration; history is stored locally, with a configurable sleep goal and 7-day average.
- Habit streaks are calculated from explicitly completed daily habit records, not app opens. Existing focus-session history, daily target and streak analytics remain in place.
- Academic and sleep records use existing preference files already included in version-4 manual backups; no backup-version bump is required.

**Remaining phase-5 verification:** run JVM tests, Android APK assembly and emulator UI tests; verify legacy-course migration, semester/course persistence, timetable conflict checks, attendance/assessment calculations, GPA against official university grade points, sleep overnight calculations and backup/restore round-trip on a physical device. SharedPreferences JSON remains the current local MVP store.

## Phase 6 — Backup and portability (implementation complete; CI and device verification required)

- Preserve version-4 JSON backups and import compatibility for versions 1–3; no unnecessary format-version bump.
- Decode every required preference store and reject unsupported formats, versions, missing stores or unsupported values before modifying local data.
- Retain a pre-restore snapshot and attempt rollback across every included SharedPreferences file if a commit fails; surface rollback failures as suppressed errors.
- Add emulator recovery tests proving malformed/incomplete backups leave current data untouched, plus version/format rejection tests.
- Add optional UTF-8 CSV export of budget transactions through Android's document picker. Export includes date, type, exact decimal amount, currency, category/account labels, transfer endpoints, refund reference and notes; fields use RFC 4180 quote escaping and deterministic date/ID ordering.
- Keep backups and exports user initiated and local; no automatic cloud sync or external upload.

**Remaining phase-6 verification:** run JVM tests, APK and Android test APK assembly, emulator recovery tests, and manually export/open a CSV with commas, quotes, refunds and transfers on a physical device. Existing JSON backups remain unencrypted; users must protect exported files.

## Phase 7 — Polish and release (automation and release configuration implemented; device sign-off and signing secrets required)

- Android Lint runs for debug and release variants in CI and fails the build on fatal findings; CI also assembles an unsigned minified release APK and AAB to validate R8/resource shrinking without needing private signing secrets.
- Weekly Dependabot updates cover Gradle dependencies and GitHub Actions.
- Release build uses R8 code shrinking/resource shrinking and a private release signing configuration sourced only from environment variables.
- Manual signed release workflow is restricted to main and requires four repository Actions secrets; the decoded keystore exists only in the temporary runner directory and is removed after the job.
- Emulator CI runs an install/upgrade smoke test: installs versionCode 1, writes a SharedPreferences marker, installs versionCode 2 over it, then confirms the marker survives.
- Added an explicit accessibility, performance, permission, data-safety and physical-device release checklist.
- Manifest review: notification, coarse-location and boot-completed permissions only; internal receivers are not exported, auto-backup is disabled and cleartext traffic remains disabled by default.

**Remaining phase-7 release gate:** resolve any CI failures; add and protect the signing secrets; run the signed release workflow; inspect the minified APK/AAB; verify clean install and signed upgrade on a physical device; complete TalkBack, large-font, permission-denial, notification, low-memory performance and backup/restore checks. No production signing key is committed and no physical-device sign-off is claimed.

## Phase 8 — Security hardening (implementation added; automated and device verification required)

- New manual backups are encrypted with AES-256-GCM authenticated encryption; each export uses a fresh random salt and nonce.
- Passphrases are derived with PBKDF2-HMAC-SHA256 (310,000 iterations); the UI requires at least 12 characters and does not store or transmit the passphrase.
- Wrong passwords and modified ciphertext are rejected before backup restore validation or writes.
- Existing plaintext backup versions 1–4 remain importable; the UI identifies them as unencrypted and warns before replacement.
- CSV export remains spreadsheet-compatible and unencrypted, but now requires an explicit warning confirmation.
- Import size is bounded to reduce oversized-file resource exhaustion.
- Added JVM crypto tests for round-trip, fresh randomness, wrong passwords, tampering, weak passwords and unsupported envelope versions; added Android tests for encrypted restore and legacy backup compatibility.
- Added a Kotlin/Java CodeQL workflow; Dependabot and Android Lint remain active.
- Documented the data-storage model, permissions, backup threat model and reporting process in docs/SECURITY.md.
- Existing Android protections remain: no INTERNET permission, automatic Android backup disabled, cleartext traffic disabled, internal receivers not exported, and signing keys excluded from source control.

**Remaining phase-8 verification:** pass exact-head JVM, lint, APK, emulator and CodeQL workflows; exercise encrypted export/import on a physical device; verify wrong-password and tampered-file rejection without data loss; confirm old v1–v4 backup compatibility; review CodeQL/dependency findings; and inspect the signed release after Phase 7's signing secrets are configured. Local SharedPreferences values are still protected by Android's app sandbox rather than independently encrypted by Daybook.
## Cross-phase rules

- Use pull requests for changes to `main` and require successful automated checks.
- Never mark a phase complete based on UI appearance alone.
- Preserve existing user data during migration and restore.
