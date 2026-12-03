# Pocket Dev Studio

Local-first, supervised AI coding and creative workstation for Android.
One interface, many integrated tools, one controlled local workspace, and
an AI team that never takes consequential actions without your approval.

- **Plan:** `Xykel_Terminal_Master_Roadmap.md` (master roadmap, 14 gated phases)
- **Status:** Phase 3 — Termux RUN_COMMAND integration: run/cancel/timeout, stdout/stderr/exit code, runtime health check
- **Target device:** POCO X7 Pro 5G / Android
- **Stack:** Kotlin, Jetpack Compose (Material 3), Room, SAF, Termux RUN_COMMAND, Gradle — see `docs/adr/`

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
Termux executable path policy, and the RUN_COMMAND result parser.
Phase gates require additional tests per roadmap section 10.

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

## Repository layout

```
app/                     Android application module
  src/main/java/...      Kotlin sources (data, ui, navigation, workspace)
  src/test/java/...      JVM unit tests
docs/adr/                Architecture decision records
.github/workflows/       CI pipeline
Xykel_Terminal_Master_Roadmap.md   Master plan (source of truth for phases)
```
