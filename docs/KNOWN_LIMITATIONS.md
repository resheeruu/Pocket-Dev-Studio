# Known limitations

Everything here is true of this build. If a document elsewhere contradicts this
page, this page wins until the code changes.

## Not implemented (screens exist, do nothing useful)

| Area | Screen | State |
|------|--------|-------|
| Code editing | Code Studio | Stub. The editor engine exists in `editor/` with unit tests but is not wired to the screen. |
| 3D | 3D Studio | Stub. Says the scene viewer is unavailable. |
| Godot | Godot Studio | Stub. **Scan Project** disabled; script list always empty. |
| Workstation | Workstation | Layout shell only. |
| Export & Share | Export | Every control disabled. Nothing is written or shared. |
| Plugins | — | `PluginApi.kt` interfaces only. No loader, no permissions, no signing, no rollback. |

## Security gaps

- **SSH private key is plain PEM** under `filesDir/ssh/id_rsa` (BUG-001).
  Protected only by the Android app sandbox.
- **The command judge is a pattern matcher**, not a shell parser. A novel
  construction can reach APPROVE. Approval is the actual control.
- **No certificate pinning** for AI or Git endpoints; platform TLS applies.
- **Rooted devices** defeat both the Keystore and the sandbox.

## Data and durability

- **SAF writes delete before rename.** A crash exactly between the delete and
  the rename loses the file; the `.bak` sibling is the recovery path (BUG-006).
- **Terminal state does not survive process death.** Tabs are restored as
  fresh shells at HOME. Running commands, exit codes, and scrollback are lost.
- **Password/API key restore across devices is not reliable.** The Keystore key
  does not migrate, so encrypted values may be unreadable after a backup
  restore. Re-enter them.

## Platform and environment

- **No local Android toolchain on the development machine.** No Gradle wrapper
  and no SDK, so CI is the only build/test signal.
- **No `androidTest` source set.** Compose UI, SAF, Termux, and signing have no
  automated device coverage.
- **No device or emulator result recorded in this cycle.** The Android 8.0+
  claim is compile-time only.
- **No adaptive layout.** No `WindowSizeClass`; the UI is phone-shaped under
  600dp.
- **Termux 0.109+ required** from F-Droid, with `allow-external-apps=true` and
  the RUN_COMMAND permission. The Play Store build will not work.
- **Termux can be killed by OEM battery managers.** The app cannot prevent it.
- **Background execution is not guaranteed.** A long agent command can be cut
  off if Android kills the process; there is no foreground service.

## AI and plan format

- **`END_CONTENT` collision.** File content cannot contain a line that is
  exactly `END_CONTENT` (BUG-007).
- **No streaming, no tool calling, no memory** across tasks.
- **One plan at a time** per session.
- **8 commands per plan**, 200,000-character parser input, 50 file changes,
  100,000 characters per file, 200,000-token session budget.
- **15-minute command timeout.** There is no per-command override in the UI.

## Git

- **JGit in-process**, not the Git CLI: hooks and exotic options differ.
- **No interactive rebase UI.**
- **Large repositories may be slow** on entry-tier hardware. Not measured.
- **HTTPS with a token is the supported remote path**; SSH remotes are not
  configured in Git Center.

## Release and distribution

- **The signed release path has never been exercised.** It activates only when
  the four `PDS_*` secrets exist; none exist here.
- **No Play Store listing, no auto-update.**
- **No Gradle wrapper**, so a local build needs Gradle 8.7 installed.

## Accessibility and performance

- **No accessibility audit run.** No contrast measurement, screen-reader pass,
  or font-scale test recorded.
- **Terminal content is a custom view** and cannot be meaningfully read by a
  screen reader.
- **Performance is unmeasured** except the debug APK size (18,328,994 bytes at
  `04ce039`).

## Documentation

- **`PHASE_SUMMARY.md` still claims all 14 phases are implemented** (BUG-008).
  Treat it as historical. `FEATURE_REGISTRY.md` and this page are current.

## Related

`FEATURE_REGISTRY.md`, `BUG_TRACKER.md`, `RISK_REGISTER.md`,
`DEVICE_COMPATIBILITY_MATRIX.md`, `TEST_REPORT.md`.
