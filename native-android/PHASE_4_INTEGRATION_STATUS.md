# Phase 4 — Deep Android Integration

## Implemented in source
- Native notification channels for tasks, timetable, prayer and focus.
- Per-category notification switches and Android 13+ permission request UI.
- Inexact AlarmManager reminders for tasks with due dates; exact alarms are not requested.
- Notification open and dismiss actions.
- WorkManager periodic reconciliation for task, prayer and calendar reminders and Glance widget refresh.
- Glance home-screen widget reads task/focus data from Room, timetable data from local planner storage and next prayer from saved prayer settings. It presents all five requested summaries in one widget.
- Native document picker for JSON backup; calendar insertion and text sharing intents.
- Version 1–4 backups remain importable; legacy task, planner and focus records are validated and rehydrated into Room.
- Focus timer state (elapsed time, running/paused state and note) is checkpointed locally and resumed after process recreation.
- No cloud sync, analytics or API keys.

## Limitations and device checks
- Widget refresh is periodic and on app start; launcher/OEM policies may defer refresh.
- AlarmManager reminders are inexact and may be delayed by Doze and battery policies.
- Room and SharedPreferences cannot be committed as one cross-store transaction. Restore validates before replacement, uses one SQLite transaction for Room, then commits preference stores.
- Physical-device checks still required: widget pinning/rendering, reboot recovery, notification denial, Doze/battery saver, timezone/date changes and restore recovery with actual user data.
- No exact-alarm permission is requested; exact delivery is not guaranteed.
