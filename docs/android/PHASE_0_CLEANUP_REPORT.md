# Phase 0 — Legacy cleanup and native-only migration report

## Baseline and decision

- Repository: `mashal-web/daybook`
- Working branch: `rebuild/android-native`
- Baseline HEAD: `2a7a118819e78c24d9cae54c29190619d77e5f69`
- Baseline root tree: `ce20f8fa15359cd1d465d9168921d04dee950ada`
- Default branch: `main` (not modified)
- Native project was a complete Gradle application under `native-android/`, with a single `:app` module and 116 tracked paths.
- Decision: relocate the existing native project to the repository root, not recreate it. This makes the repository root the one obvious Android Studio/Gradle entry point and removes the need for a nested project path.

## Pre-cleanup findings

- Native package and application ID: `com.mashal.daybook`.
- Min SDK 26; compile/target SDK 36; Java compatibility 17; existing CI uses JDK 21.
- Existing Gradle plugin versions and dependencies are retained unchanged.
- The baseline did not contain Gradle Wrapper scripts, wrapper JAR or wrapper properties. No incomplete wrapper is fabricated; CI installs the pinned Gradle 9.6.0 distribution.
- Room database is version 3 and exports schemas. Historical `MIGRATION_1_2` and `MIGRATION_2_3` remain unchanged.
- `LegacyPreferencesMigration` reads app-private SharedPreferences snapshots, retains unknown/malformed values in `legacy_imports`, and imports validated legacy task, planner and focus data.
- Backup/restore supports versioned JSON formats and retains its existing database/preferences compatibility behavior.
- Android manifest contains launcher, deep-link, notification, prayer time/boot receivers and Glance widget receivers. It is retained unchanged.
- Native tests include JVM feature/calculation/validation tests and instrumentation coverage for navigation, preference migration, database, reminders/widgets and backup/restore.

## Removed legacy web/PWA inventory

These root files and directories were web application or web build-only assets, not Android dependencies:

- `index.html`, `app.js`, `upgrade.js`, `native.js`, `persistence.js`, `scheduling.js`, `flexible-activities.js`, `prayer-times.js`.
- Stylesheets: `design-system.css`, `graphite-shell.css`, `graphite-workspaces.css`, `mobile-app.css`, `planning.css`, `study-planner.css`, `styles.css`, `timetable-theme.css`, `upgrade.css`.
- PWA and Capacitor: `manifest.webmanifest`, `sw.js`, `capacitor.config.json`.
- Node: `package.json`.
- Web-only verification/build scripts: `scripts/browser-verify.cjs`, `scripts/build.js`, `scripts/pwa-offline-verify.cjs`, `scripts/serve-built.cjs`, `scripts/verify.js`; entire `scripts/` directory.
- Web-only branding assets: `icon-192.png`, `icon-512.png`, `icon.svg`.
- Static website pages: root `privacy-policy.html` (native privacy documentation is retained in `docs/android/PRIVACY.md`).

No Android resources were deleted by file extension. Native XML/vector/drawable/widget resources and Kotlin source remain.

## Workflow consolidation

- Retain one Android CI workflow as `.github/workflows/android.yml`, rewritten for root-level Gradle paths.
- Remove duplicate/obsolete `android-native-build.yml` and `native-android-release.yml` workflows after consolidating debug, tests, lint, release validation and APK artifact publication.
- Remove the legacy Capacitor `android.yml` content and replace it with the native workflow.
- Remove Node.js verification, browser verification, PWA offline verification, redesign verification and old Capacitor Play Store release workflows.
- CI uses JDK 21, Android SDK 36 and Gradle 9.6.0; it runs unit tests, lint, debug/release build validation, instrumentation APK assembly and emulator instrumentation tests. It uploads the debug APK and quality reports.

## Retained and relocated native inventory

All tracked paths under the former `native-android/` project are relocated, with content/blob identity preserved, as follows:

- `app/`: Gradle app module, ProGuard rules, all Kotlin production sources, manifest, Compose UI, Room entities/DAOs/migrations, resources, tests and instrumentation tests.
- Root Gradle configuration: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`.
- `docs/android/`: existing Android README, Phase 4 integration status, Phase 5 QA report, Play Store listing, privacy notes and release checklist.
- Existing project-level product, architecture, testing, migration and historical compatibility documentation under `docs/` remains.

## Data and identity safeguards

- Application ID and Kotlin namespace remain `com.mashal.daybook`.
- Room database source, database version, schema export setting, entity definitions, DAO definitions and migration objects are relocated without modification.
- SharedPreferences migration code and its instrumentation test are retained without modification.
- Backup/restore UI and integration test are retained without modification.
- No destructive migration, data clearing, package rename, signing key replacement or application recreation is part of this cleanup.
- Existing backup formats remain supported by the existing implementation.

## Verification status and limitations

Repository-level structure and source/configuration were audited through the Git tree and file contents before changes. A GitHub API edit cannot execute Gradle or boot an emulator locally. The consolidated Android CI workflow is the executable verification gate; its run must pass before Phase 0 can be certified complete. The absence of a baseline Gradle Wrapper is documented rather than masked. If CI fails, fix the Android build on this branch and rerun it before declaring completion.

## File-by-file uncertainty policy

The removal list is limited to files whose web/PWA/Node role is explicit in their names and/or workflow usage. Existing `docs/phase-2/LEGACY_COMPATIBILITY_PLAN.md` and native legacy preference/backup compatibility code are retained intentionally; references to legacy data formats in migration documentation are not an active web application.
