# Pocket Dev Studio

Local-first, supervised AI coding and creative workstation for Android.
One interface, many integrated tools, one controlled local workspace, and
an AI team that never takes consequential actions without your approval.

- **Plan:** `Xykel_Terminal_Master_Roadmap.md` (master roadmap, 14 gated phases)
- **Status:** Phase 6 — AI Command Center: supervised agent loop (plan → judge → approve → execute → evidence)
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
Termux executable path policy, the RUN_COMMAND result parser, the
Terminal Studio tab bookkeeping, the Code Studio editor engine
(syntax spans, find/replace offsets, undo coalescing, tab caps,
project-search caps, tool-diagnostic parsing, formatting), and the
Phase 6 AI Command Center (plan wire-format parsing, permission
judging, session state machine, OpenAI-compatible request/reply
parsing, diff formatting). Phase gates require additional tests per
roadmap section 10.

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

## Code Studio (Phase 5)

Dashboard → **Code Studio** opens the workspace file explorer with a
tabbed editor:

- File explorer reuses the SAF store (browse, changed-file dots);
  opening a file creates an editor **tab** (cap 8, close with ×).
- **Syntax highlighting** for Kotlin/Java/JS/TS/Python/JSON/XML/
  shell/CSS/Markdown (regex spans; files >150k chars render plain to
  avoid freezes).
- **Find/replace** (literal, case toggle, replace one/all), **undo/
  redo** with typing-burst coalescing, offline **format** (line
  endings, trailing whitespace, final newline), **project search**
  with file/size/depth caps.
- **Autosave** 1s after the last keystroke; dirty marker `*` in the
  title bar. Tabs and buffers survive process recreation; undo
  history does not.
- Diagnostics panel behind the wrench icon: v1 ships with no LSP
  configured (`LSP: off`), but real tool output (gcc/ktlint/eslint
  formats) is parsed by the tested adapter — see
  `docs/adr/0006-editor-engine.md`.

## AI Command Center (Phase 6)

Dashboard → **robot icon** on a project opens the supervised agent
screen:

- Bring your own **OpenAI-compatible endpoint** (base URL + API key +
  model, gear icon; stored in SharedPreferences, never committed).
- Pick an agent **role** (Architect / Developer / Reviewer /
  Documenter), type a task, tap **Plan**. The model returns a
  line-based plan: read-only commands, then minimal file changes.
- Every command and file change is **judged before you see
  Approve**: AUTO (read-only), APPROVE (consequential), BLOCK
  (destructive — one BLOCK quarantines the whole plan; no execute
  button appears).
- **Approve & run** executes commands in order through Termux
  RUN_COMMAND (setup above), halting on the first failure, then
  applies file changes through the same atomic SAF write the editor
  uses. Each result is shown as **evidence** (exit code + output).
  Reject discards the plan without running anything.
- Limits enforced by the session: 8 commands/plan, 200k tokens,
  30s/command timeout, cooperative cancel. See
  `docs/adr/0007-ai-command-center.md`.

## Git Center (Phase 7)

Dashboard → **history icon** on a project opens the Git Center:

- Workspace git via **JGit** (`org.eclipse.jgit:6.10.0.202406032230-r`,
  JVM-seam based): status, diff, log, branches, checkout, commit,
  reset (`ResetType.MIXED`), remotes add/remove, push/pull.
- **Remote push** requires explicit approval (confirm dialog) with
  stored credentials (SharedPreferences, never committed, never
  logged; URLs redacted via `GitSecrets`).
- **GitHub check**: stored token calls `GET /user` via the shared
  API client; display uses the `login` field only.
- **SQLite viewer**: lists database files in workspace, lists
  tables, previews rows; read path is read-only, write path gated
  behind UI confirm and `SqlGuard` (single statement, guarded
  keywords, validated identifiers).
- **Local server**: loopback static file server for workspace
  preview with path-traversal rejection.
- ADR: `docs/adr/0008-git-developer-center.md`.

## Repository layout

```
app/                     Android application module
  src/main/java/...      Kotlin sources (data, ui, navigation, workspace)
  src/test/java/...      JVM unit tests
docs/adr/                Architecture decision records
.github/workflows/       CI pipeline
Xykel_Terminal_Master_Roadmap.md   Master plan (source of truth for phases)
```
