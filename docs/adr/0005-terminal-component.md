# ADR 0005: Terminal Studio PTY components (Termux AARs via JitPack)

**Status:** Accepted
**Date:** 2026-12-03

## Context

Roadmap Phase 4 needs interactive PTY shells inside the app: tabs,
split panes, text selection/copy/paste, a keyboard toolbar, and a
process list with cancellation. Termux exposes no PTY bridge to
external apps, so the shell must run in *our* process as
`TerminalSession` (JNI `createSubprocess`), rendered by
`TerminalView`.

Two upstream options existed:

1. **JitPack prebuilt AARs** — `com.github.termux.termux-app:
   terminal-emulator:0.118.3` and `terminal-view:0.118.3`.
2. **Vendor the two modules** as source in this repo (would need the
   NDK to build the bundled `libtermux.so`, which CI does not have).

## License review

- The `termux-app` repository is GPLv3-only, **except** the
  `terminal-emulator` and `terminal-view` modules: they originate from
  jackpal/Android-Terminal-Emulator (Apache-2.0) and termux's
  `LICENSE.md` lists them as Apache-2.0 exceptions. Every source file
  in both modules carries the Apache-2.0 header.
- Our app is not a derivative work of the GPLv3 parts: we link only
  the two Apache-2.0 modules, neither of which links back into
  `termux-app` (no `termux-shared`, no Termux service code).
- Attribution: Apache-2.0 requires NOTICE/NOTICE-style credit — the
  third-party notices are recorded in `README.md`.

## Decision

- **JitPack prebuilt AARs** (option 1). No NDK in CI, and the diff
  surface stays small. Coordinates and version pinned in
  `gradle/libs.versions.toml`; `jitpack.io` added to
  `settings.gradle.kts` (`FAIL_ON_PROJECT_REPOS` forbids fallback).
- **In-app PTY:** `TerminalSession("/system/bin/sh", cwd, …)` with
  `HOME`/`PATH`/`TERM`/`TMPDIR` env, 1000-row transcript. The process
  starts only when `TerminalView.attachSession` sizes the emulator —
  never in the constructor.
- **Process-level session owner** (`TerminalStudioManager`): sessions
  survive navigation (screen recomposition never kills a shell);
  process death kills every PTY by OS rule — tabs come back empty,
  which is the documented recovery path.
- **Redraw wiring:** the session client calls
  `TerminalView.onScreenUpdated()` for the visible pane on
  `onTextChanged`/`onSessionFinished`/`onColorsChanged`, mirroring
  upstream `TermuxTerminalSessionClient`.
- **Latched Ctrl/Alt** are read per keypress by the view client and
  cleared after the next code point (`onCodePoint` returns `false` so
  the view applies its own ctrl/alt transform).
- AAR SDK gates: upstream compiled with `compileSdk 30`/`minSdk 24`;
  ours is `compileSdk 34`/`minSdk 26` — no metadata gate breach.

## Alternatives considered

- **jackpal/Android-Terminal-Emulator directly:** unmaintained since
  2022, no AAR publishing, and lacks the fork's fixes.
- **Vendoring:** needs NDK in CI and drags ~15k lines into the diff;
  rejected for this phase.

## Consequences

- `jitpack.io` becomes a build-time dependency (JitPack caches the
  build; a JitPack outage can fail CI until cached artifacts expire).
- Shell tooling is limited to what `/system/bin/sh` and toybox provide
  — no `apt`/`pkg`. Termux RUN_COMMAND (Phase 3) remains the path for
  richer toolchains.
