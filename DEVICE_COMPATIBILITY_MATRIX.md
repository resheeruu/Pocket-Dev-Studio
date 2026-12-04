# DEVICE COMPATIBILITY MATRIX — Pocket Dev Studio

**Read this first:** the only device named in the project is the POCO X7 Pro
5G (Android). As of 2026-12-04 **no physical-device run is recorded in this
cycle**, and no emulator result is confirmed. Everything below that is not
"from the manifest" is a plan, not a measurement.

## From the build (facts)

| Property | Value | Source |
|----------|-------|--------|
| Package | `com.pocketdevstudio.app` | `app/build.gradle.kts` |
| minSdk | 26 (Android 8.0) | `app/build.gradle.kts` |
| targetSdk | 34 | `app/build.gradle.kts` |
| compileSdk | 34 (expected; verify if changed) | `app/build.gradle.kts` |
| Version | 1.0.0 (versionCode 2) | `app/build.gradle.kts` |
| ABI | No native libraries in this build | source tree |
| Termux app required | 0.109+ for the result API | `runtime/TermuxRuntime.kt` |
| Termux grants | `RUN_COMMAND` permission + `allow-external-apps=true` | `runtime/TermuxDoctor.kt` |
| Network | `INTERNET` for the AI endpoint only | `AndroidManifest.xml` |

## Hardware tiers (definition, not measurement)

| Tier | Working definition | Expected experience | Measured? |
|------|--------------------|---------------------|-----------|
| Entry | 3–4 GB RAM, 720p, mid/low SoC, Android 8–11 | Terminal and AI OK; JGit on large repos and split panes will feel slow | No |
| Mainstream | 6–8 GB RAM, 1080p, 2022-era SoC, Android 12–14 | Intended baseline; all implemented features usable | No |
| High-performance | 12 GB+ RAM, 120 Hz, flagship SoC, Android 14+ | Headroom for more tabs and multi-pane work | No |

## Display classes

| Class | Width | State |
|-------|-------|-------|
| Compact (phone) | < 600dp | Current UI is built for this shape only |
| Medium (foldable/tablet) | 600–839dp | Planned (M2); no `WindowSizeClass` in the code yet |
| Expanded (tablet/desktop mode) | >= 840dp | Planned (M2) |

## Tested-device register

| Device | OS | Build | Result | Date |
|--------|----|-------|--------|------|
| POCO X7 Pro 5G | Unknown | Not installed from this cycle | Not run | — |
| Android emulator (`pocketdev`) | Unknown | Debug APK copied, install unconfirmed | Unconfirmed | 2026-12-04 |
| Any Android 8.0 device | 8.0 | None | Not run | — |
| Any tablet / foldable | — | None | Not run | — |

## What "supported" means here

The app declares Android 8.0+ because that is the minimum the dependencies and
`minSdk` allow. That is a **compile-time claim**, not a tested one. Until a
device is actually run and recorded above, treat the supported matrix as
unverified and say so in any release note.

## How to add a row

1. Install the APK from the CI artifact.
2. Run: launch, add a project folder, open Terminal, run `echo ok`, run the
   Termux doctor, open AI Command Center, open Git Center.
3. Record device model, Android version, build number, date, and pass/fail
   per step. Screenshots optional; the notes are required.
