# Performance guide

## What it is

What to measure, how to measure it, and what is currently known (almost
nothing).

## Why it exists

The roadmap claims device tiers. A tier claim without numbers is marketing. This
guide defines the numbers that would make the claim real.

## Prerequisites

- A device from each tier you want to claim.
- USB debugging for `adb` metrics, or Android Studio's profiler.
- The APK built by CI.

## Current measurements

| Metric | Value | Device | Date |
|--------|-------|--------|------|
| Debug APK size | 18,328,994 bytes | build artifact, `04ce039` | 2026-12-04 |
| Cold start | Not measured | — | — |
| First frame | Not measured | — | — |
| Idle memory | Not measured | — | — |
| Terminal 4-tab memory | Not measured | — | — |
| Git log on a 1k-commit repo | Not measured | — | — |
| Agent plan round trip | Not measured | — | — |

APK size is a fact from the artifact. Everything else is unknown.

## What to measure

### Startup

```sh
adb shell am force-stop com.pocketdevstudio.app
adb shell am start -W -n com.pocketdevstudio.app/.MainActivity
```

Record `TotalTime` and `WaitTime`. Run three times; report the median.

### Memory

```sh
adb shell dumpsys meminfo com.pocketdevstudio.app
```

Record PSS after: launch, opening Terminal with four tabs, opening Git Center
on the target repo.

### Storage

Record the APK size from the CI artifact, plus app data size after one project
and one session file.

### Thermal and battery

Not practical to measure casually; if a long build is part of a claim, record
battery percentage and device temperature before and after.

## Budgets to propose (not yet accepted)

| Metric | Entry | Mainstream | High |
|--------|-------|------------|------|
| Cold start | < 2.5 s | < 1.8 s | < 1.2 s |
| Idle PSS | < 180 MB | < 220 MB | no cap |
| Four-tab terminal PSS | < 260 MB | < 320 MB | no cap |
| APK | < 25 MB | < 25 MB | < 30 MB |

These are starting points for discussion, not promises. The tier a build
reports comes from `device/DeviceTiering.kt` (RAM + low-RAM flag) and is shown
in **Settings → This device**; use that label when you record a measurement so
two phones are compared at the same tier.

Background work: Android may stop the process at any time. The app persists
the terminal tab list and project data on each change; it does not promise a
running shell or an in-flight AI call to survive. Budget for restart, not for
uninterrupted execution.

## Known slow paths

- JGit operations run in-process; large histories will be the first pain point
  on entry hardware.
- Compose screens are not lazily split; the APK size reflects the full UI.
- No baseline profiles are configured.
- The plan parser is linear and bounded; it is not a hotspot.

## How to report a result

Add a row with the value, device model, Android version, build number, date, and
the command used. A number without a device and a command is not a measurement.

## Related

`DEVICE_COMPATIBILITY_MATRIX.md`, `TEST_REPORT.md`, `benchmark` tooling in the
repository's skill set if available.
