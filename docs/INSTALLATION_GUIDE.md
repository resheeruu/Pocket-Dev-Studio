# Installation guide

## What it is

How to put Pocket Dev Studio on an Android phone and make its two Termux
dependencies usable.

## Why it exists

The app does not ship a terminal; it drives Termux. Installing the APK alone
leaves the Terminal, Run command, and AI execution paths non-functional.

## Prerequisites

- Android 8.0 (API 26) or newer phone.
- Termux 0.109+ installed from **F-Droid**. The Play Store build is outdated
  and does not expose the result API this app needs.
- A debug APK built by CI, or a signed release APK if the signing secrets are
  configured.
- USB debugging only if you install with `adb`.

## Setup

### 1. Get the APK

CI publishes a debug APK on every push to `main`:

```sh
gh run list --limit 5
gh run download <run-id> -n app-debug
```

If the repository has release signing configured, a green run also produces
`app-release.apk` in the `app-release` artifact.

### 2. Install

```sh
adb install -r app-debug.apk
```

Or copy the APK to the phone and open it, allowing installs from that source.

If Android refuses an update over an existing install, uninstall the old copy
first. That deletes app-private data, including encrypted credentials and
saved terminal tabs.

### 3. Install Termux

Install Termux from F-Droid: <https://f-droid.org/packages/com.termux/>.
Open it once so it finishes its first-run setup.

### 4. Allow external commands

In Termux, run:

```sh
echo "allow-external-apps = true" >> ~/.termux/termux.properties
```

Then fully stop Termux (swipe it out of recents) and open it again. The setting
is read at startup.

### 5. Grant the RUN_COMMAND permission

Android Settings → Apps → Pocket Dev Studio → Special access → Additional
permissions → enable the Termux RUN_COMMAND permission (the label varies by
Android version, but it is under "Special access").

Some devices require you to open Settings → Apps → Special access → "Display
over other apps" or "Additional permissions" directly. If you cannot find the
permission, use the doctor below; it names the missing grant.

### 6. Verify with the doctor

Open the app → Settings → **Run doctor**. You want:

- Termux installed (version shown)
- Result API (0.109+) — PASS
- RUN_COMMAND permission — PASS
- Round-trip test — PASS, with a millisecond timing

A failing round trip usually means Termux was force-stopped. Open Termux once,
then run the doctor again.

## Usage example

After the doctor passes, open **Terminal Studio** from the dashboard's terminal
icon and type:

```sh
pwd
```

You should see the app's private files directory, which is the terminal HOME.

## Common errors

| Symptom | Cause | Fix |
|---------|-------|-----|
| "Termux is not installed" | Package `com.termux` missing | Install from F-Droid |
| "Result API not supported" | Termux older than 0.109 | Update Termux |
| Round trip times out | Termux was killed, or `allow-external-apps` is false | Open Termux, fix the property, restart it |
| Permission check fails | RUN_COMMAND permission not granted | Grant it in Special access |
| Install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | APK signed with a different key | Uninstall the old app first |

## Permissions, network, cost

- `com.termux.permission.RUN_COMMAND` — required to send commands to Termux.
- `INTERNET` — only for the AI provider you configure. The app has no
  telemetry and no default server.
- No cost to install. AI inference costs whatever your chosen provider charges.

## Limitations

- Termux must be installed for the same Android user; work profiles and
  secondary users are separate.
- Some OEM battery managers kill Termux in the background; the app cannot
  prevent that.
- The debug APK is not a production release and may be replaced by CI builds.

## Related

- `TERMINAL_GUIDE.md`, `TROUBLESHOOTING.md`, `BUILD_AND_RELEASE_GUIDE.md`.
