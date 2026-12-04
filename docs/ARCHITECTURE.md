# Architecture

## What it is

The actual structure of the app: modules, packages, data flow, and where the
safety boundaries sit.

## Why it exists

New features keep arriving. Without a map, the next screen duplicates a service
that already exists.

## Prerequisites

Kotlin and Jetpack Compose familiarity.

## Overview

```
Pocket Dev Studio (native Kotlin, single app module)
├── UI (Compose)
│   ├── screens/        Dashboard, Settings
│   ├── terminal/       Terminal Studio screen
│   ├── ai/             AI Command Center
│   ├── git/            Git Center
│   ├── dev/            API requests, database viewer, server
│   ├── runtime/        Run command
│   ├── studio/         Code Studio, 3D (placeholders)
│   ├── game-studio/    Godot (placeholder)
│   ├── workstation/    Workstation (placeholder shell)
│   ├── export/         Export & Share (placeholder)
│   └── navigation/     AppNav routes
├── Domain / services (in-process)
│   ├── ai/             TaskSession, PermissionGateway, PlanFormat, AgentRoles,
│   │                   providers, adapters
│   ├── workspace/      WorkspaceFileStore, LocalFileStore, SafFileStore,
│   │                   FileChangeApplier, PathValidator
│   ├── editor/         editor engine (tabs, undo, find/replace, highlighting,
│   │                   search, diagnostics) — not wired to UI
│   ├── git/            GitService (JGit)
│   ├── db/             SQLite reading and confirmed writes
│   ├── server/         loopback static server
│   ├── ssh/            key generation and storage
│   ├── security/       EncryptedPrefs
│   ├── data/           Room entities, DAO, repository
│   └── runtime/        Termux bridge, result parsing, doctor
└── Platform
    ├── Termux RUN_COMMAND (external app)
    └── Android Keystore, SAF, Room, network
```

## Key flows

### Agent execution

```
Task text
  -> AgentRoles.systemPrompt(role)
  -> ChatProvider (OpenAI-compatible /chat/completions)
  -> PlanFormat.parse  (bounds, problems)
  -> PermissionGateway.judgeCommand / judgeFileChange
  -> AWAITING_APPROVAL (UI)
  -> checkpoint all targets (refuse batch on failure)
  -> commands via TermuxRuntime, files via FileChangeApplier
  -> Evidence list, Phase.DONE
```

`TaskSession` phases: IDLE, PLANNING, AWAITING_APPROVAL, EXECUTING, DONE,
REJECTED, BLOCKED, ERROR. A plan with parser problems goes to BLOCKED before
approval. A blocked command also goes to BLOCKED.

### Workspace writes

`WorkspaceFileStore` is the interface. `LocalFileStore` uses `java.io.File` and
atomic move; `SafFileStore` uses DocumentsContract. Both implement
`checkpoint()`. `PathValidator` rejects traversal and absolute outsides.

### Terminal

`TerminalStudioManager` is a process-level singleton. It owns up to four
`TerminalSession` objects from Termux's library, persists the tab list through
`TerminalSessionStore`, and restores fresh shells after process death.

## Boundaries

| Boundary | Rule |
|----------|------|
| UI ↔ domain | Screens call services; services do not know about Compose |
| Domain ↔ platform | Termux, Keystore, SAF are behind small interfaces/adapters |
| Agent ↔ shell | Every command passes the gateway; no direct exec from UI |
| Agent ↔ files | Every change passes `FileChangeApplier` and a checkpoint |
| App ↔ network | Only user-configured endpoints; no default backend |

## Data storage

- Room: project list.
- SharedPreferences (encrypted): AI and Git credentials.
- Files: workspace content via SAF or app-private files; terminal tab list;
  `.bak` checkpoints; SSH keys.

## Decisions

See `DECISIONS.md` and `docs/adr/`. The important ones: native Kotlin, CI-first
builds, SAF, Termux RUN_COMMAND, Termux terminal components, JGit, supervised
agent loop, Keystore AES-GCM credentials.

## Known structural gaps

- `CodeStudioScreen` is a stub while the engine is complete; the seam is
  missing, not the logic.
- No `WindowSizeClass`; layout is compact-only.
- No `androidTest`; platform boundaries are untested.
- Plugin interfaces have no runtime.
- The plan protocol uses a line sentinel (`END_CONTENT`) with a documented
  collision limit.

## Related

`DECISIONS.md`, `AI_AGENT_SAFETY.md`, `BUILD_AND_RELEASE_GUIDE.md`.
