# Supported devices

## What this build declares

| Item | Value |
|------|-------|
| Android version | 8.0 (API 26) and newer, as declared by `minSdk` |
| Target API | 34 |
| CPU architecture | No native libraries, so any Android ABI works |
| Screen | Phone-first; the dashboard project grid adapts to wider screens, other screens are single-column |
| Required companion app | Termux 0.109 or newer, from F-Droid |
| Termux settings | `allow-external-apps=true` plus the RUN_COMMAND permission |

The app reads the device at runtime (`device/DeviceCapabilities.kt`) and shows
the detected model, API level, RAM, tier, and layout class in **Settings →
This device**. No device name is hard-coded.

## What has actually been tested

**No physical-device run is recorded in this cycle.** The project names a POCO
X7 Pro 5G as its primary device, but that is a target, not a result. See
`DEVICE_COMPATIBILITY_MATRIX.md` for the empty test register.

Do not treat "Android 8.0+" as a guarantee. It is the compile-time floor. Until
a device appears in the register with a date and a result, the support matrix
is unverified.

## Tiers (computed at runtime, not yet measured on hardware)

Tier comes from total RAM and the low-RAM flag (`device/DeviceTiering.kt`); the
detected tier is shown in **Settings → This device**.

- **Entry:** low-RAM flag, or under 3,000 MB reported. Terminal and AI work;
  large Git operations and split panes should be expected to lag.
- **Mainstream:** 3,000–6,999 MB reported. Intended baseline.
- **High-performance:** 7,000 MB or more reported. Headroom, not a requirement.

No tier has been measured. `PERFORMANCE_GUIDE.md` explains what to record.

## Not supported

- Anything below Android 8.0.
- iOS, Windows, macOS, Linux desktop.
- Devices without Termux (terminal and command execution will not work).
- Tablets and foldables beyond the dashboard grid: the app runs, but every other
  screen is still single-column.
- Running desktop applications (Blender, Figma, Unity, Android Studio).

## Related

- `INSTALLATION_GUIDE.md` — how to install and grant the two Termux permissions.
- `KNOWN_LIMITATIONS.md` — the honest list.
