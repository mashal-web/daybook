# Daybook Android release checklist

This checklist separates automated checks from release-owner actions. A green CI run does not replace testing on a physical Android device.

## Automated checks

- [ ] JVM tests pass.
- [ ] Android Lint passes for the debug variant with no fatal findings.
- [ ] Debug APK and Android instrumentation-test APK assemble.
- [ ] Unsigned minified release APK and AAB assemble in CI to exercise R8 and resource shrinking.
- [ ] Compose emulator smoke tests pass.
- [ ] Install/upgrade smoke test installs versionCode 1, writes a local preference marker, installs versionCode 2 over it, and verifies the marker remains.
- [ ] Signed, minified release APK and AAB build from the protected main branch using repository secrets.
- [ ] Release APK installs on a clean device and launches.
- [ ] Release APK upgrades an earlier signed build using the same application ID and signing certificate without losing app data.

## Accessibility review

- Use TalkBack to navigate Home, Tasks, Planner, Work, Budget, Academics, Personal and Insights.
- Confirm icon-only actions have meaningful content descriptions; decorative icons must not be announced.
- Check headings, form labels, validation messages, selected states and reading order.
- Check 200% font/display scaling, portrait/landscape and narrow-screen layouts.
- Confirm interactive targets are comfortably tappable and controls do not rely on color alone.
- Check light and dark themes for text and control contrast.

Automated lint and Compose semantics tests are a baseline, not a substitute for TalkBack review.

## Performance review

- Record cold-start and warm-start behavior on a representative low-memory Android device.
- Check scroll smoothness on long task, transaction, academic and sleep histories.
- Confirm large history lists remain lazy where applicable and no network access is required for core flows.
- Review main-thread storage work and memory use during backup/restore.
- Record device model, Android version and measured results before publishing performance claims.

No performance benchmark is claimed until these device measurements are recorded.

## Permission and data-safety review

- POST_NOTIFICATIONS: request only when the user enables prayer/calendar reminders; verify denial leaves core app use available.
- ACCESS_COARSE_LOCATION: optional approximate location for prayer-time calculation; manual city selection must remain available.
- RECEIVE_BOOT_COMPLETED: reschedule opted-in local reminders after reboot; receiver is not exported.
- MainActivity is exported only as the launcher entry point. Internal receivers are not exported.
- No contacts, microphone, camera, SMS, phone, background location or internet permission is declared in the native manifest.
- Android auto-backup is disabled; backup and CSV export are user initiated. JSON backups are not encrypted.
- Confirm cleartext traffic remains disabled and no secrets or personal data are logged.

## Signing secrets

The manual GitHub Actions workflow .github/workflows/android-release.yml expects these repository Actions secrets:

- DAYBOOK_RELEASE_KEYSTORE_BASE64: base64 encoding of the private release keystore.
- DAYBOOK_RELEASE_STORE_PASSWORD: keystore password.
- DAYBOOK_RELEASE_KEY_ALIAS: signing key alias.
- DAYBOOK_RELEASE_KEY_PASSWORD: key password.

Create and back up the keystore outside the repository. Restrict access to the secrets, never commit the keystore or passwords, and keep the same signing key for all upgrades. Loss of the key can prevent updates to existing installations. The workflow writes the decoded keystore only to the ephemeral runner's temporary directory and removes it after the job.

To create the base64 secret locally, use your operating system's base64 encoder on the keystore file and add the resulting string directly to GitHub Actions secrets. Do not paste the keystore or passwords into chat, source files, workflow YAML or issue comments.

The release workflow runs only when manually dispatched against main. It produces a minified signed APK and AAB as short-lived workflow artifacts; it does not publish to a store.

## Final device sign-off

- [ ] Install clean release APK.
- [ ] Upgrade from the previous signed release and verify tasks, planner events, budget, academic and personal records remain.
- [ ] Verify notifications and approximate-location permission grant/denial paths.
- [ ] Export a password-encrypted backup, restore it with the correct password, and verify a wrong password or modified ciphertext leaves current records unchanged.\n- [ ] Restore a legacy unencrypted v1–v4 backup and confirm the warning appears.\n- [ ] Export a CSV only after its unencrypted-data warning; open it in a spreadsheet and protect/delete the exported file.
- [ ] Test TalkBack and larger text on the actual target devices.
- [ ] Record the release version, commit SHA, device matrix and test results before distribution.
