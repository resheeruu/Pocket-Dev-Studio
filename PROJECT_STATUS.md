# PROJECT STATUS — Pocket Dev Studio

- **As of:** 2026-12-04
- **Branch:** `main`
- **App version:** 1.0.0 (versionCode 2) — set in `app/build.gradle.kts`
- **Milestone:** M1 (nine defects) implemented and CI-green; on-device verification pending
- **Primary test device:** POCO X7 Pro 5G (Android). No other device has been tested in this audit cycle.

## Honest one-paragraph status

Pocket Dev Studio is a real native Android app: Terminal Studio is real
(PTY shells via Termux libraries), the AI Command Center is real
(supervised plan → judge → approve → execute → evidence), Git Center is
real (JGit), and CI builds and tests a debug APK on every push. However,
the Code Studio editor screen, 3D Studio, Godot Studio, Workstation, and
Export are placeholders in this build. M1 fixes the nine safety defects
and adds regression tests; CI compiled the app and ran the full JVM suite
green in run `47245232149`. No local Gradle run is possible here (no
Android SDK or wrapper), and no physical-device run has been recorded in
this cycle.

## Milestone state

| Milestone | State | Evidence |
|-----------|-------|----------|
| M0 — real audit | Implemented, verified against source | `AUDIT_REPORT.md` |
| M1 — nine defects | Implemented, CI-green, not device-verified | Code + tests in this branch; run `47245232149` |
| M2 — device tiers | Runtime tier detection + adaptive dashboard grid implemented; no device measurement | `device/`, `DEVICE_COMPATIBILITY_MATRIX.md` |
| M3 — feature roadmap | Partly implemented historically, several stubs | `FEATURE_REGISTRY.md` |

## What works today (source-backed)

- **Terminal Studio** — interactive `/system/bin/sh` PTY, up to 4 tabs,
  split panes, key row, process list, copy/paste. Tab list persists across
  process death and re-opens as fresh shells; running processes do not survive.
- **AI Command Center** — BYO OpenAI-compatible endpoint; roles; line-based
  plan; AUTO/APPROVE/BLOCK judge with hardened shell rules; execution through
  Termux `RUN_COMMAND`; per-command evidence; checkpoint-before-apply.
- **Git Center** — status, diff, log, branches, checkout, commit, reset,
  remotes, push/pull via JGit; GitHub token check; SQLite viewer; loopback
  static server.
- **Run command** — manual Termux command screen with timeout and cancel.
- **Settings** — app version, Termux doctor (static checks plus a real
  round-trip echo), session-persistence explanation.
- **Dashboard** — project list from a folder picker and navigation.

## What does not work yet (labelled stubs)

- **Code Studio editor** — `ui/studio/CodeStudioScreen.kt` says "Editor
  unavailable in this build." Engine classes exist but are not wired in.
- **3D Studio** — placeholder, no scene viewer.
- **Godot Studio** — shell; project scan returns an empty list.
- **Workstation** — an adaptive two-panel shell, not a real multi-tool
  workstation.
- **Export & Share** — buttons are no-ops.
- **Plugin system** — interfaces only; no loader, no sandbox, no marketplace.

## Verification state

| Signal | State |
|--------|-------|
| CI compile/test | Green in `47245232149` (M1 code, `ce175fa`) and `47252950205` (M2 device tiers, `c554b46`) |
| Local build | Not possible here (no SDK, no wrapper) |
| Physical device | Not run in this cycle |
| Emulator | Not confirmed |
| Unit tests | 178 `@Test` across 30 files; executed by CI (`testDebugUnitTest`, `testReleaseUnitTest`), not locally |

## Immediate next actions

1. ~~Push M1 and confirm CI green~~ — done, run `47245232149`.
2. Install the CI APK on the POCO X7 Pro and run the Termux doctor,
   terminal restore, encrypted credential, and checkpoint scenarios.
3. Label every stub visibly in the UI and docs (Code/3D currently do;
   Godot/Export need explicit labels).
4. Measure M2 on hardware: record the tier and layout Settings reports on the
   POCO X7 Pro and one entry-tier device. M2 code (runtime tier + adaptive
   dashboard grid) is in, but the spec gate — M1 verified on a real phone —
   is still open, so treat M2 as unmeasured.
