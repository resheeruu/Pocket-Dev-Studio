# Terminal guide

## What it is

Terminal Studio: an embedded shell in the app, built on Termux's
`terminal-emulator` and `terminal-view` libraries.

## Why it exists

Most development tasks on a phone are still shell tasks. A terminal that does
not require app-switching is the base layer the other screens assume.

## Prerequisites

- Termux installed only matters for `RUN_COMMAND` features. The embedded
  terminal is its own PTY running `/system/bin/sh` and does not need Termux
  permissions.
- No root required.

## Setup

Nothing. Open **Terminal Studio** from the dashboard's terminal icon.

The shell starts in the app's private files directory (`filesDir`), with:

- `HOME` = that directory
- `PATH` = the standard Android binary paths
- `TERM` = `xterm-256color`
- `TMPDIR` = the app cache directory

## Usage

| Action | How |
|--------|-----|
| New tab | The tab control in the terminal screen (up to 4) |
| Switch tab | Tap a tab |
| Split panes | The split control (shows two sessions) |
| Close tab | Close control; Enter on a dead shell also closes it |
| Ctrl / Alt | Toggle the latches, then type the key |
| Paste | The paste control reads the Android clipboard |
| Copy | Terminal copy gesture / control |
| Process list | The process panel lists running sessions and pids |

### Examples

```sh
pwd
ls -la
echo hello
cd /sdcard/Download
```

Remember that `/sdcard` access depends on Android storage permissions; the app
itself does not request broad storage access.

## What persists

- While the app process lives, sessions survive navigation and backgrounding.
- After Android kills the process (force-stop, reboot, memory pressure), the
  app restores the **tab list and titles** and opens **fresh shells** at HOME.
- Running commands, exit codes, and scrollback do not survive. The Settings
  screen says this too.

## Common errors

| Symptom | Cause | Fix |
|---------|-------|-----|
| Tab says "exited" | The shell process ended | Press Enter on the dead tab to close it, or open a new tab |
| Output is lost after returning | The app process was killed | Expected; start a new shell |
| `command not found` | `PATH` is the Android system path, not Termux's prefix | Use Termux commands through the Run command screen or install binaries under a path you control |
| Typing sends odd characters | A Ctrl/Alt latch is still on | Type one character to clear it, or toggle the latch off |

## Permissions, network, cost

- No network permission is used by the terminal itself.
- Commands run with the app's UID inside the app sandbox, not as root.
- No cost.

## Limitations

- Four tabs maximum.
- No scrollback restoration.
- No Termux package environment inside the embedded shell; it is Android's
  `/system/bin/sh`, not Termux's bash.
- Long-running work can be killed with the app process.

## Related

`INSTALLATION_GUIDE.md`, `AI_AGENT_SAFETY.md`, `KNOWN_LIMITATIONS.md`.
