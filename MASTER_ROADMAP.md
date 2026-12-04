# MASTER ROADMAP — Pocket Dev Studio

Source of truth for sequencing. Derived from
`Pocket_Dev_Studio_FINAL_Master_Prompt.md` and the real code audit in
`AUDIT_REPORT.md`. Phases are gated: do not start a later milestone until
the previous one's exit criteria pass on real hardware.

## M0 — Real audit (done)

Exit criteria: real code read, section 3.1 claims corrected, section 3.2
defects confirmed, `AUDIT_REPORT.md` written.

State: **done** (`AUDIT_REPORT.md`, 2026-12-04).

## M1 — Nine safety defects (implemented, awaiting verification)

| Defect | Fix | Exit criterion |
|--------|-----|----------------|
| Encrypted credentials | `security/EncryptedPrefs.kt` (Keystore AES-GCM) | API key and Git token are unreadable in `adb shell` prefs dump |
| 30s timeout | 15 min in `TermuxRuntime` and `TaskSession` | A >30s command completes on device |
| Session persistence | Tab list persisted, restored as fresh shells | Tabs return after force-stop; limitation documented |
| Termux doctor | `runtime/TermuxDoctor.kt` + Settings button | Doctor passes with grants, fails with a plain-language reason without them |
| Parser hardening | Bounds, NUL rejection, `AiPlan.problems`, quarantine | Fuzz corpus passes; malformed plan never reaches Approve |
| Judge corpus | Metacharacter/flag bypass rules + regressions | Bypass list stays non-AUTO; destructive list stays BLOCK |
| Checkpoint-before-apply | `checkpoint()` pass before first write | Failed checkpoint writes zero files |
| Signed release | CI keystore secrets + `signingConfigs` | A signed APK is produced by CI when secrets exist |
| Version mismatch | 1.0.0 / versionCode 2, Settings reads package version | Settings and Gradle agree |

Exit criteria: CI green on the M1 commit **and** every row exercised on
the POCO X7 Pro (or explicitly marked unverified).

## M2 — Device tiers and universal compatibility

- ~~Publish `DEVICE_COMPATIBILITY_MATRIX.md` values~~ — done, tiers now in code.
- ~~Runtime capability detection instead of device-name checks~~ —
  `device/DeviceTiering.kt` + `device/DeviceCapabilities.kt`, shown in Settings.
- Adaptive layouts for compact/medium/expanded: **partly done** — the dashboard
  grid adapts at 320dp cells; every other screen is single-column. No
  `WindowSizeClass` dependency is used yet.
- Budgets per tier: memory and background work documented in
  `docs/PERFORMANCE_GUIDE.md`.
- Test on the lowest supported Android version and at least one entry-tier and
  one mainstream device, or disclose that only the POCO was used. **Open** —
  no device run yet.

Exit criteria: layout verified at 360dp, 600dp, and 840dp widths on a real
device or a real emulator, with results recorded in `TEST_REPORT.md`.
**Not met**: no device or emulator run in this cycle.

## M3 — Resume the product roadmap from the real state

Order (highest value first):

1. **Wire the Code Studio engine to its screen.** The editor engine and
   tests exist; the screen is a placeholder. This is the largest gap
   between docs and reality.
2. **AI agent hardening** — larger judge corpus, MCP client with
   per-server permissions, plan-format replacement or stronger sentinel.
3. **Git/preview/deploy polish** — encrypted remote workflows end to end.
4. **Creative studios** — 2D canvas with layers/export; glTF viewer;
   Godot project management with GABE export; optional remote Blender
   worker, clearly labelled and off by default.
5. **Plugin platform** — manifest, declared permissions, sandboxed
   testing, rollback, crash isolation.
6. **Workstation and external-display polish.**
7. **Release hardening** — auto-update path, signed release rehearsal,
   store listing, privacy policy.

## Explicit non-goals

- Running desktop Blender/Figma/Photoshop/Unity/Android Studio/Windows
  binaries on the phone.
- Guaranteed uninterrupted background work.
- Any agent approving its own privileged action.
- Universal-device claims without a recorded test matrix.

## Change discipline

- One small reviewable change at a time (~200 lines where practical).
- Every claim in a report must cite a file, a command, or a CI run.
- Stubs are labelled as stubs in UI and docs until replaced.
