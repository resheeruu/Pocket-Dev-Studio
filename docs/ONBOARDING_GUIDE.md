# Onboarding guide

## What it is

A first-session learning path, in the order a new user should meet the app's
parts.

## Why it exists

The app assumes you know what a PTY, a SAF folder, and an OpenAI-compatible
endpoint are. That assumption is unfair on day one.

## Prerequisites

The app installed and the Termux doctor passing
(`INSTALLATION_GUIDE.md`).

## The path

### Step 1 — A folder is a project

Tap **+** on the dashboard and pick a folder. Everything the app does is
relative to that folder. The app remembers access through Android's persistent
URI permission, which survives reboots but not uninstalling the app.

If a screen says "no project", it means no folder was picked yet — not that
the app is broken.

### Step 2 — The terminal is the ground truth

Open **Terminal Studio** and run:

```sh
pwd
ls
```

The working directory is the app's private files area, not your picked
project. To reach the project from the shell, either `cd` to its path or use
the Git/AI/Database screens, which resolve the workspace themselves.

### Step 3 — Read-only first

In the AI Command Center, ask for something harmless:

```
Summarise the files in this project. Do not change anything.
```

Read the plan. The tag on each line tells you what the judge decided:
AUTO (safe read), APPROVE (needs your tap), BLOCK (never runs).

### Step 4 — Approve one change

Ask for a small edit, for example:

```
Create a file notes/hello.txt containing "hello".
```

The plan must be approved. Before any file is written, the app copies the
existing target to a `.bak` sibling. If that copy fails, nothing is written and
the session reports "Checkpoint failed; no files were written".

### Step 5 — Commit it

Open **Git** from the project card, **Initialize repository** if needed, stage,
commit. Now the change has two safety nets: the `.bak` copy and a commit.

### Step 6 — Learn the boundaries

Read `AI_AGENT_SAFETY.md` once. It explains why an agent cannot approve its own
action, why push and delete require explicit approval, and what the judge does
not catch.

## What to ignore for now

Code Studio, 3D, Godot, Workstation, Export, and the plugin system are
placeholders. Opening them is fine; expecting work from them is not.

## Common errors

| Mistake | What you see | Fix |
|---------|--------------|-----|
| Assuming the shell starts in the project | `pwd` shows app files | Use the Git/AI screens, or `cd` to the project path |
| Sending the API key with `/chat/completions` already in the URL | endpoint error | Base URL only; the app appends the path |
| Expecting AUTO for a piped command | APPROVE | Pipes and redirects always need approval |

## Related

`QUICK_START.md`, `AI_AGENT_SAFETY.md`, `KNOWN_LIMITATIONS.md`.
