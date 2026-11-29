# Daybook Product Requirements

**Status:** Approved product direction  
**Platform:** Native Android (Kotlin + Jetpack Compose)  
**Distribution:** Free  
**Architecture principles:** Offline-first, privacy-conscious, user-controlled data, modular implementation.

## 1. Product vision

Daybook is a unified personal, academic and productivity workspace. It brings planning, tasks, university life, personal routines, prayer times, budgeting and insights into one Android app.

## 2. Confirmed product decisions

| Area | Approved decision |
|---|---|
| Budget | Full budget management |
| Prayer times | Automatic calculation |
| Calendar | Internal calendar and Google Calendar integration |
| Data synchronization | Manual backup and restore; no automatic cloud sync |

These decisions are requirements, not claims that the features are already implemented.

## 3. Core requirements

### 3.1 Home, profile and navigation
- Personalized dashboard with configurable summaries and quick actions.
- Show a friendly, name-aware greeting at the top of Home, such as **“Hey, Emir”**. Use the user's chosen display name; with the initial placeholder/default name Emir Durrani, the greeting should render as “Hey, Emir”. Do not hard-code Emir into the greeting after the user changes their name.
- Greeting may adapt to local time (Good morning/afternoon/evening) while retaining the user's name; the concise “Hey, {first name}” form is the default.
- Use **Emir Durrani** as the default placeholder text for the new-user display-name field during onboarding/profile setup. It is a placeholder only: do not silently save it as the user's real name. The user can replace it, leave the field empty if optional, or confirm it as their chosen display name.
- Use **Emir Durrani** as the default author attribution on newly created study-note documents/templates where an author field is shown. Keep the author field editable so users can enter their own name. Do not overwrite an existing note's author when editing it.
- Unified navigation for Home, Planner, Tasks, Work and Insights.
- Useful empty states; never seed fake personal records.
- Quick-add entry points and global search as the app matures.

### 3.2 Full budget management
- Record income, expenses, transfers and refunds.
- User-defined categories, with useful defaults such as food, hostel, transport, education, bills, personal and other.
- Monthly budgets overall and by category.
- Track actual spending, remaining budget, available balance and savings.
- Recurring transactions and recurring income.
- Monthly rollover configurable by the user.
- Savings goals, transaction history, filtering and search.
- Daily, weekly and monthly summaries; category breakdowns and trends.
- Optional budget-limit alerts and configurable thresholds.
- PKR as the initial currency, with currency selection supported in settings.
- Offline storage; no bank login or financial-account access required.
- Validate amounts, dates and categories; make edits and deletions recoverable where practical.

### 3.3 Automatic prayer times
- Calculate Fajr, Dhuhr, Asr, Maghrib and Isha automatically for the selected location and date.
- Karachi, Pakistan is the initial default location; users can change it.
- Offer device-location detection only with explicit permission, plus manual city/location selection as a privacy-preserving fallback.
- Expose calculation method and Asr juristic setting (Hanafi/Shafi) rather than silently assuming one.
- Allow per-prayer manual time correction and calculation offsets.
- Show daily timings and a monthly timetable.
- Schedule optional prayer-time notifications, advance reminders and configurable sound/vibration/silent behavior.
- Handle date changes, time zone changes, daylight-saving rules where applicable, and recalculation when location/settings change.
- Prayer tracking and Qaza tracking may be added as optional modules; calculated times must remain usable without tracking.

### 3.4 Calendar: internal and Google Calendar
- Provide Daybook's own month, week and day views.
- Support events, classes, exams, assignment deadlines, personal events and reminders.
- Support recurrence, all-day events, editing, deletion and conflict warnings.
- Link calendar entries to relevant tasks, courses and projects where useful.
- Integrate with Google Calendar as an optional connection; users choose which calendars and events to import/export or synchronize.
- Clearly distinguish local Daybook events from external calendar events and handle duplicate/conflict cases.
- Core calendar must work without a Google account or network connection.
- Do not request broad calendar access if a system calendar intent or scoped integration can meet the use case.

### 3.5 Notifications and reminders
- Reminders for tasks, deadlines, classes, exams, habits, routines, prayer times and budget thresholds.
- User-configurable schedule, lead time, repeat, sound and vibration.
- Notification actions where appropriate (for example, mark task complete or snooze).
- Explain and request Android notification permission only when needed.
- Use inexact/background scheduling for flexible reminders; use exact alarms only for user-visible features that genuinely require precise timing and only after meeting Android platform requirements.
- Never request Notification Listener access merely to post Daybook reminders.

### 3.6 Academic and work management
- Semesters, courses, credit hours and class timetable.
- Attendance, assignments, quizzes, exams, marks and grade/GPA calculations.
- Notes and resource links associated with courses.
- Tasks, projects, milestones, due dates and status tracking.
- Civil Engineering study workflow can be supported through user-created courses and projects; avoid hard-coding a university.

### 3.7 Personal productivity and wellbeing
- Habits, daily routines and flexible schedules.
- Focus sessions with configurable duration, break intervals, optional session labels and reliable session history.
- Focus analytics: total focused time, completed sessions, daily/weekly/monthly totals, average session length and goal completion.
- Focus streaks: current streak, best streak and calendar history. Let users define a daily focus-time or completed-session target; a day counts only when the chosen target is met.
- Habit streaks: current and best streak for each habit, plus a combined habit consistency view.
- Study/activity streaks may be derived from completed study tasks or logged study sessions when enabled; do not count passive app opens as productive activity.
- Streak calculations must use the user's local time zone, handle day-boundary/time-zone changes consistently, and avoid counting duplicate or overlapping focus sessions twice.
- Explain streak rules in the UI. A missed day breaks a consecutive-day streak; optional grace-day/freeze mechanics require a separate decision.
- Sleep schedule, mood/wellbeing notes and personal goals.
- Insights based on actual user records, with transparent calculations, including focus time, active/best streaks, habit consistency and goal progress.

### 3.8 Data ownership, backup and restore
- Local-first persistence; app remains useful offline.
- Manual export and import/restore initiated by the user.
- Backup includes all supported user data and a schema/version marker.
- Validate backup format and contents before restore.
- Show what will be replaced and require confirmation before destructive restore.
- Handle invalid, partial, old-version and duplicate data safely.
- Do not upload backups automatically. Cloud storage may be considered later only as an explicit opt-in feature, not part of this approved scope.
- Provide clear data deletion and export controls.

### 3.9 AI assistant
- Professional assistant experience.
- AI-generated changes are suggestions only; explicit user approval is required before changing records.
- AI is optional and must not block core offline workflows.
- Clearly disclose when an AI feature requires network access or sends user content to a provider.

## 4. Privacy, permissions and safety
- Request only permissions necessary for a feature, at the time the feature is used.
- Notifications: Android notification permission on supported versions.
- Location: optional and only for location-based prayer calculations; manual location remains available.
- Calendar: prefer scoped/system-mediated integration; request read/write access only if the chosen integration technically requires it and the user enables it.
- Do not request contacts, SMS, call logs, microphone, camera, accessibility service or Notification Listener access without a separately justified feature.
- Do not advise users to disable Play Protect or suppress security warnings. Diagnose the exact warning, inspect release artifacts and dependencies, use proper release signing, and submit a false-positive appeal if evidence supports one.
- Protect local data appropriately and document backup limitations. Do not claim encryption unless implemented and tested.

## 5. Quality requirements
- Native Android app using Kotlin and Jetpack Compose.
- Light and dark themes; polished, colorful Material 3 visual language.
- Responsive layouts, accessible controls and readable typography.
- Reliable offline persistence and migration-safe data models.
- Unit tests for calculations and business rules; integration/UI tests for critical workflows.
- Graceful handling of denied permissions, unavailable network, invalid input and interrupted backup/restore.
- No fake data, dead buttons or misleading feature-complete claims.

## 6. Acceptance principles
A feature is complete only when its UI, data model, persistence, validation, error states, permission behavior (if applicable), and tests are implemented. A screen or placeholder alone does not count as a working feature.
