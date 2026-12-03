# Pocket Dev Studio

Local-first, supervised AI coding and creative workstation for Android.
One interface, many integrated tools, one controlled local workspace, and
an AI team that never takes consequential actions without your approval.

- **Plan:** `Xykel_Terminal_Master_Roadmap.md` (master roadmap, 14 gated phases)
- **Status:** Phase 4 — Terminal Studio: in-app PTY shells with tabs, split panes, selection/copy/paste, keyboard toolbar, process list + cancel
- **Target device:** POCO X7 Pro 5G / Android
- **Stack:** Kotlin, Jetpack Compose (Material 3), Room, SAF, Termux RUN_COMMAND, Termux terminal-emulator/terminal-view (Apache-2.0), Gradle — see `docs/adr/`

## Build

CI is the source of truth (no Android SDK is installed on the dev
machine). Every push to `main` builds and tests on GitHub Actions and
publishes a debug APK artifact:

```sh
gh run list
gh run watch
```

Local build (requires JDK 17 + Android SDK):

```sh
gradle build
```

## Tests

```sh
gradle test
```

Unit tests cover the project repository, dashboard state, path
validation, local file store atomicity/backups, change tracking, the
Termux executable path policy, the RUN_COMMAND result parser, and the
Terminal Studio tab bookkeeping. Phase gates require additional tests
per roadmap section 10.

## Termux setup (required for the Run command screen)

Commands run inside the Termux app, so the user must set up Termux
first (roadmap Phase 3, task 10):

1. Install **Termux 0.109+** (F-Droid build recommended; the Google
   Play build is outdated).
2. Grant Pocket Dev Studio the permission: **Android Settings → Apps →
   Pocket Dev Studio → Permissions → Additional permissions → Run
   commands in Termux environment**.
3. In Termux, allow external apps: create `~/.termux/termux.properties`
   containing `allow-external-apps=true`, then restart Termux.
4. Optional, for commands that touch `~/storage` or `/sdcard`: grant
   Termux the **Files and media** permission.

If the app reports "no result", verify steps 2–3 — Termux silently
ignores commands from apps without both grants.

## Terminal Studio (Phase 4)

Dashboard → **Terminal** icon opens an interactive shell inside the
app — no Termux setup needed:

- Shells run as PTY children of the app (`/system/bin/sh`, mksh) with
  `HOME` at the app's files dir; environment is a standard Android
  `PATH` + `TERM=xterm-256color`.
- Up to 4 session **tabs**; sessions keep running while you navigate
  elsewhere and are re-attached on return. Process death (app killed)
  closes every shell — reopen the screen for fresh tabs.
- **Split panes** (toolbar, needs ≥2 sessions), long-press text
  selection with Copy, toolbar **Paste**, Esc/Ctrl/Alt/Tab/arrows
  keys, and a **process list** with Kill/Close.
- Available commands are what `/system/bin/sh` and toybox provide
  (`ls`, `cat`, `grep`, …). For real packages (`git`, `python`, …)
  use the Run command screen with Termux (setup above).

Third-party notice: Terminal Studio embeds `terminal-emulator` and
`terminal-view` from the termux-app project (Apache-2.0, originating
from jackpal/Android-Terminal-Emulator) via JitPack — see
`docs/adr/0005-terminal-component.md`.

## Repository layout

```
app/                     Android application module
  src/main/java/...      Kotlin sources (data, ui, navigation, workspace)
  src/test/java/...      JVM unit tests
docs/adr/                Architecture decision records
.github/workflows/       CI pipeline
Xykel_Terminal_Master_Roadmap.md   Master plan (source of truth for phases)
```
