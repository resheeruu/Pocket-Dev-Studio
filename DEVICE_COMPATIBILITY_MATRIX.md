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

## Hardware tiers (defined in code, not measured on hardware)

The tier is computed at runtime by `device/DeviceTiering.kt` from total RAM and
`ActivityManager.isLowRamDevice`. No device name is hard-coded, and the tier
only sets budgets and warnings — it never disables a feature silently. The
detected values are shown in **Settings → This device**.

| Tier | Code rule | Expected experience | Measured? |
|------|-----------|---------------------|-----------|
| Entry | low-RAM flag set, or under 3,000 MB reported | Terminal and AI OK; JGit on large repos and split panes will feel slow | No |
| Mainstream | 3,000–6,999 MB reported | Intended baseline; all implemented features usable | No |
| High-performance | 7,000 MB or more reported | Headroom for more tabs and multi-pane work | No |

RAM boundaries sit below the nominal figures because Android reports total
memory: a "4 GB" phone reports about 3,600 MB, a "6 GB" phone about 5,600 MB.

## Display classes

| Class | Smallest width | State |
|-------|----------------|-------|
| Compact (phone) | < 600dp | Supported; the default shape for every screen |
| Medium (foldable/tablet) | 600–839dp | Dashboard project grid switches to multiple columns (320dp adaptive cells); other screens are still single-column |
| Expanded (tablet/desktop mode) | >= 840dp | Same adaptive grid; no dedicated two-pane layouts yet |

`device/DeviceTiering.kt` classifies the width; the UI currently consumes it
only through `LazyVerticalGrid(GridCells.Adaptive(320.dp))` on the dashboard.

## Tested-device register

| Device | OS | Build | Result | Date |
|--------|----|-------|--------|------|
| POCO X7 Pro 5G | Unknown | Not installed from this cycle | Not run | — |
| Android emulator (`pocketdev`) | Unknown | Debug APK copied, install unconfirmed | Unconfirmed | 2026-12-04 |
| Any Android 8.0 device | 8.0 | None | Not run | — |
| Any tablet / foldable | — | None | Not run | — |

## What "supported" means here

The app declares Android 8.0+ (API 26). `DeviceTiering.MIN_SUPPORTED_SDK` is
26 and `MAX_KNOWN_SDK` is 35; Settings marks an install outside that range as
unsupported. That is a **compile-time and code-level claim**, not a tested one.
Until a device is actually run and recorded above, treat the supported matrix
as unverified and say so in any release note.

## How to add a row

1. Install the APK from the CI artifact.
2. Run: launch, add a project folder, open Terminal, run `echo ok`, run the
   Termux doctor, open AI Command Center, open Git Center.
3. Record device model, Android version, build number, date, and pass/fail
   per step. Screenshots optional; the notes are required.
