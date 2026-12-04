# Quick start

## What it is

The shortest path from install to a working terminal and an AI plan.

## Why it exists

Most first-run failures are Termux grants, not app bugs. Do these in order.

## Prerequisites

- The APK installed (see `INSTALLATION_GUIDE.md`).
- Termux 0.109+ from F-Droid.
- `allow-external-apps=true` set and Termux restarted.

## Steps

1. **Open Pocket Dev Studio.**
2. **Add a workspace.** Tap the **+** button. Pick a folder with Android's
   folder picker. The app asks for persistent read/write access; accept it.
3. **Check Termux.** Open **Settings** (gear icon) → **Run doctor**. All four
   lines should be PASS. Fix the first FAIL before continuing.
4. **Open a shell.** Tap the terminal icon in the top bar. Type `ls` and press
   Enter.
5. **Try the AI Command Center.** From the project card, tap the robot icon.
   Enter a base URL, API key, and model, then a task such as
   "list the files in this project".
   - A plan appears below **Plan**.
   - Read-only commands may be marked AUTO.
   - Anything consequential needs **Approve & run**.
   - **Reject** discards the plan.
6. **Try Git.** From the project card, tap the clock icon. **Initialize
   repository** creates a repo in the workspace. Stage, commit, and inspect the
   log.

## Expected result

A terminal that runs commands, a project in the dashboard, and an AI plan you
can approve or reject. Git works on the same folder.

## Not available in this build

- The project card itself opens **Code Studio**, which currently says the
  editor is unavailable.
- Export, 3D, Godot, and Workstation are placeholders.
- There is no auto-update.

## Common errors

- **Doctor passes but a command times out:** the command may take longer than
  15 minutes, or Termux was killed mid-run.
- **AI returns "endpoint error":** check the base URL ends before
  `/chat/completions`; the app appends that path.
- **Nothing happens on Approve:** the plan may contain a BLOCK command; the
  evidence area explains why.

## Related

- `COMPLETE_USER_GUIDE.md`, `AI_ASSISTANT_GUIDE.md`, `TERMINAL_GUIDE.md`.
