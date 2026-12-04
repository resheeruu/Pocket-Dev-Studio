# FEATURE REGISTRY — Pocket Dev Studio

Status vocabulary (master prompt section 8):
Not assessed · Planned · In progress · Implemented, not verified · Verified ·
Blocked · Not supported · Deprecated.

"As of" is 2026-12-04. Verified means checked by a run that produced output,
not by reading the code. Everything below that cites only source is
"Implemented, not verified" at best.

| Feature | State | Evidence | Notes |
|---------|-------|----------|-------|
| Dashboard and project list | Implemented, not verified | `ui/screens/DashboardScreen.kt`, `ui/navigation/AppNav.kt`, `DashboardViewModel.kt` | SAF folder picker; projects stored in Room |
| Terminal Studio (PTY shells) | Implemented, not verified | `terminal/TerminalStudioManager.kt`, `ui/terminal/TerminalStudioScreen.kt` | `/system/bin/sh`, up to 4 tabs, split panes, key row, process list, copy/paste |
| Terminal tab restore after process death | Implemented, not verified | `terminal/TerminalSessionStore.kt`, `TerminalStudioManager.restoreIfNeeded` | Restores tab list only; new shells at HOME; no scrollback, no surviving processes |
| Run command screen | Implemented, not verified | `ui/runtime/RunCommandScreen.kt`, `runtime/TermuxRuntime.kt` | Termux RUN_COMMAND, 15-minute default timeout, cancel |
| Termux doctor | Implemented, not verified | `runtime/TermuxDoctor.kt`, `ui/screens/SettingsScreen.kt` | Static checks plus `echo pds-doctor-ok` round trip |
| AI Command Center | Implemented, not verified | `ai/TaskSession.kt`, `ui/ai/CommandCenterScreen.kt` | BYO OpenAI-compatible endpoint, 4 roles, plan → judge → approve → execute → evidence |
| AI plan parser | Implemented, not verified | `ai/PlanFormat.kt`, `ai/PlanFormatTest.kt` | Bounded, reports problems, quarantines bad plans |
| Permission gateway (AUTO/APPROVE/BLOCK) | Implemented, not verified | `ai/PermissionGateway.kt`, `ai/PermissionGatewayTest.kt` | Metacharacters never AUTO; destructive patterns BLOCK |
| Checkpoint before apply | Implemented, not verified | `workspace/*FileStore.kt`, `ai/FileChangeApplier.kt`, `TaskSession.executeApproved` | Failed checkpoint writes nothing |
| Encrypted credential storage | Implemented, not verified | `security/EncryptedPrefs.kt` | Keystore AES-GCM, `enc:v1:` prefix, plaintext migration, fails closed |
| Git Center | Implemented, not verified | `git/GitService.kt`, `ui/git/GitCenterScreen.kt` | JGit; status/diff/log/branches/checkout/commit/reset/remotes/pull/push |
| GitHub token check | Implemented, not verified | `ui/git/GitCenterScreen.kt` | Token stored encrypted; network call untested here |
| SQLite viewer | Implemented, not verified | `db/DbService.kt`, `ui/dev/DbViewerScreen.kt` | Read query plus confirmed write |
| Local loopback server | Implemented, not verified | `server/StaticServer.kt`, `ui/dev/ServerScreen.kt` | 127.0.0.1 only |
| HTTP request workspace | Implemented, not verified | `ui/dev/ApiRequestScreen.kt` | URL, headers, body |
| Settings | Implemented, not verified | `ui/screens/SettingsScreen.kt` | Package version, Termux doctor, terminal-session limitation |
| Code Studio editor screen | In progress (stub) | `ui/studio/CodeStudioScreen.kt` | Screen says the editor is unavailable; engine classes exist but are not wired |
| Editor engine (tabs, undo, find/replace, highlight, diagnostics, search) | Implemented, not verified | `editor/*.kt` | No UI path reaches it |
| 3D Studio | In progress (stub) | `ui/studio/ThreeDStudioScreen.kt` | Says 3D is unavailable |
| Godot Studio | In progress (stub) | `ui/game-studio/GodotStudioScreen.kt` | Scan disabled; script list always empty |
| Workstation | In progress (shell) | `ui/workstation/WorkstationStudioScreen.kt` | Adaptive two-panel shell, not a multi-tool workstation |
| Export & Share | In progress (stub) | `ui/export/ExportScreen.kt` | Controls disabled; nothing written or shared |
| Plugin system | Planned | `ui/plugins/PluginApi.kt` | Interfaces only; no loader, sandbox, signing, or rollback |
| SSH key storage | Implemented, not verified (weak) | `ssh/SshKeys.kt` | Private key is plain PEM in app-private files |
| Adaptive layout (device tiers) | In progress | `device/DeviceTiering.kt`, `ui/screens/DashboardScreen.kt` | Tier + layout class computed at runtime and shown in Settings; dashboard grid adapts; other screens still single-column |
| Signed release | In progress | `.github/workflows/android-ci.yml`, `app/build.gradle.kts` | Configured; secrets absent, never exercised |
| Auto-update | Not supported | none | Out of scope for this build |
| On-device Blender / desktop apps | Not supported | none | Explicit non-goal |
| Device testing matrix | Blocked | none | No physical device run in this cycle |
| Accessibility audit | Not assessed | none | No measurement recorded |
| Performance measurement | Not assessed | none | No startup/memory/build numbers recorded |

## Rules for updating this file

- Change a state only when there is new evidence, and cite it.
- "Verified" requires a command, a CI run, or a device run whose output is kept.
- Stub screens stay labelled stubs until a user path reaches real behaviour.
