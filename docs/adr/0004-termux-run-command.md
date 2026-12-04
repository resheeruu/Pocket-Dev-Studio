# ADR 0004: Termux RUN_COMMAND integration

**Status:** Accepted
**Date:** 2026-12-03

## Context

Roadmap Phase 3 needs an execution runtime: start a command, capture
stdout/stderr/exit code, cancel it, and never bypass Android sandbox
protections. Termux (installed separately by the user) exposes a
supported entry point: the `RUN_COMMAND` intent to
`com.termux.app.RunCommandService` (Termux >= 0.95, results back to a
Java caller since 0.109).

## Decision

- **No `termux-shared` library dependency.** The library would pull in
  AndroidX and Termux internals for a handful of constants. All intent
  action/extra names were verified verbatim against the upstream
  `TermuxConstants.java` source and the official wiki, and are
  hardcoded in `TermuxRuntime`.
- **Result round-trip:** we pass a mutable, one-shot `PendingIntent`
  (broadcast to our manifest receiver, unique request code per
  execution) via `RUN_COMMAND_PENDING_INTENT`; Termux fills the
  `result` bundle (`stdout`, `stderr`, `exitCode`, `err`, `errmsg`).
  The bundle is parsed by the pure `TermuxResultParser` (unit-tested).
- **Background mode** (`RUN_COMMAND_BACKGROUND=true`): no terminal
  window pops up, and stdout/stderr come back separately instead of a
  combined PTY transcript.
- **Wrapper script for identity + cancel:** every command runs as
  `sh -c <wrapper>` where the wrapper records its pid in
  `~/.pds-exec-<id>.pid`, backgrounds the command under `set -m`, and
  traps TERM to kill the command — its process group when the command
  leads one (verified via `/proc/<pid>/stat`, so Termux's own process
  group is never signalled), otherwise the command directly. Cancel and
  timeout fire a second RUN_COMMAND that runs shell-builtin `kill`
  against the pidfile, so no extra Termux packages are required.
- **Allowlisting** (`PathPolicy`): only executables under the Termux
  prefix/home may be launched; the command *string* itself runs with
  Termux's own sandbox permissions and only ever starts on an explicit
  user tap, with Android's `com.termux.permission.RUN_COMMAND`
  permission and Termux's `allow-external-apps=true` property both
  required.
- **Health check** (`TermuxRuntime.healthCheck`): package visibility
  via `<queries>`, version gate at 0.109, and permission grant state,
  all surfaced on the Run screen before the first attempt.

## Consequences

- A Termux upgrade that renames an intent constant breaks the
  integration silently (no compile-time check). The constants are
  grouped at the top of `TermuxRuntime` and documented against the
  upstream sources for easy re-verification.
- Cancel is TERM-only: a command that traps or ignores TERM keeps
  running until it exits on its own; SIGKILL escalation was left out
  (shortcut: add a second, KILL-sending step if field use shows it is
  needed).
- If the wrapper's `set -m` is a no-op (shell without job control),
  group kill falls back to a direct kill of the command; deeper
  grandchildren may outlive a cancel in that case.
- Device-side exit criteria (actual Termux runs, permission dialogs)
  require manual verification on the target phone; CI covers compile,
  unit tests, and packaging only.
