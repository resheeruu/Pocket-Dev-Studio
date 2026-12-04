# Code editor guide

## What it is

Code Studio. In this build, the screen is a placeholder. The editor engine
exists but is not connected.

## Why it exists

The long-term goal is editing project files without leaving the phone. The
engine was built first; the screen was replaced by a compiling stub after a
build failure.

## Current state — read this before filing a bug

- `ui/studio/CodeStudioScreen.kt` tells you the editor is unavailable.
- `editor/EditorTabs.kt`, `UndoStack.kt`, `FindReplace.kt`,
  `SyntaxHighlighter.kt`, `ProjectSearch.kt`, `ToolDiagnostics.kt`,
  `EditorAdapters.kt` exist with unit tests.
- No user path reaches those classes.

Status: **In progress (stub)**. See `FEATURE_REGISTRY.md`.

## Prerequisites

None beyond the app. Editing is not available, so there is nothing to set up.

## What you can do instead

- **Terminal Studio** for `cat`, `sed`, `grep`, `vim` (if present), and Git.
- **AI Command Center** for small file creation or modification, with approval
  and a checkpoint.
- **Git Center** for reviewing changes.

## Planned behaviour (not present yet)

The engine was designed for: multiple open files, undo/redo, find and replace,
syntax highlighting, project-wide search, and tool diagnostics. Treat this list
as a plan, not a description of the current screen.

## Common errors

| Symptom | Cause |
|---------|-------|
| "Editor unavailable in this build" | Expected; the stub is intentional |
| Tapping a project card opens a blank-looking screen | It opens the stub |
| No file list | The stub does not render a workspace browser |

## Permissions, network, cost

The editor, when wired, will read and write through the workspace store. It
will not need extra permissions beyond the folder you already picked. No
network and no cost.

## Limitations

- No editing in this build.
- Mobile keyboards and code are a poor match; even when wired, a hardware
  keyboard is the realistic input.

## Related

`COMPLETE_USER_GUIDE.md`, `GIT_GITHUB_GUIDE.md`, `KNOWN_LIMITATIONS.md`.
