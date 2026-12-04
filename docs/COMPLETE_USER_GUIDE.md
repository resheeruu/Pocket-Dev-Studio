# Complete user guide

## What it is

Every screen that exists in this build, with the exact labels shown and what
each control does.

## Why it exists

The dashboard is icon-driven. Icons without labels are hard to discover, so
this guide is the label map.

## Prerequisites

Installed app, Termux 0.109+, doctor passing. See `INSTALLATION_GUIDE.md`.

---

## Dashboard — "Pocket Dev Studio"

The start screen. A list of workspace projects.

| Control | Label / icon | What it does |
|---------|--------------|--------------|
| Top bar, terminal icon | Terminal Studio | Opens the embedded terminal |
| Top bar, play icon | Run command | Opens a one-shot command screen |
| Top bar, HTTP icon | API requests | Opens the request builder |
| Top bar, gear | Settings | Version, Termux doctor, limitations |
| Floating **+** | Add workspace folder | Android folder picker; access is persisted |
| Project card tap | — | Opens Code Studio for that project |
| Project card, clock icon | Git | Opens Git Center |
| Project card, robot icon | AI Command Center | Opens the agent |
| Project card, list icon | Database | Opens the SQLite viewer |
| Project card, server icon | Server | Opens the loopback static server |

Empty state text: "No projects yet. Tap + to pick a workspace folder."

---

## Settings

- **Pocket Dev Studio &lt;version&gt;** — read from the installed package at runtime.
- **Run doctor** — four checks: Termux installed, result API version,
  RUN_COMMAND permission, and a real echo round trip. Each FAIL line explains
  the fix.
- **Terminal sessions** — explains that tabs reopen as fresh shells after the
  app is killed; processes and scrollback are not restored.
- **Back to dashboard**.

---

## Terminal Studio

Covered in `TERMINAL_GUIDE.md`. Short version: up to four `/system/bin/sh`
tabs, split panes, Ctrl/Alt latches, copy/paste, process list.

---

## Run command

One command at a time, executed in Termux, with a 15-minute timeout and a
Cancelled button. It is the quickest way to test a command without opening a
tab. Output is shown as text; it is not an interactive shell.

---

## API requests

A small HTTP client:

- URL field accepts `http` or `https`.
- Headers are name/value pairs with **Add header** and **Remove**.
- Request body text area.
- Response status and body appear after sending.

Use it to probe the loopback server or any API you are allowed to call. The
request runs from the phone, not through a proxy.

---

## Database

Lists SQLite files in the workspace, then tables, then columns and rows.

- **Run read query** — a read-only query.
- **Run write (confirmed)** — opens a confirmation dialog before it writes.
  Nothing touches the database until you confirm **Write**.

Limitation: the viewer is intentionally narrow. Complex migrations are better
run from Terminal Studio or a real workstation.

---

## Server

Starts a static file server bound to `127.0.0.1` on a local port. The screen
shows the URL and an **Open in browser** button. It is not reachable from other
devices; that is deliberate.

---

## Git Center

Covered in `GIT_GITHUB_GUIDE.md`.

---

## AI Command Center

Covered in `AI_ASSISTANT_GUIDE.md` and `AI_AGENT_SAFETY.md`.

---

## Code Studio (placeholder)

The screen states that the editor is unavailable in this build. The editor
engine (tabs, undo, find/replace, syntax highlighting, diagnostics) exists in
`editor/` but is not connected to the screen. Do not expect file editing here
yet.

---

## 3D Studio (placeholder)

States that the 3D scene viewer is unavailable in this build.

---

## Godot Studio (placeholder)

**Scan Project** is disabled and the script list is always empty. The screen
says project scanning and script editing are not implemented yet.

---

## Workstation (placeholder shell)

An adaptive two-panel shell. It demonstrates the layout idea; it is not a
multi-tool workstation.

---

## Export & Share (placeholder)

Every control is disabled. Nothing is exported and nothing is shared.

---

## Common errors

See `TROUBLESHOOTING.md`. The most common are Termux grants and an AI base URL
that already includes `/chat/completions`.

## Permissions, network, cost

- Storage: only the folders you explicitly pick.
- Network: AI endpoint and API requests only.
- Cost: your AI provider's pricing; nothing else is billed.

## Limitations

The placeholder screens above and the limits in `KNOWN_LIMITATIONS.md`.

## Related

`TERMINAL_GUIDE.md`, `CODE_EDITOR_GUIDE.md`, `AI_ASSISTANT_GUIDE.md`,
`GIT_GITHUB_GUIDE.md`, `CREATIVE_TOOLS_GUIDE.md`.
