# Phase 5 — Performance and Quality Assurance

**Target:** `rebuild/android-native`  
**Audit baseline:** `6f36a6de2088d9b5fa6d692b5b043288f91be8e6`  
**Scope:** Native Android module under `native-android/`.

## Changes made

1. **Dashboard focus metric query**
   - Added `FocusSessionDao.observeTotalDurationInRange(start, end)`, a Room aggregate query returning only the total duration for a bounded time interval.
   - Updated the dashboard to observe today's aggregate rather than loading every focus-session row into the UI process and filtering the full list on each database emission.
   - The query is bounded by the existing `startedAt` index and uses a half-open day interval, so midnight boundaries are not double-counted.

2. **Android emulator CI configuration**
   - Changed the emulator action to explicitly disable Linux hardware acceleration. The previous `auto` setting selected hardware acceleration on the hosted runner even though the preceding runner check had found KVM unavailable.
   - This addresses the observed emulator startup/ADB failure path; the rerun is tracked in GitHub Actions.

## Existing safeguards verified by source inspection

- Room schema version is 3, with explicit migrations `1→2` and `2→3`; destructive migration fallback is not configured.
- Entities use primary keys, unique indexes for habit/day, course/day attendance, water/day and focus-session links, and declared foreign keys where modeled.
- Water intake addition uses a Room transaction and checked integer addition to reject overflow.
- Backup restore validates payloads before replacing database rows and applies the database replacement in a transaction.
- Existing tests cover database CRUD, task-completion history cascade behavior, repository validation, backup round trips, invalid backup rejection, legacy preference import, navigation smoke paths, and Activity recreation persistence.
- The native CI workflow's Gradle build stage previously completed successfully for baseline commit `6f36a6d`: unit tests, debug APK assembly, and instrumentation APK assembly all succeeded.

## Findings and remaining limitations

These items are intentionally not marked as passed because repository inspection or the available CI evidence does not prove them:

1. **Room migration verification:** migration implementations exist, but dedicated on-device tests that construct and migrate real version-1 and version-2 database files were not present in the inspected test tree. The current legacy-preferences migration test is not a substitute for Room schema migration tests. Exported Room schema snapshots also were not present in the tracked tree.
2. **UI data-source consolidation:** the dashboard still reads task/event snapshots from legacy SharedPreferences while the native Room repositories and migration layer also exist. This parallel source-of-truth needs a deliberate, backward-compatible migration before the legacy preferences can be retired.
3. **Accessibility:** a source scan found some Compose semantics/content descriptions, but no automated TalkBack, large-font, keyboard-navigation, contrast, or touch-target audit was available. Accessibility acceptance remains unverified.
4. **Device compatibility:** CI targets one API 35 Pixel 2 emulator profile. Small/large screens, density variations, API-level matrix, edge-to-edge insets, IME behavior, and both theme modes have not been demonstrated across a device matrix.
5. **Reminder delivery:** task reminders deliberately use inexact idle-aware alarms; Android may defer them during Doze or under battery restrictions. Exact delivery cannot be promised by the current implementation.
6. **Process-death and backup coverage:** Activity recreation and in-app backup round trips are tested, but a full force-stop/process-death scenario and restore onto a clean install were not established by the available test evidence.
7. **Performance profiling:** the focus dashboard query was optimized, but no Macrobenchmark, startup trace, battery profiling, allocation profile, or recomposition-count benchmark is configured.
8. **Dependency review:** dependencies were inspected for the native module; no library was removed or upgraded because no verified compatibility/performance improvement justified a potentially destabilizing change.

## Test evidence

- Baseline commit `6f36a6d`: ` :app:testDebugUnitTest`, `:app:assembleDebug`, and `:app:assembleAndroidTest` completed successfully in GitHub Actions.
- Baseline emulator instrumentation stage did **not** reach test execution: the emulator came up with ADB offline and the runner reported no available devices. This is an infrastructure/startup failure, not a reported assertion failure.
- A follow-up CI run was triggered after setting explicit software acceleration. Its final result must be checked in the linked Actions run before treating emulator tests as passed.

## Acceptance status

**Not yet fully accepted.** A clean debug build was observed on the baseline commit and the dashboard query improvement is committed. Full acceptance still requires a successful emulator run, real Room migration tests, accessibility and device-matrix validation, and the remaining source-of-truth/process-death work listed above.

No claim is made that every feature, Android version, screen size, or accessibility mode has been manually tested.
