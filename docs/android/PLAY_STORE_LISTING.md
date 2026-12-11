# Daybook — Google Play Store listing draft

## App identity

- **App name:** Daybook
- **Application ID:** `com.mashal.daybook`
- **Category:** Productivity
- **Suggested short description (under 80 characters):** Plan tasks, study, habits, routines and prayer times offline.
- **Website / support:** https://github.com/mashal-web/daybook
- **Privacy policy:** https://mashal-web.github.io/daybook/privacy-policy.html
- **Ads:** No advertising SDK or ad-supported experience is configured in the native app.
- **Account:** No account or sign-in is required.
- **Pricing:** Free; no in-app purchase flow is implemented.

## Full description draft

Daybook is an offline-first personal planner for organizing everyday tasks, study and routines.

Plan your day
- Create and manage tasks.
- Add dated planner events.
- Keep projects and courses organized.
- Build routines and track habits.

Study and focus
- Track focus sessions.
- Keep study and academic activity records.
- Review local activity insights.

Personal routines
- Calculate prayer times on your device.
- Choose prayer calculation preferences and Hanafi or Shafi Asr settings.
- Use optional approximate location or select a city manually.
- Set local reminders, subject to Android notification and battery settings.

Your data stays on your device
- Daybook does not require an account or cloud sync.
- Export a backup when you choose.
- Restore a supported backup after reviewing the import confirmation.
- Your exported backup is a regular file; keep it private.

Daybook is designed to work without a network connection. Prayer times are calculated locally in the native Android app. Reminder delivery can be delayed by Android battery optimization or disabled notification permissions.

## Feature claims to verify before submission

- [ ] Confirm every listed feature is visible and functional in the final release build.
- [ ] Confirm the exact prayer settings and location behavior on a physical device.
- [ ] Confirm backup export and restore on a clean installation.
- [ ] Confirm notification permission and reboot rescheduling on supported Android versions.
- [ ] Capture current screenshots from the production-candidate build; do not use mockups as actual app screenshots.

## Data Safety draft — requires final merged-manifest and runtime verification

The source Android manifest requests:
- `POST_NOTIFICATIONS`: reminders and notifications the user enables.
- `ACCESS_COARSE_LOCATION`: optional approximate location for local prayer-time calculations; manual city selection is an alternative.
- `RECEIVE_BOOT_COMPLETED`: restore local reminder schedules after device restart.

The source manifest does not request `INTERNET`, contacts, camera, microphone, SMS, call logs or broad storage access. The app stores planner and personal records locally. On this source-level evidence, no app data is intentionally transmitted to the developer or a third-party service by the native application.

Do not submit the Data Safety form based only on this draft. Inspect the final merged manifest, dependency behavior and actual release build first. If the final app accesses or transmits any additional data, update the form and this policy.

## Play Console assets and declarations still required

- App icon: 512 × 512 PNG, no alpha, final store artwork.
- Feature graphic: 1024 × 500 PNG/JPEG.
- Phone screenshots: at least 2, recommended 4–8, captured from real app screens.
- Tablet screenshots if tablet support is declared.
- Contact email and developer contact details entered by the account owner.
- App access: no login is currently required.
- Ads declaration: no ads in the native build, subject to final SDK audit.
- Content rating questionnaire.
- Target audience and child-directed-app declarations.
- Data Safety form.
- Privacy policy URL.
- App category and tags.
- Countries/regions, pricing and distribution choices.
