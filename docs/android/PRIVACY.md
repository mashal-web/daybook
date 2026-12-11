# Daybook Android privacy

## Data storage
Daybook stores tasks, planner events, focus sessions, study records, wellbeing records, budget information, profile settings and reminder preferences in Android app-private Room, DataStore and SharedPreferences storage. Daybook does not automatically synchronize this information to a cloud account or a Daybook server.

The native Android manifest does not request the INTERNET permission. No analytics, advertising SDK, remote API key or automatic telemetry is configured. Android's app sandbox and device security protect app-private files. Daybook does not claim additional database encryption; use a device screen lock and device encryption to protect local data.

## Permissions
- Notifications: requested at runtime on Android 13 and later. Notifications are suppressed if permission or system notification access is denied.
- Receive boot completed: used to rebuild local reminders after restart.
- No exact-alarm permission, contacts, microphone, camera, SMS, call log or broad storage permission is requested.
- Prayer times can use a manually selected city. Approximate location is requested only when the user explicitly chooses device-based prayer location; precise location is not requested.

## Backups and sharing
Android automatic backup is disabled. A backup is created only when the user chooses Export and selects a destination in Android's document picker. Backup files may contain personal tasks, schedules, focus records, academic information, wellbeing notes, budget records and settings; keep exported files private.

Import requires explicit confirmation and validates the selected JSON and database schema before replacement. Room records are replaced in one SQLite transaction. SharedPreferences are committed after the Room transaction because Android does not provide one atomic transaction across both stores. Calendar and share actions use Android system intents and require the user's action.

## Deletion
Uninstalling Daybook removes its app-private database and preferences. Exported backup files remain at the destination chosen by the user and must be deleted separately.
