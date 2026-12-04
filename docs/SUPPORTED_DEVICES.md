# Supported devices

## What this build declares

| Item | Value |
|------|-------|
| Android version | 8.0 (API 26) and newer, as declared by `minSdk` |
| Target API | 34 |
| CPU architecture | No native libraries, so any Android ABI works |
| Screen | Built for phone-sized screens (under 600dp wide) |
| Required companion app | Termux 0.109 or newer, from F-Droid |
| Termux settings | `allow-external-apps=true` plus the RUN_COMMAND permission |

## What has actually been tested

**No physical-device run is recorded in this cycle.** The project names a POCO
X7 Pro 5G as its primary device, but that is a target, not a result. See
`DEVICE_COMPATIBILITY_MATRIX.md` for the empty test register.

Do not treat "Android 8.0+" as a guarantee. It is the compile-time floor. Until
a device appears in the register with a date and a result, the support matrix
is unverified.

## Tiers (definition only)

- **Entry:** 3–4 GB RAM, 720p. Terminal and AI work; large Git operations and
  split panes should be expected to lag.
- **Mainstream:** 6–8 GB RAM, 1080p. Intended baseline.
- **High-performance:** 12 GB+ RAM, flagship SoC. Headroom, not a requirement.

No tier has been measured. `PERFORMANCE_GUIDE.md` explains what to record.

## Not supported

- Anything below Android 8.0.
- iOS, Windows, macOS, Linux desktop.
- Devices without Termux (terminal and command execution will not work).
- Tablets and foldables in the sense of an adapted layout: the app runs, but
  the layout is phone-shaped until M2.
- Running desktop applications (Blender, Figma, Unity, Android Studio).

## Related

- `INSTALLATION_GUIDE.md` — how to install and grant the two Termux permissions.
- `KNOWN_LIMITATIONS.md` — the honest list.
