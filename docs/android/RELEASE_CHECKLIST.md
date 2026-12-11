# Daybook native Android release checklist

## Current release configuration

- Application ID: `com.mashal.daybook`
- App label: Daybook
- Min SDK: 26 (Android 8.0)
- Target SDK: 36
- Compile SDK: 36
- Default version: 1 / 1.0.0 (override through Gradle properties in CI)
- Release build: R8 minification and resource shrinking enabled
- Release signing: optional; supplied only from environment variables
- Privacy policy: https://mashal-web.github.io/daybook/privacy-policy.html

## Secure upload-key setup

Never commit a keystore, passwords, private key, or signing properties file.

Create or obtain the Play upload keystore on a trusted computer and keep a separate secure backup. Configure these GitHub Actions repository secrets:

1. `DAYBOOK_UPLOAD_KEYSTORE_BASE64` — base64-encoded keystore file.
2. `DAYBOOK_UPLOAD_KEYSTORE_PASSWORD` — keystore password.
3. `DAYBOOK_UPLOAD_KEY_ALIAS` — key alias.
4. `DAYBOOK_UPLOAD_KEY_PASSWORD` — key password.

The workflow writes the decoded keystore only to the ephemeral runner's temporary directory. If all four secrets are absent, the release build is produced unsigned. If only some are present, the workflow fails rather than silently producing an incorrectly signed release.

For a local signed build, set the same four `DAYBOOK_UPLOAD_*` environment variables and run:

```bash
cd native-android
gradle -PdaybookVersionCode=1 -PdaybookVersionName=1.0.0 :app:assembleRelease :app:bundleRelease
```

The keystore path is supplied using `DAYBOOK_UPLOAD_KEYSTORE_PATH`. Keep the keystore outside the repository. Do not share the upload key or passwords.

## CI artifacts

The workflow `.github/workflows/native-android-release.yml` runs JVM tests and builds:
- Debug APK.
- Release APK.
- Release Android App Bundle (AAB).

With upload signing secrets configured, the release APK and AAB are signed with the upload key. Without them, Gradle emits unsigned release outputs. The workflow labels the artifact accordingly and validates archive integrity; it does not claim an unsigned file is installable as a production release.

## Before installing a release candidate

- Install on a clean Android 8.0+ device/emulator.
- Upgrade over the previous native build with non-empty user data.
- Verify Room migration from every previously shipped database version.
- Export backup, clear app data, reinstall and restore.
- Test denied/granted notification permission.
- Test reboot and timezone/date change reminder rescheduling.
- Test airplane mode and offline navigation.
- Test dark/light mode, font scaling, TalkBack, keyboard navigation and system insets.
- Test API 26, current target API, compact phones and large screens.
- Verify no crash or data loss in logs.
- Inspect the final merged manifest and Play Console Data Safety declarations.

## Play Console submission

- Use Play App Signing; upload the AAB signed with the upload key.
- Increase `versionCode` for every uploaded bundle.
- Complete store listing, screenshots, feature graphic, content rating, target audience, Data Safety and privacy policy.
- Complete any account-specific testing requirements shown in Play Console.
- Review pre-launch report and policy status before production rollout.

## Known blockers from Phase 5

- Full Room version-1/version-2 migration instrumentation is not yet demonstrated.
- Physical-device process-death, restore-to-clean-install and upgrade testing remain unverified.
- Accessibility and device-size/API matrix testing remain unverified.
- Performance/startup/battery profiling is not complete.
- The dashboard still has legacy SharedPreferences data-source usage alongside Room-backed repositories.

Do not describe the app as fully production-approved until these checks are completed.

The privacy-policy file has been updated on this release branch. Because the public GitHub Pages site may still be built from the default branch, merge/deploy this change before relying on the live URL for Play Console.

## Current Google Play policy checkpoints (10 December 2026)

- New mobile apps and app updates must target Android 16 / API 36 or higher from 31 August 2026. Daybook's target SDK is 36; confirm the final merged manifest and Play Console validation before upload. Official policy: https://support.google.com/googleplay/android-developer/answer/11926878
- If the Play developer account is a personal account created after 13 November 2023, Google requires a closed test with at least 12 testers continuously opted in for 14 days before applying for production access. This is account-specific; check the Play Console dashboard. Official guidance: https://support.google.com/googleplay/android-developer/answer/14151465
- Complete the Data Safety form truthfully from the final release build and SDK behavior. The draft in `PLAY_STORE_LISTING.md` is not a submitted declaration.
