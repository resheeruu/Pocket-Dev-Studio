# DECISIONS — Pocket Dev Studio

Two parts: the architectural decisions already recorded as ADRs, and the
decisions taken during the M0 audit / M1 fix cycle. New decisions get an ADR
when they are hard to reverse or affect security; the log below is for the
ones that fit in a paragraph.

## Existing ADRs (`docs/adr/`)

| ADR | Decision | Status |
|-----|----------|--------|
| 0001 | Technology stack: Kotlin, Compose, Room, SAF, Termux, JGit | Accepted |
| 0002 | CI-first builds; no local Android toolchain assumed | Accepted |
| 0003 | Workspace file access through SAF for user-chosen folders | Accepted |
| 0004 | Termux `RUN_COMMAND` as the command execution bridge | Accepted |
| 0005 | Terminal Studio reuses Termux `terminal-emulator`/`terminal-view` | Accepted |
| 0006 | Code Studio editor engine (tabs, undo, find/replace, highlight, diagnostics) | Accepted, not wired to UI |
| 0007 | AI Command Center: supervised plan → judge → approve → execute → evidence | Accepted |
| 0008 | Git Developer Center on JGit, in process | Accepted |

## M0/M1 decisions

### D-009 — Keep the name Pocket Dev Studio

The live repository is `Pocket-Dev-Studio` and the application id is
`com.pocketdevstudio.app`. "Xykel Terminal" and "Anvil" remain historical
names in old documents. Renaming code is out of scope until a real rename is
approved.

Rejected: rename to Anvil now. Reason: churn with no user benefit.

### D-010 — Keystore AES-GCM instead of `androidx.security:security-crypto`

Credentials are encrypted with a key generated in the Android Keystore, using
`AES/GCM/NoPadding`. Values are stored with an `enc:v1:` prefix; a legacy
plaintext value is re-encrypted on first read; any failure returns null and
never falls back to plaintext.

Rejected: adding `security-crypto`. Reason: a new dependency (historically
alpha) for a small, auditable class. Re-evaluate if key rotation or
multi-process access is needed.

### D-011 — 15-minute command timeout, not a settings screen

The previous 30-second timeout killed package installs and builds. Both the
runtime default and the AI session default are now 15 minutes.

Rejected: a per-project timeout UI. Reason: new UI and persistence for a value
with one obvious correct default. Revisit if users hit the ceiling.

### D-012 — Persist terminal tabs, not terminal state

Android does not let a shell process outlive the app process. On process
death the app restores the tab list (ids and titles) and opens fresh shells at
HOME. Running commands, exit codes, and scrollback are lost and the UI says so.

Rejected: claiming "session persistence" for PTYs. Reason: it would be false.

### D-013 — Report parser problems instead of dropping bad lines

`AiPlan` now carries `problems`. The parser records blank lines in a block,
unknown markers, duplicate paths, undeclared paths, nested blocks, and
unterminated content. `TaskSession.submit` refuses any plan with problems and
moves to BLOCKED with the first problem in `lastError`.

Rejected: throwing from the parser. Reason: the UI needs to show why a plan
was rejected, and existing callers prefer a value.

### D-014 — Shell metacharacters are never AUTO

Any `; & | < > ` backtick, newline, or `$(` forces APPROVE because it can hide
a second command from the leading-token check. Destructive patterns still
BLOCK. `git branch` is AUTO only when every flag is in a read-only allowlist.

Rejected: trying to parse all shell syntax. Reason: the judge is a safety
filter, not a shell parser; erring toward approval is safe.

### D-015 — Checkpoint is a separate pass over all target files

Before the first write, the applier snapshots every existing target to its
`.bak` sibling. Any failure aborts the whole batch with "Checkpoint failed; no
files were written." The old per-write backup inside `writeAtomic` stays as
defence in depth.

Rejected: per-file checkpoints during apply. Reason: a partial apply with a
failed checkpoint in the middle is worse than refusing the batch.

### D-016 — Release signing is environment-driven

`app/build.gradle.kts` creates a release signing config only when
`PDS_KEYSTORE_PATH` is set. CI decodes `PDS_KEYSTORE_BASE64` into
`$RUNNER_TEMP`, exports the path, and runs `assembleRelease` only when the
secrets exist. No key material is committed; forks still build debug.

Rejected: committing a keystore. Reason: irreversible secret exposure.

### D-017 — Version 1.0.0 / versionCode 2

Gradle and the Settings screen now agree, and Settings reads the package
version at runtime instead of hard-coding text.

### D-018 — Stubs are disabled, not faked

Export and Godot controls are disabled with explicit "unavailable in this
build" text. No button reports a made-up output path. Code and 3D screens were
already honest; they stay that way.

### D-019 - Device tier is computed at runtime, never hard-coded

device/DeviceTiering.kt classifies entry/mainstream/high from total RAM and
ActivityManager.isLowRamDevice, and the layout from smallestScreenWidthDp.
DeviceCapabilities reads the real values and Settings shows them. The tier
sets budgets and warnings only; it never disables a feature silently.

Rejected: a per-model allowlist (POCO X7 Pro special-cased). Reason: it cannot
describe phones nobody listed, and it teaches the app to lie about unsupported
hardware.
