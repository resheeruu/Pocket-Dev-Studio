# BUG TRACKER — Pocket Dev Studio

Format: ID · severity · area · status · summary · root cause · fix · regression proof.

Severity: S1 (data loss / security / cannot use) · S2 (wrong behaviour, workaround
exists) · S3 (polish, docs, edge case).

## Open

| ID | Sev | Area | Status | Summary |
|----|-----|------|--------|---------|
| BUG-001 | S1 | SSH | Open | SSH private key stored as plain PEM under `filesDir/ssh/id_rsa`. App sandbox is the only boundary. Root cause: `ssh/SshKeys.kt` writes the key directly. Fix plan: wrap the PEM in `EncryptedPrefs` or encrypt with a Keystore key before writing. No fix in this cycle. |
| BUG-002 | S2 | Code Studio | Open | `CodeStudioScreen` is a placeholder; the editor engine is unreachable from the UI. Root cause: screen was replaced by a minimal compiling stub after a KSP cache failure. Fix plan: wire `EditorTabs`, `UndoStack`, `FindReplace`, `SyntaxHighlighter`, `ToolDiagnostics`. |
| BUG-003 | S2 | 3D / Godot / Workstation / Export | Open | Screens are shells. 3D and Code say so; Godot scan is disabled; Export does nothing. Root cause: phases were declared complete in `PHASE_SUMMARY.md` before implementation. |
| BUG-004 | S2 | Plugin system | Open | Only `PluginApi.kt` interfaces exist. No loader, no permission sandbox, no signing, no rollback. |
| BUG-005 | S2 | Devices | Open | No physical-device or emulator run recorded in this cycle. JVM tests now run in CI (run `47245232149`), but nothing runs on Android. |
| BUG-006 | S2 | SAF writes | Open | `SafFileStore.writeAtomic` deletes the target before renaming. A crash between delete and rename loses the file; the `.bak` copy is the only recovery. Fix plan: write to a sibling temp document and swap, or restore from `.bak` on read failure. |
| BUG-007 | S3 | Plan format | Open (documented limit) | File content containing a line that is exactly `END_CONTENT` cannot be expressed. Fix plan: length-prefixed or escaped content blocks in a future protocol version. |
| BUG-008 | S3 | Docs | Open | `PHASE_SUMMARY.md` still claims "ALL 14 PHASES IMPLEMENTED" and blames CI cache. It now contradicts `AUDIT_REPORT.md` and `FEATURE_REGISTRY.md`. Fix plan: replace its status section or mark it historical. |
| BUG-009 | S2 | Testing | Open | No `androidTest` source set. Compose UI, SAF, Termux, and signing have no automated device coverage. |
| BUG-010 | S3 | Accessibility | Open | No contrast, touch-target, or screen-reader audit recorded. |

## Fixed in the M1 cycle (regression proof in the same table)

| ID | Sev | Defect | Fix | Regression proof |
|----|-----|--------|-----|------------------|
| BUG-011 | S1 | AI API key and Git token in plain `SharedPreferences` | `security/EncryptedPrefs.kt` (Keystore AES-GCM, plaintext migration, fails closed); both screens rewired | Source: `ui/ai/CommandCenterScreen.kt`, `ui/git/GitCenterScreen.kt` |
| BUG-012 | S1 | 30-second timeout killed installs and builds | 15-minute default in `runtime/TermuxRuntime.kt` and `ai/TaskSession.kt` | Source constants |
| BUG-013 | S2 | Shell tabs lost on app kill with no restore | Tab list persisted to `filesDir/terminal-sessions.txt`, restored as fresh shells | `terminal/TerminalSessionStoreTest.kt`, `SessionTabsTest.kt` (CI `47245232149`) |
| BUG-014 | S2 | No Termux doctor; `allow-external-apps` failure was opaque | `runtime/TermuxDoctor.kt` static checks + `echo` round trip + actionable text; Settings UI | Source; device run pending |
| BUG-015 | S1 | Plan parser silently dropped malformed lines, accepted unclosed blocks, no size caps | Bounds, NUL rejection, `AiPlan.problems`, quarantine in `TaskSession.submit` | `PlanFormatTest.kt` (structure + 500-input fuzz), executed in CI `47245232149` |
| BUG-016 | S1 | Judge bypasses: `echo hi > file`, `git branch -D`, `sort -o`, `find -exec`, shell metacharacters | Metacharacters force APPROVE; `unsafeArgs`; read-only `git branch` flag allowlist | `PermissionGatewayTest.kt`, executed in CI `47245232149` |
| BUG-017 | S1 | Checkpoint-before-apply was unconfirmed | `checkpoint()` pass before the first write; failure writes nothing | `TaskSessionTest.kt`, `LocalFileStoreTest.kt`, executed in CI `47245232149` |
| BUG-018 | S2 | No signed release path; CI published only debug APKs | Env-driven `signingConfigs`, CI keystore decode, `assembleRelease` + artifact | CI config; not yet exercised |
| BUG-019 | S3 | Settings showed a version unrelated to the build | Gradle 1.0.0 / code 2; Settings reads `PackageManager` | Source |

## Reporting a new bug

1. Reproduce it and write the exact steps and environment.
2. Find the root cause; fix the cause, not the symptom.
3. Add a regression test that fails before the fix.
4. Re-run the focused test and the nearest broader gate.
5. Record the evidence in `TEST_REPORT.md`.
