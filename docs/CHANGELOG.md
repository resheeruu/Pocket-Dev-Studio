# Changelog

Format: Keep a Changelog, with an explicit "verified" note where a change was
actually run rather than only compiled.

## [Unreleased] — M2 device tiers (compiled and tested by CI, not measured on hardware)

### Added

- `device/DeviceTiering.kt`: entry/mainstream/high classification from total
  RAM and `ActivityManager.isLowRamDevice`; layout class from
  `smallestScreenWidthDp`; supported SDK range 26–35.
- `device/DeviceCapabilities.kt`: runtime read of model, API level, RAM, and
  width — no hard-coded device names.
- Settings → **This device**: shows the detected profile and whether the API
  level is supported.
- Dashboard project list is now `LazyVerticalGrid(GridCells.Adaptive(320.dp))`,
  so wide screens get more than one column.
- `DeviceTieringTest`: RAM boundaries, width boundaries, SDK range.

## [Unreleased] — M1 safety fixes (CI run 47245232149 green)

### Added

- `security/EncryptedPrefs.kt`: Android Keystore AES-GCM preference storage
  with an `enc:v1:` prefix and legacy plaintext migration.
- `runtime/TermuxDoctor.kt`: static Termux checks plus a real `echo` round trip
  with actionable failure text.
- `terminal/TerminalSessionStore.kt`: line-oriented tab-list codec.
- Workspace `checkpoint()` on `WorkspaceFileStore`, `LocalFileStore`, and
  `SafFileStore`.
- `FileChangeApplier.checkpoint()` called before the first write.
- Parser problem reporting (`AiPlan.problems`) and plan quarantine.
- Judge rules: shell metacharacters force APPROVE; `unsafeArgs` for
  `find`, `sort`, `date`, `rg`, `git`; read-only `git branch` flag allowlist.
- Settings: runtime package version, Termux doctor UI, honest session text.
- Release signing config driven by `PDS_*` environment variables; CI decodes a
  Base64 keystore and builds `assembleRelease` when secrets exist.
- Regression tests: judge bypasses, parser structure and 500-input fuzz,
  checkpoint ordering and failure, tab-store round trip.

### Changed

- Version 0.1.0 / code 1 -> 1.0.0 / code 2.
- Command timeout 30 s -> 15 minutes in the runtime and the AI session.
- Export and Godot placeholders now disable controls and say they are
  unavailable instead of faking output.
- Terminal tabs restore after process death as fresh shells.

### Fixed

- Plaintext AI and Git credentials.
- Silent parser drops and unclosed content blocks.
- Unconfirmed checkpoint-before-apply.
- Missing signed-release path.

### Known

- SSH private key remains plain PEM.
- Code Studio / 3D / Godot / Workstation / Export remain placeholders.
- No device or instrumented test run in this cycle.

## [0.1.0] — before the M0 audit

Historical. Terminal, AI Command Center, Git Center, database viewer, server,
and Settings existed. Version string did not match the documented state.
`PHASE_SUMMARY.md` claimed 14/14 phases; the audit found several placeholders.
