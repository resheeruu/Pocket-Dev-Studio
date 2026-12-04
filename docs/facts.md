# Facts register

Every row is something a person can re-check in about five minutes. Re-verify
monthly; delete or fix anything that stops being true.

**Last verified:** 2026-12-04 (audit of commit `04ce039`; M1 fixes landed in
`0df9b26` and compiled/tests passed in `ce175fa`).

| # | Fact | Source | Verified |
|---|------|--------|----------|
| 1 | The app is native Kotlin + Jetpack Compose, package `com.pocketdevstudio.app`. | `app/build.gradle.kts` | Read |
| 2 | `minSdk` is 26, `targetSdk` is 34. | `app/build.gradle.kts` | Read |
| 3 | Version is `1.0.0`, versionCode 2 (after the M1 edit). | `app/build.gradle.kts` | Read |
| 4 | CI runs `gradle --no-daemon build` on push and PR to `main`, then uploads the debug APK. | `.github/workflows/android-ci.yml` | Read |
| 5 | The last green CI run before M1 was `47225913355` at `04ce039`; the M1 code is green in `47245232149` at `ce175fa`. | GitHub Actions, `gh run view` | Reported |
| 6 | The debug APK from that run is 18,328,994 bytes. | `.tmp/ci-apk/app-debug.apk` | Reported |
| 7 | There is no Gradle wrapper in the repository; local builds are not reproducible on this machine. | repository tree | Read |
| 8 | The JVM test suite has 30 files and 178 `@Test` methods after M1 + M2 device tiers; CI runs `47245232149` and `47252950205` executed `:app:testDebugUnitTest` and `:app:testReleaseUnitTest` green. | `app/src/test`; GitHub Actions | Counted and executed |
| 9 | Device tier is computed at runtime from total RAM and `ActivityManager.isLowRamDevice`; no device name or model allowlist exists in the source. | `device/DeviceTiering.kt`, `device/DeviceCapabilities.kt` | Read |
| 10 | The dashboard project list uses `GridCells.Adaptive(320.dp)`; every other screen is single-column. | `ui/screens/DashboardScreen.kt` | Read |
| 11 | No device or emulator run exists for M2; the adaptive grid and the Settings device line are unmeasured. | `TEST_REPORT.md`, `DEVICE_COMPATIBILITY_MATRIX.md` | Read |
| 9 | There is no `androidTest` source set. | repository tree | Read |
| 10 | Terminal Studio uses Termux `terminal-emulator` and `terminal-view` 0.118.3. | `gradle/libs.versions.toml` | Read |
| 11 | The terminal shell is `/system/bin/sh` with at most 4 tabs. | `terminal/TerminalStudioManager.kt` | Read |
| 12 | Terminal tabs are persisted to `filesDir/terminal-sessions.txt` and restored as fresh shells. | `terminal/TerminalStudioManager.kt`, `TerminalSessionStore.kt` | Read |
| 13 | Termux `RUN_COMMAND` requires the Android permission and `allow-external-apps=true`. | `runtime/TermuxDoctor.kt`, `runtime/TermuxRuntime.kt` | Read |
| 14 | The default command timeout is 15 minutes. | `runtime/TermuxRuntime.kt`, `ai/TaskSession.kt` | Read |
| 15 | AI credentials and Git tokens use Keystore AES-GCM prefs, not plaintext. | `security/EncryptedPrefs.kt` | Read |
| 16 | The AI provider is any OpenAI-compatible `/chat/completions` endpoint supplied by the user. | `ai/OpenAiCompatProvider.kt` | Read |
| 17 | The agent has four roles: architect, developer, reviewer, documenter. | `ai/AgentRoles.kt` | Read |
| 18 | The plan format is line-based (`SUMMARY`/`COMMAND`/`FILE`/`BEGIN_CONTENT`/`END_CONTENT`), not JSON. | `ai/PlanFormat.kt`, `ai/AgentRoles.kt` | Read |
| 19 | A plan with parser problems is quarantined before approval. | `ai/TaskSession.kt` | Read |
| 20 | Shell metacharacters force APPROVE and never AUTO. | `ai/PermissionGateway.kt` | Read |
| 21 | A failed checkpoint aborts the write batch with "Checkpoint failed; no files were written". | `ai/TaskSession.kt` | Read |
| 22 | Git uses JGit 6.10 in process. | `gradle/libs.versions.toml`, `git/GitService.kt` | Read |
| 23 | The local server binds loopback only. | `server/StaticServer.kt` | Read |
| 24 | The SSH private key is written as plain PEM under `filesDir/ssh/id_rsa`. | `ssh/SshKeys.kt` | Read |
| 25 | Code Studio's screen is a placeholder; the editor engine is not wired to it. | `ui/studio/CodeStudioScreen.kt`, `editor/*.kt` | Read |
| 26 | 3D Studio, Godot Studio, Workstation, and Export are placeholders in this build. | `ui/studio/ThreeDStudioScreen.kt`, `ui/game-studio/GodotStudioScreen.kt`, `ui/workstation/WorkstationStudioScreen.kt`, `ui/export/ExportScreen.kt` | Read |
| 27 | The dashboard adapts its project grid to width (`GridCells.Adaptive(320.dp)`); other screens are single-column. No `WindowSizeClass` API is used. | `ui/screens/DashboardScreen.kt` | Read |
| 31 | Device tier is computed from total RAM and `isLowRamDevice`; no device name is hard-coded. | `device/DeviceTiering.kt`, `device/DeviceCapabilities.kt` | Read |
| 32 | Settings shows the detected model, API level, RAM, tier, and layout class. | `ui/screens/SettingsScreen.kt` | Read |
| 28 | Release signing activates only when `PDS_KEYSTORE_PATH` and the other env vars exist. | `app/build.gradle.kts`, `.github/workflows/android-ci.yml` | Read |
| 29 | No physical-device run is recorded for this cycle. | `DEVICE_COMPATIBILITY_MATRIX.md` | Reported |
| 30 | `PHASE_SUMMARY.md` still claims all 14 phases are implemented. | `PHASE_SUMMARY.md` line 4 | Read |

## How to use this file

- A claim in a status document must cite one of these rows or a new row.
- If a row cannot be re-checked in five minutes, split it.
- When code moves, update the source path in the row, not just the prose.
