# AUDIT REPORT — Pocket Dev Studio (M0)

- **Repository:** `github.com/resheeruu/Pocket-Dev-Studio`, branch `main`
- **Baseline commit audited:** `04ce039` (CI run `47225913355` green)
- **Audit date:** 2026-12-04
- **Auditor:** AI agent reading the real repository (not the README alone)
- **Method:** direct file reads across `app/src/main`, `app/src/test`,
  `app/build.gradle.kts`, `.github/workflows`, `docs/adr`, plus four
  parallel read-only audit passes (terminal/runtime, AI safety,
  Git/CI/release, documentation/gaps). Every claim below cites the
  source that existed at the baseline commit.

Status vocabulary used here (section 8 of the master prompt):
Not assessed · Planned · In progress · Implemented, not verified ·
Verified · Blocked · Not supported · Deprecated.

---

## 1. Section 3.1 claims — confirmed / corrected

| # | Claim in the master prompt | Reality at `04ce039` | Verdict |
|---|----------------------------|----------------------|---------|
| 1 | Native Android, package `com.pocketdevstudio.app`, CI builds it | Confirmed: `app/build.gradle.kts` `namespace`/`applicationId`; `.github/workflows/android-ci.yml` runs `gradle build` on push to `main` | Confirmed |
| 2 | Terminal Studio embeds Termux `terminal-emulator`/`terminal-view`, PTY `/system/bin/sh`, 4 tabs, split panes, key row, process list | Confirmed: `terminal/TerminalStudioManager.kt` (`MAX_SESSIONS = 4`, `SHELL_PATH = "/system/bin/sh"`), `ui/terminal/TerminalStudioScreen.kt`, deps in `gradle/libs.versions.toml` | Confirmed |
| 3 | Code Studio: SAF explorer, 8-tab editor, highlighting, find/replace, undo, format, autosave, diagnostics | **Partly false.** Engine classes exist (`editor/*`), but `ui/studio/CodeStudioScreen.kt` is a minimal placeholder that only prints "Editor unavailable in this build." It is not wired to the engine. | Corrected |
| 4 | AI Command Center: BYO OpenAI-compatible endpoint, roles, line plan, AUTO/APPROVE/BLOCK, Termux execution, evidence | Confirmed at baseline, but credentials used plain `SharedPreferences`, the plan parser silently dropped malformed lines, and the judge had bypasses (see section 2). | Confirmed with defects |
| 5 | Git Center: JGit 6.10, status/diff/log/branches/checkout/commit/reset/remotes/push/pull, SQLite viewer, loopback server | Confirmed: `git/GitService.kt`, `ui/git/GitCenterScreen.kt`, `db/DbService.kt`, `server/StaticServer.kt`; credentials were plaintext at baseline. | Confirmed with defects |
| 6 | Dashboard: project list + Terminal / Run command / HTTP server / Settings | Confirmed: `ui/screens/DashboardScreen.kt`, `ui/navigation/AppNav.kt` | Confirmed |
| 7 | Docs: `Xykel_Terminal_Master_Roadmap.md`, `PHASE_SUMMARY.md`; README claims Phase 6 | Confirmed. `PHASE_SUMMARY.md` also claims "ALL 14 PHASES IMPLEMENTED", which the source does not support (see section 3). | Confirmed but contradictory |
| 8 | Creative studios, plugin platform, workstation, export | `ThreeDStudioScreen`, `GodotStudioScreen`, `WorkstationStudioScreen`, `ExportScreen` exist as shells; 3D and Code are explicitly labelled unavailable; Godot scan returns an empty list; Export buttons are no-ops. | Corrected: stubs |

---

## 2. Section 3.2 — the nine defects

| # | Defect | Evidence at baseline | Fix state in this branch |
|---|--------|----------------------|--------------------------|
| 1 | Version mismatch (Settings showed 0.1.0 while README claimed Phase 6) | `app/build.gradle.kts` `versionName = "0.1.0"`, `versionCode = 1`; README line 8 | Fixed: `versionCode = 2`, `versionName = "1.0.0"`; Settings now reads the package version at runtime (`ui/screens/SettingsScreen.kt`) |
| 2 | 30-second command timeout kills installs/builds | `runtime/TermuxRuntime.kt` `DEFAULT_TIMEOUT_MS = 30_000`; `ai/TaskSession.kt` `commandTimeoutMs = 30_000` | Fixed: both are `15 * 60_000L` |
| 3 | Shell tabs die on app kill; no persistence | `terminal/TerminalStudioManager.kt` held sessions only in memory | Fixed in part: tab list and titles persist to `filesDir/terminal-sessions.txt` and are re-opened as fresh shells. The PTY process itself cannot outlive the app (Android limit); scrollback is not restored. Documented. |
| 4 | API keys and Git tokens unencrypted | `ui/ai/CommandCenterScreen.kt` and `ui/git/GitCenterScreen.kt` used `context.getSharedPreferences(...)` directly | Fixed: new `security/EncryptedPrefs.kt` uses an AES-GCM key in the Android Keystore, writes `enc:v1:` values, migrates legacy plaintext on first read, and fails closed. Both screens use it. |
| 5 | Termux doctor missing | `runtime/TermuxRuntime.healthCheck` did static package/permission checks only | Fixed: `runtime/TermuxDoctor.kt` adds a harmless `echo` round-trip and explains each failure; surfaced in Settings with a Run doctor button. |
| 6 | Line-based plan format is a parsing/injection risk | `ai/PlanFormat.kt` silently ignored unknown/malformed lines, accepted unclosed blocks, had no size caps | Fixed: bounded input/commands/files/content, NUL rejection, problems list for blank/unknown/duplicate/undeclared/nested/unterminated constructs; `AiPlan.problems`; `TaskSession.submit` quarantines any plan with problems. Fuzz test drives 500 seeded random inputs. |
| 7 | AUTO/APPROVE/BLOCK judge is the whole security model, thin corpus | `ai/PermissionGateway.kt` treated `echo hi > file`, `git branch -D`, `sort -o`, `find -exec`, `rg --pre` and shell metacharacters as safe/semi-safe | Fixed: metacharacters force APPROVE (never AUTO), destructive patterns still BLOCK, `unsafeArgs` map for `find/sort/date/rg/git`, read-only `git branch` flag allowlist. Regression tests for every bypass. |
| 8 | Checkpoint-before-apply unconfirmed | `.bak` backup existed only inside `writeAtomic`; no pre-apply snapshot pass | Fixed: `WorkspaceFileStore.checkpoint`, implemented by `LocalFileStore` and `SafFileStore`; `FileChangeApplier.checkpoint` called once before the first write; a failed checkpoint writes nothing. Ordering and failure tests added. |
| 9 | CI publishes artifacts, not releases; no signed release path | `.github/workflows/android-ci.yml` uploaded only `app-debug.apk`; no `signingConfigs` | Fixed: release signing config reads `PDS_KEYSTORE_PATH` / `PDS_KEYSTORE_PASSWORD` / `PDS_KEY_ALIAS` / `PDS_KEY_PASSWORD`; CI decodes `PDS_KEYSTORE_BASE64`, builds `assembleRelease`, uploads `app-release.apk` when the secrets exist. No key is committed. |

---

## 3. Other real findings (not in the nine)

1. **Stub screens are presented as features.** `CodeStudioScreen` says the
   editor is unavailable; `ThreeDStudioScreen` says 3D is unavailable;
   `GodotStudioScreen.projectScriptsPlaceholder()` returns `emptyList()`;
   `ExportScreen` share buttons call `{ }`. `PHASE_SUMMARY.md` claims these
   phases are implemented. This is the largest honesty gap in the repo.
2. **No adaptive layout library.** No `WindowSizeClass`; only the
   Workstation screen reads `LocalConfiguration.smallestScreenWidthDp`.
   The rest of the UI is phone-shaped only (M2 work).
3. **No `androidTest` source set.** All 29 test files are JVM unit tests.
   Nothing exercises Compose UI, SAF, or Termux on a device.
4. **SSH private key is stored as plain PEM** under
   `filesDir/ssh/id_rsa` (`ssh/SshKeys.kt`). Android app sandboxing is the
   only protection. Not covered by the nine defects, but a real gap.
5. **`SafFileStore.writeAtomic` deletes the target before rename.** A crash
   between delete and rename loses the file; the `.bak` copy is the only
   recovery.
6. **`Temp`/test evidence is missing.** New M1 tests have not run locally.
   Only CI can confirm them (no local Android SDK, no Gradle wrapper).
7. **No performance measurement.** Nothing in the repo records startup
   time, memory, or build times on any device.
8. **No device-tier matrix or supported-OS range** existed before this
   audit; see `DEVICE_COMPATIBILITY_MATRIX.md`.

---

## 4. Build and test evidence

| Check | Result | Evidence |
|-------|--------|----------|
| CI build on baseline `04ce039` | PASS | GitHub Actions run `47225913355` |
| Local Gradle build | Not run | `gradlew.bat` absent; no Android SDK on this machine |
| JVM unit tests at baseline | 27 files, 153 `@Test` (counted) | `app/src/test` |
| JVM unit tests after M1 edits | 29 files, 174 `@Test` (counted), **not executed locally** | `app/src/test`; CI pending |
| On-device tests | None | No physical device attached; emulator result unconfirmed |
| Release signing | Configured, not exercised | Secrets absent on this machine |

---

## 5. Honest conclusion

The app is a real native Android project with a real terminal, a real
supervised AI loop, real JGit, and a real CI build. It is **not** the
"all 14 phases implemented" product that `PHASE_SUMMARY.md` describes.
M1 closes the nine safety defects with code and regression tests; the
new tests still need a green CI run. Code/3D/Godot/Workstation/Export
remain placeholders and are now labelled as such in the status docs.

Do not start M2 device-tier layout work or M3 feature work until M1's
tests pass in CI and the app has been run on real hardware.

---

## 6. Known gaps left after this audit

- Termux PTY cannot survive process death; only tab metadata is restored.
- SSH private key remains plain PEM inside the app sandbox.
- Compose UI, SAF, Termux, and release signing have no automated device tests.
- Plan format still uses `END_CONTENT` as an unbounded sentinel; files that
  contain that exact line cannot be edited by the agent in v1.
- No performance, battery, or accessibility measurement has been recorded.
- Release signing material and secrets are not present in this workspace,
  so the release path is configured but unproven end to end.
