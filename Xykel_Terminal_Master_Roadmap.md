# XYKEL TERMINAL

## Complete Mobile AI Vibe-Coding and Creative Workstation

### Architecture, engineering standards, risk review, implementation roadmap and release plan

**Document status:** Proposed master plan\
**Platform target:** POCO X7 Pro 5G / Android\
**Operating model:** Local-first, supervised AI agents\
**Interface:** Adaptive mobile and desktop-style layouts\
**Execution policy:** Local execution; optional internet-connected
services only when explicitly configured\
**Project status:** Planning only. No application code, packages, or
device configuration have been changed by this plan.

------------------------------------------------------------------------

# 1. Executive recommendation

Build Xykel Terminal as a **native Android workstation shell around
proven tools**, not as a replacement for every desktop application.

The product should give the user one coherent place to:

1.  Describe software or creative ideas in natural language.
2.  Ask supervised AI agents to plan, implement, test, debug and
    document projects.
3.  Edit code and files in a mobile-capable editor.
4.  Run commands through an authorized local Termux runtime.
5.  Preview local websites and supported application outputs.
6.  Manage Git repositories, dependencies, environments and project
    history.
7.  Create UI layouts, graphics, sprites and game assets.
8.  Work with Roblox and Godot projects within their actual Android
    compatibility limits.
9.  Create and edit 3D assets through an integrated, progressively
    developed 3D workspace.
10. Extend the workstation through a permission-controlled plugin
    system.

The central product principle is:

> **One interface, many integrated tools, one controlled local
> workspace, and an AI team that never takes consequential actions
> without the user's approval.**

Do not attempt to build a complete Blender, Figma, Roblox Studio,
Android Studio, Photoshop and VS Code replacement in the first release.
That would create an enormous, fragile project. Integrate existing
software and formats where possible, then build native features where
they provide a clear mobile advantage.

## 1.1 What "all-in-one" should mean

"All-in-one" means a unified launcher, workspace, project model, AI
orchestration layer, file access model, terminal, plugin manager and
creative toolset. It does **not** mean every desktop program can run
natively on Android or that the phone can match a workstation GPU.

The phone is the primary machine. Local compute, storage, RAM, Android
process limits, GPU support, thermals and battery are hard constraints.

------------------------------------------------------------------------

# 2. Product vision and user experience

## 2.1 Three adaptive work modes

### Mobile mode

-   Chat-first interface.
-   One primary workspace at a time.
-   Editor, terminal and preview open as bottom sheets or switchable
    panels.
-   Large touch targets and a mobile coding keyboard toolbar.
-   Quick project switching and persistent task status.

### Workstation mode

-   Landscape-first desktop-style layout.
-   Resizable AI/chat, file explorer, editor, terminal and preview
    panels.
-   Multiple tabs and split editors.
-   Keyboard shortcuts, mouse support and context menus.
-   External display support where Android and the device permit it.
-   Remembered layouts per project.

### Creative mode

-   Canvas and viewport prioritized.
-   Toolbars, layers, scene hierarchy, asset browser and timeline.
-   Touch gestures plus keyboard/mouse controls.
-   Performance-aware viewport quality and preview modes.

The UI must adapt to window size and input devices, not merely rotate
the same phone layout.

## 2.2 Core interaction loop

1.  User describes an outcome.
2.  AI Orchestrator asks only necessary clarifying questions.
3.  Architect agent creates a plan and identifies risks.
4.  User approves the plan.
5.  Developer agent proposes a bounded set of changes.
6.  Permission Gateway checks each tool and command.
7.  User approves actions requiring consent.
8.  Agents run tests and inspect results.
9.  Reviewer agent summarizes the diff, test evidence and remaining
    risks.
10. User accepts, rejects or requests revisions.
11. Git checkpoint records the accepted state.

The interface should always make clear: - What the AI is doing. - Which
files it can access. - Which commands it intends to run. - Whether a
command changes files, installs software or uses the network. - What has
succeeded, failed or not yet been verified.

------------------------------------------------------------------------

# 3. Final architecture

## 3.1 High-level architecture

``` text
┌─────────────────────────────────────────────────────────┐
│                  XYKEL TERMINAL ANDROID                 │
│                                                         │
│  Adaptive UI: Mobile | Workstation | Creative           │
│                                                         │
│  AI Command Center | Project Hub | Plugin Center        │
│  Code Studio | Terminal | Preview | Design | 3D         │
└────────────────────────────┬────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────┐
│                 APPLICATION CORE                        │
│                                                         │
│  Workspace Service | Project Registry | Session Store   │
│  Permission Gateway | Audit Log | Settings | Database   │
│  Event Bus | Backup/Recovery | Notifications             │
└────────────────────────────┬────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────┐
│                 AI ORCHESTRATION                        │
│                                                         │
│  Planner | Task Queue | Agent Adapter | Tool Registry   │
│  Context Builder | Diff Review | Approval Workflow      │
│  Provider Adapter | Usage Controls | Agent Logs          │
└────────────────────────────┬────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────┐
│              EXECUTION AND INTEGRATION                  │
│                                                         │
│  Termux Bridge | PTY Sessions | File Providers          │
│  LSP Bridge | Git Adapter | Preview Server              │
│  Plugin Runtime | Game/3D Asset Adapters                 │
└────────────────────────────┬────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────┐
│                  ANDROID / LOCAL DEVICE                 │
│                                                         │
│  Android APIs | Termux | Local Toolchains | GPU         │
│  User-Authorized Storage | Network APIs | Local Projects │
└─────────────────────────────────────────────────────────┘
```

## 3.2 Architectural rules

-   UI must not directly execute shell commands.
-   Agents must not directly bypass the Permission Gateway.
-   All project file access must pass through a Workspace/File service.
-   Runtime integration must be replaceable; do not hardwire every
    feature to Termux internals.
-   Plugins must use documented, versioned interfaces.
-   Long-running work must survive ordinary activity recreation and
    recover gracefully after process death.
-   UI state, persistent project state and runtime process state must be
    kept separate.
-   Each feature module owns its screens, domain logic and tests.
-   Core modules must not depend on feature modules.
-   No feature may silently install tools or change global shell
    configuration.

## 3.3 Suggested technology stack

  -----------------------------------------------------------------------
  Layer                   Proposed technology     Decision notes
  ----------------------- ----------------------- -----------------------
  Android application     Kotlin                  Native Android
                                                  development

  UI                      Jetpack Compose +       Adaptive layouts and
                          Material 3              accessibility

  Architecture            Modular MVVM / clean    Avoid a monolithic
                          boundaries              application

  Persistence             Room / SQLite           Project metadata,
                                                  settings, task history

  Secrets                 Android Keystore-backed Never put API keys in
                          storage                 project files or logs

  File access             Storage Access          User-selected folders
                          Framework               and documents

  Runtime                 Termux external-app     Requires compatible
                          integration             Termux build and
                                                  permission setup

  Terminal                PTY bridge + tested     Validate Android
                          terminal emulator       compatibility and
                          component               license

  Code editor             Mobile-capable editor   Evaluate IME,
                          component               selection, large files,
                                                  licensing

  Language intelligence   LSP adapters            Language servers run
                                                  locally when feasible

  Networking              OkHttp or Android       Network policy and
                          platform APIs           timeouts

  Git                     Existing local Git      Avoid duplicating Git
                          runtime initially       before need is proven

  3D rendering            Filament evaluation     Rendering only;
                                                  modeling tools are
                                                  separate work

  3D formats              glTF/GLB, OBJ where     Interoperability and
                          appropriate             asset pipeline

  Build                   Gradle + Android Gradle Version pinning and CI
                          Plugin                  

  Tests                   Kotlin/JUnit, Android   Layer-specific
                          instrumentation,        verification
                          integration tests       
  -----------------------------------------------------------------------

These are proposed choices, not verified dependencies. Select exact
versions only after a compatibility and licensing spike.

------------------------------------------------------------------------

# 4. Module boundaries and responsibilities

Recommended repository structure:

``` text
XykelTerminal/
├── app/
├── build-logic/
├── core/
│   ├── common/
│   ├── model/
│   ├── database/
│   ├── workspace/
│   ├── filesystem/
│   ├── security/
│   ├── permissions/
│   ├── events/
│   ├── runtime-api/
│   ├── performance/
│   └── backup/
├── integrations/
│   ├── termux/
│   ├── opencode/
│   ├── git/
│   ├── lsp/
│   ├── android-storage/
│   ├── godot/
│   └── roblox/
├── features/
│   ├── dashboard/
│   ├── projects/
│   ├── ai-command-center/
│   ├── agents/
│   ├── approvals/
│   ├── terminal/
│   ├── editor/
│   ├── explorer/
│   ├── preview/
│   ├── git-studio/
│   ├── runtime-manager/
│   ├── api-studio/
│   ├── database-studio/
│   ├── design-studio/
│   ├── art-studio/
│   ├── gamestudio/
│   │   ├── shared/
│   │   ├── roblox/
│   │   ├── godot/
│   │   └── 2d/
│   ├── studio3d/
│   │   ├── viewport/
│   │   ├── scene/
│   │   ├── modeling/
│   │   ├── materials/
│   │   ├── uv/
│   │   ├── animation/
│   │   └── export/
│   ├── plugins/
│   ├── settings/
│   └── diagnostics/
├── plugin-api/
├── docs/
└── tests/
```

## 4.1 Core modules

### `core:model`

-   Stable domain models: Project, Workspace, AgentTask,
    ApprovalRequest, Tool, Plugin, RuntimeSession.
-   No Android UI dependencies.
-   Serialization compatibility and migration tests.

### `core:workspace`

-   Project roots and workspace registry.
-   Workspace identity and lifecycle.
-   Authorized roots and project-specific settings.
-   Prevent path traversal outside authorized roots.

### `core:filesystem`

-   Read, write, list, rename and delete operations.
-   SAF document-provider support.
-   File change notifications where available.
-   Atomic writes and recovery.
-   File-size limits and binary-file handling.

### `core:permissions`

-   Tool capability declarations.
-   Command risk classification.
-   Approval state machine.
-   Scoped permissions with expiry.
-   Revocation and audit trail.

### `core:runtime-api`

-   Abstract interface for starting, stopping and observing processes.
-   Runtime health checks.
-   Process/session IDs and exit codes.
-   Output streaming and cancellation.
-   Termux-specific details remain in the integration module.

### `core:database`

-   Project metadata, task history, preferences, recent files and audit
    records.
-   Database migrations.
-   No storage of raw API secrets in ordinary tables.

### `core:performance`

-   App memory and process health.
-   Device thermal status where available.
-   Storage estimates.
-   Adaptive preview quality and background-work policy.
-   Do not promise unrestricted access to all system metrics.

## 4.2 Feature modules

Each feature owns its UI and domain workflows but calls core services
through interfaces. Avoid direct feature-to-feature dependencies. For
example, 3D Studio requests file access from `core:filesystem`; it does
not directly manipulate Termux directories.

------------------------------------------------------------------------

# 5. AI agent system: supervised autonomy

## 5.1 Initial agents

  -----------------------------------------------------------------------
  Agent                   Responsibility          Restrictions
  ----------------------- ----------------------- -----------------------
  Orchestrator            Assign tasks and        Cannot bypass
                          maintain status         permissions

  Architect               Design modules and      Cannot silently change
                          implementation plan     project

  Developer               Implement approved      Workspace-scoped writes
                          tasks                   

  Tester                  Run approved test       No unrestricted system
                          commands                access

  Debugger                Diagnose failures and   Changes remain
                          propose fixes           reviewable

  Reviewer                Inspect diffs, tests    Does not self-approve
                          and risks               changes

  Documenter              Maintain README and     Must not invent test
                          technical docs          results

  Designer                Produce UI              Must identify generated
                          specifications and      or imported assets
                          assets                  
  -----------------------------------------------------------------------

Start with one orchestrator and a small number of sequential agents.
Parallel agents can conflict over the same files and consume more
memory/context. Add parallelism only after locking, branch/worktree
isolation and conflict recovery work reliably.

## 5.2 Agent task contract

Every task should contain: - Task ID and project ID. - User request and
acceptance criteria. - Authorized workspace paths. - Allowed tools and
commands. - Prohibited actions. - Expected output files. - Test
requirements. - Approval requirements. - Time, output and resource
limits. - Final report with evidence.

## 5.3 Approval state machine

``` text
PROPOSED
   |
   v
POLICY CHECK
   |
   +---- denied ----> REJECTED
   |
   +---- approval needed ----> WAITING_FOR_USER
   |                              |
   |                              +--> APPROVED
   |                              +--> REJECTED
   |
   v
EXECUTING
   |
   +--> SUCCEEDED
   +--> FAILED
   +--> CANCELLED
```

The system must not treat a tool call as successful until it receives a
real result. Approval must identify the exact command, working
directory, affected paths and network effects. A material change to the
command invalidates the previous approval.

## 5.4 Risk tiers

-   **Tier 0 --- Read-only:** list files, inspect source, read logs.
-   **Tier 1 --- Reversible project edits:** create or modify files
    inside the approved project; always show a diff.
-   **Tier 2 --- External or environment changes:** install packages,
    change project dependencies, use network APIs, modify shell
    configuration.
-   **Tier 3 --- Destructive or sensitive:** delete directories,
    overwrite data, change global settings, publish, deploy, push,
    access secret stores or execute privileged commands.

Require explicit user approval for Tiers 2 and 3. For Tier 1,
user-configurable supervision may permit bounded edits but must retain
diff visibility, checkpoints and undo/recovery. No agent may approve its
own request.

------------------------------------------------------------------------

# 6. Creative and development capabilities: realistic scope

## 6.1 UI/UX Design Studio

Build progressively: 1. Canvas and page model. 2. Frames, shapes, text
and reusable components. 3. Alignment, constraints, grids and spacing.
4. Color, typography and design tokens. 5. Layer tree and property
inspector. 6. Component library. 7. Interactive prototype links and
states. 8. Export to PNG/SVG and design tokens. 9. Generate code from
selected components. 10. AI layout suggestions with preview and
approval.

Do not claim Figma compatibility unless file-format import/export has
been implemented and tested. A native design editor is a substantial
project.

## 6.2 Art Studio

Build: 1. Canvas, zoom, pan and touch gestures. 2. Layers and
non-destructive edits. 3. Brush, eraser, fill, selection and transforms.
4. Text, shapes and gradients. 5. Sprite and pixel-art modes. 6. Sprite
sheets and frame timeline. 7. PNG, JPEG and SVG export as supported. 8.
Texture preview and game-asset metadata. 9. Optional image-generation
provider integration.

AI image generation may require an online provider. Do not imply a
high-quality image model runs locally on the phone unless a compatible
local model is independently validated.

## 6.3 3D Studio: Blender-style, not an assumed Blender clone

### First usable release

-   3D viewport.
-   Scene hierarchy.
-   Camera navigation and transform gizmos.
-   Cube, sphere, plane, cylinder and other primitives.
-   Move, rotate and scale.
-   Basic materials and lights.
-   Import/export GLB/glTF and OBJ where supported.
-   Save/reopen scene reliably.

### Intermediate release

-   Vertex, edge and face selection.
-   Basic mesh editing.
-   Extrude, inset, bevel and subdivision where practical.
-   UV inspection and basic UV editing.
-   Texture assignment.
-   Basic keyframe animation.
-   Asset library and reusable presets.

### Advanced investigation

-   Sculpting.
-   Rigging and skinning.
-   Advanced node-based materials.
-   Physics simulation.
-   Advanced animation and rendering.
-   Large-scene optimization.

These advanced features may exceed a reasonable phone-first scope. Test
them individually before promising them.

**Blender reality:** Blender's complete desktop experience is not a
dependable native Android capability. Xykel can create an integrated 3D
editor and support interoperable assets. It should not advertise full
Blender parity until proven feature by feature.

## 6.4 Game Studio

### Roblox

-   Luau editing and syntax support.
-   Rojo project workflows where compatible.
-   Formatting, linting and testing integrations.
-   Git and project structure.
-   Asset organization.
-   Supported Open Cloud workflows after authentication and API review.

Roblox Studio remains a desktop application. Do not promise the full
Studio scene editor or live plugin workflow on Android.

### Godot

-   Detect and open supported Godot projects.
-   Use the official Android editor where supported.
-   Project file and script management.
-   Git integration.
-   Asset preview and import workflows.
-   Export/test workflow verification per engine version.

Godot Android support and editor limitations must be checked against the
exact version being targeted.

### General 2D/3D games

-   Sprites, tilesets and animations.
-   Asset conversion and validation.
-   Project templates.
-   Engine-specific export checks.
-   No claim that Unity or Unreal desktop editors are fully available
    natively on Android.

------------------------------------------------------------------------

# 7. Plugin and extension architecture

## 7.1 Plugin categories

-   Language and formatter plugins.
-   AI agents and AI tools.
-   UI themes and layouts.
-   Design and art tools.
-   Game-engine adapters.
-   3D importers/exporters.
-   Project templates.
-   Automation workflows.
-   Diagnostics and productivity tools.

## 7.2 Plugin manifest

Each plugin should declare: - Unique ID and version. - Name, author and
description. - Minimum Xykel API version. - Supported Android versions
and architectures. - Entry points and capabilities. - File access
scope. - Network requirements. - Runtime dependencies. - License and
update source. - Signature/hash and integrity information.

## 7.3 Plugin security

-   No unrestricted plugin access to every project by default.
-   No arbitrary shell execution without permission.
-   No silent network calls.
-   No embedded or exported credentials.
-   Explicit capability grants and revocation.
-   Signed packages or verified trusted sources.
-   Version pinning and rollback.
-   Plugin crash isolation where technically feasible.
-   Resource limits and timeout handling.
-   Audit log for sensitive plugin actions.

Do not build a public plugin marketplace until the plugin API, signing,
permissions, update and rollback systems are stable.

------------------------------------------------------------------------

# 8. Key weaknesses, likely errors and fixes

  -----------------------------------------------------------------------
  Risk / weakness         Why it matters          Required fix
  ----------------------- ----------------------- -----------------------
  Scope is too large      A full creative suite   Ship vertical slices;
                          could take years        prioritize a usable
                                                  coding core

  Android sandbox         App cannot freely       Supported Termux
                          browse Termux private   integration and SAF
                          storage                 

  Termux command          Requires compatible app Verify actual installed
  interface compatibility version, permission and Termux build before
                          configuration           designing bridge

  Limited storage         SDKs, caches and game   Audit first; modular
                          assets can consume many downloads; cache
                          GB                      controls

  Memory pressure         Editors, agents and 3D  One active heavy task;
                          viewport compete for    lazy-load modules;
                          RAM                     background limits

  Thermal throttling      Long builds and         Performance modes,
                          rendering reduce        short tasks,
                          performance             pause/resume

  AI provider cost/limits Online inference can be Provider abstraction,
                          rate-limited or paid    user-set budget, clear
                                                  usage display

  AI hallucinations       Agents can invent APIs  Verify outputs with
                          or claim tests passed   tools; cite logs; never
                                                  invent success

  Agent conflicts         Parallel agents may     Sequential default;
                          overwrite changes       isolated
                                                  worktrees/branches
                                                  later

  Command injection       Natural-language input  Structured tool calls,
                          can become dangerous    command policy and
                          shell input             explicit approvals

  Credential leakage      Logs or prompts may     Keystore, redaction,
                          expose secrets          scoped credentials and
                                                  secret scanning

  Plugin supply-chain     Third-party code can be Signature verification,
  risk                    malicious               permissions, trusted
                                                  sources

  3D scope                Full Blender parity is  Build focused modeling
                          unrealistic initially   workflows and
                                                  interoperable exports

  Roblox limitations      Studio is not a full    Offer mobile Luau
                          Android editor          workflows, not false
                                                  Studio parity

  Build tooling footprint Android SDK/NDK can be  Use CI initially if
                          huge                    local build setup is
                                                  too costly

  Background process      Android may kill long   Persist task state and
  termination             tasks                   recover sessions

  External display        Android desktop modes   Test device-specific
  variability             vary by device/OS       support and provide
                                                  fallback

  Licensing               Embedded                License review before
                          editor/rendering        dependency adoption
                          libraries may impose    
                          conditions              

  Data loss               AI edits and            Atomic writes, Git
                          interrupted writes can  checkpoints and
                          damage projects         backup/restore
  -----------------------------------------------------------------------

## 8.1 Most important strategic correction

Do not begin with 3D modeling, a marketplace or a complex multi-agent
framework.

First prove this complete loop:

**Prompt → Plan → Approval → Edit files → Run local command → Inspect
result → Test → Review diff → Undo or commit.**

If this loop is reliable, Xykel has a strong foundation. Every later
creative tool can reuse it.

------------------------------------------------------------------------

# 9. Detailed implementation roadmap

The following is a gated roadmap. Each phase has deliverables and exit
criteria. A phase is not complete just because code exists; it must pass
its tests on the target device.

## Phase 0 --- Read-only environment discovery

**Purpose:** Know the actual device and existing Termux environment
before changing anything.

Tasks: 1. Confirm device model, Android version, SDK and CPU ABI. 2.
Confirm Termux version and package source. 3. Measure internal and
shared storage. 4. Inspect available RAM and swap. 5. Detect installed
development tools. 6. Measure selected cache and project-directory
sizes. 7. Check existing repository status and current branches. 8.
Check proot-distro availability. 9. Identify existing OpenCode
directories without reading or printing secrets. 10. Return the audit
output for review.

**Exit criteria:** Audit output reviewed; no unexplained large storage
usage; existing projects and configurations identified; safe next
actions agreed.

**No installations, upgrades, cleanup, file edits or configuration
changes in this phase.**

## Phase 1 --- Feasibility and native foundation

Tasks: 1. Choose the source repository and branch after checking
existing repositories. 2. Create architecture decision records. 3.
Verify Android Studio/Gradle/AGP/Kotlin compatibility. 4. Choose local
build or CI based on storage and environment. 5. Create minimal native
Kotlin app. 6. Add Compose navigation and adaptive layouts. 7. Add
theme, settings and diagnostics. 8. Add Room schema and migrations. 9.
Add unit-test and build workflows. 10. Produce a debug APK and install
it on the target device.

Deliverables: - Launching native app. - Dashboard and navigation. -
Build instructions. - CI workflow if needed. - Architecture and security
documents.

Exit criteria: - App installs and launches. - Portrait and landscape
navigation work. - Build is reproducible. - No runtime secrets
committed.

## Phase 2 --- Workspace and file access

Tasks: 1. Define Project and Workspace models. 2. Implement project
creation and registration. 3. Add SAF folder selection. 4. Implement
safe file listing and reading. 5. Add atomic file writes. 6. Add path
validation and workspace boundaries. 7. Add file change tracking. 8. Add
backup and recovery behavior. 9. Test read-only and write permissions.
10. Test revoked folder access and missing folders.

Exit criteria: - User can select a folder. - App can safely browse and
edit authorized files. - Unauthorized paths are rejected. - Interrupted
writes do not corrupt project files.

## Phase 3 --- Termux runtime integration

Tasks: 1. Verify Termux app identity and supported integration
mechanism. 2. Verify RUN_COMMAND support for the installed build. 3.
Verify user permission and allowlist requirements. 4. Build a small
proof of concept for one harmless command. 5. Capture stdout, stderr and
exit status. 6. Implement start, stop, timeout and cancellation. 7. Add
process/session identity. 8. Add structured error handling. 9. Add
runtime health check. 10. Document required user-side setup.

Exit criteria: - Xykel starts an authorized command. - It displays
output and exit code. - It can cancel a process. - It cannot silently
access unauthorized paths. - It does not expose Termux credentials.

If this integration is unavailable in the installed version, stop and
evaluate the supported alternatives. Do not bypass Android sandbox
protections.

## Phase 4 --- Terminal Studio

Tasks: 1. Select and license-review terminal rendering component. 2.
Connect PTY output to terminal view. 3. Implement input and terminal
resizing. 4. Add tabs and session restoration. 5. Add split panes. 6.
Add selection, copy and paste. 7. Add keyboard toolbar and shortcuts. 8.
Add command history and autocomplete where supported. 9. Add process
list and cancellation. 10. Test long output, colors, Unicode and
terminal resizing.

Exit criteria: - Interactive shell works. - Multiple sessions work
within resource limits. - No lost output during normal lifecycle
changes. - Cancellation and recovery are reliable.

## Phase 5 --- Code Studio

Tasks: 1. Select editor component and verify mobile keyboard behavior.
2. Add file explorer. 3. Add editor tabs and split views. 4. Add syntax
highlighting. 5. Add find/replace and project search. 6. Add autosave
and dirty-state indicators. 7. Add LSP adapter. 8. Add diagnostics and
code actions. 9. Add formatter/linter adapters. 10. Test large files,
Unicode, undo/redo and interrupted edits.

Exit criteria: - User can open, edit and save a project. - Editor state
recovers after ordinary process recreation. - Diagnostics match actual
tool output. - Large files do not freeze the entire app.

## Phase 6 --- AI Command Center and supervised agents

Tasks: 1. Define provider abstraction. 2. Integrate one compatible
coding-agent engine. 3. Build task and agent data models. 4. Build AI
conversation UI. 5. Implement Architect agent workflow. 6. Implement
Developer agent workflow. 7. Implement permission gateway. 8. Show exact
proposed commands and file changes. 9. Implement approval/rejection. 10.
Add diff review and checkpoints. 11. Add test execution and evidence
capture. 12. Add Reviewer and Documenter workflows. 13. Add usage
limits, timeouts and cancellation. 14. Test malicious prompts and unsafe
command proposals.

Exit criteria: - A natural-language task produces a plan. - User can
approve or reject. - Approved edits are scoped. - Commands follow
permission policy. - Test results are verified, not invented. - Changes
can be reverted.

## Phase 7 --- Git and Developer Center

Tasks: 1. Integrate local Git. 2. Show status, diff and history. 3.
Support branch creation and switching. 4. Support commit creation. 5.
Add remote configuration and authentication. 6. Add GitHub integration
where authorized. 7. Add SSH key workflow with secure storage. 8. Add
API request workspace. 9. Add database viewer/editor for supported
databases. 10. Add local server manager.

Exit criteria: - Basic Git operations work on a test repository. -
Credentials are not logged. - Remote push requires explicit approval. -
API requests show network and secret handling clearly.

## Phase 8 --- UI/UX Design Studio

Tasks: 1. Create document/canvas model. 2. Add shapes, text and image
layers. 3. Add selection and transforms. 4. Add alignment, grids and
constraints. 5. Add colors, typography and reusable components. 6. Add
layer hierarchy and property panel. 7. Add prototype links and
interactions. 8. Add design tokens. 9. Add PNG/SVG export. 10. Add
design-to-code experiments with user review.

Exit criteria: - User can create and save a basic interface design. -
Reopening preserves layout. - Export is validated. - Generated code is
previewed before replacing project files.

## Phase 9 --- Art and 2D Studio

Tasks: 1. Build canvas, zoom and pan. 2. Add brush and eraser. 3. Add
layers and blend behavior where supported. 4. Add selection and
transforms. 5. Add text and shapes. 6. Add sprite/pixel-art mode. 7. Add
frame timeline and sprite-sheet export. 8. Add texture preview and asset
metadata. 9. Add optional AI image provider adapter. 10. Test large
image memory behavior.

Exit criteria: - User can create and export a basic sprite or graphic. -
Undo/redo works. - File formats and limitations are clearly displayed. -
Memory use remains bounded.

## Phase 10 --- Game Studio

### Godot track

1.  Detect supported project files.
2.  Open supported projects in Godot Android editor.
3.  Add project metadata and file management.
4.  Add Git workflows.
5.  Add script editing and diagnostics.
6.  Validate export/test workflows on a specific Godot version.

### Roblox track

1.  Add Luau project templates.
2.  Add Luau editor support.
3.  Integrate formatter and linter after compatibility tests.
4.  Add Rojo workflow where supported.
5.  Add test/automation tooling where supported.
6.  Add supported Roblox API integrations.
7.  Clearly identify tasks that still require desktop Roblox Studio.

Exit criteria: - A Godot project can be managed and opened through
supported Android workflows. - A Roblox Luau project can be edited and
validated. - Unsupported desktop-only workflows are not misrepresented.

## Phase 11 --- 3D Studio

### Initial milestone

1.  Render a basic scene.
2.  Add scene hierarchy.
3.  Add camera controls.
4.  Add primitive creation.
5.  Add move/rotate/scale.
6.  Add basic material and light controls.
7.  Save and reopen a scene.
8.  Export and re-import a GLB asset.

### Intermediate milestone

1.  Add vertex/edge/face selection.
2.  Add basic mesh operations.
3.  Add material editor improvements.
4.  Add UV preview and basic editing.
5.  Add texture assignment.
6.  Add simple keyframe animation.
7.  Add asset library and validation.

### Advanced milestone

Evaluate sculpting, rigging, advanced animation, physics and complex
rendering individually. Do not commit to these until device performance
and implementation cost are measured.

Exit criteria: - A basic model can be created, saved, exported and
imported into a compatible target. - Viewport performance remains usable
on the device. - Unsupported advanced operations are clearly marked.

## Phase 12 --- Plugin platform

Tasks: 1. Freeze initial plugin API. 2. Define plugin manifest and
version compatibility. 3. Define capabilities and permission prompts. 4.
Implement installation and verification. 5. Implement enable/disable and
removal. 6. Implement updates and rollback. 7. Add resource limits and
timeouts. 8. Add plugin crash handling. 9. Add developer documentation.
10. Run security tests before a public catalog.

Exit criteria: - A sample plugin can add a controlled feature. - Plugin
permissions can be reviewed and revoked. - Invalid or incompatible
plugins are rejected. - Updates can be rolled back.

## Phase 13 --- Workstation and external devices

Tasks: 1. Add adaptive window-size classes. 2. Add desktop-style
resizable panels. 3. Add keyboard shortcut registry. 4. Add mouse focus
and context menus. 5. Add external display layout testing. 6. Add
project-specific workspace layouts. 7. Add clipboard and file drag/drop
where supported. 8. Test reconnection and display changes.

Exit criteria: - Mobile mode remains comfortable. - Landscape mode
supports productive multi-panel work. - Keyboard and mouse workflows are
reliable. - Unsupported external-display features degrade gracefully.

## Phase 14 --- Hardening and release

Tasks: 1. Run unit and integration suites. 2. Run target-device
functional tests. 3. Test low-storage behavior. 4. Test low-memory and
process-kill recovery. 5. Test thermal behavior during sustained
workloads. 6. Run dependency and license audits. 7. Run security review
and secret scanning. 8. Test plugin permission boundaries. 9. Test
backup and restore. 10. Generate signed release build. 11. Verify APK
integrity and install/upgrade path. 12. Publish release notes and known
limitations. 13. Create rollback plan.

Exit criteria: - Release build installs and launches. - Critical
workflows pass. - No known critical security issue remains. - Data
recovery is tested. - Known limitations are documented.

------------------------------------------------------------------------

# 10. Testing and quality gates

Every phase must have: - Unit tests for core logic. - Integration tests
for boundaries. - Device tests for Android-specific behavior. - Negative
tests for permission failures. - Recovery tests for interrupted work. -
Performance measurements on the target phone.

## Critical end-to-end test

Create a sample project with a user prompt:

"Create a simple local web application with a home page, settings page
and a small task list."

Verify: 1. AI creates a plan. 2. User approves the plan. 3. Developer
creates files inside the selected project. 4. Xykel shows a diff. 5.
Required package installation asks for approval. 6. Local server starts
through Termux. 7. Preview displays the page. 8. Tester checks core
behavior. 9. Reviewer reports results with logs. 10. User can revert all
generated changes.

Do not call the product a working vibe-coding workstation until this
loop passes on the actual phone.

------------------------------------------------------------------------

# 11. Storage, memory and performance policy

## Storage

-   Audit first.
-   Avoid installing Android SDK/NDK locally unless the device has
    sufficient free storage and the build workflow requires it.
-   Use CI for Android APK builds initially if local build requirements
    are too large.
-   Install language runtimes only when requested.
-   Provide cache inspection and user-approved cleanup.
-   Keep project files and runtime caches separate.
-   Never automatically delete user projects or package data.

## Memory

-   Keep only necessary editor/viewport components active.
-   Avoid running multiple large AI agents in parallel by default.
-   Stream terminal output with bounded buffers.
-   Load project trees lazily.
-   Pause background previews when not needed.
-   Save state before memory-intensive operations.

## Thermals and battery

-   Provide Eco, Balanced and Performance modes.
-   Limit prolonged rendering and builds when device temperature rises.
-   Allow jobs to pause and resume where possible.
-   Avoid claiming that Android can guarantee uninterrupted background
    execution.

## Local-first AI

Local command execution does not mean AI inference is automatically
local. Provider choices must be explicit: - Online provider: network
required; may cost money. - Local model: only if hardware, model size,
runtime and speed are validated. - Hybrid: local tools and files with
optional remote inference.

Show provider, estimated usage where available, and whether project
content leaves the device.

------------------------------------------------------------------------

# 12. Security and privacy checklist

-   [ ] No API keys or passwords committed to Git.
-   [ ] Credentials protected using platform secure storage.
-   [ ] Secrets redacted from logs and AI context.
-   [ ] Project paths scoped to authorized workspaces.
-   [ ] Termux bridge uses supported permissions.
-   [ ] Destructive commands require explicit approval.
-   [ ] Package installs require approval.
-   [ ] Network actions are visible.
-   [ ] Plugins declare capabilities.
-   [ ] Plugin signatures/integrity are verified.
-   [ ] Agent actions have audit records.
-   [ ] User can cancel active tasks.
-   [ ] Backups and recovery are tested.
-   [ ] Permission revocation is tested.
-   [ ] No agent can approve its own privileged operation.

------------------------------------------------------------------------

# 13. Final product acceptance checklist

Xykel Terminal is ready for its first stable release only when the
following core criteria pass:

### Workstation

-   [ ] Native Android app installs and launches.
-   [ ] Adaptive mobile and landscape interfaces work.
-   [ ] Workspace can be created, opened and restored.
-   [ ] Keyboard and mouse support works for core workflows.

### Coding

-   [ ] Terminal can execute approved local commands.
-   [ ] Code editor can edit and save files.
-   [ ] Project search and diagnostics work.
-   [ ] Git status, diff and commit work.
-   [ ] Local preview works for supported projects.

### AI

-   [ ] Natural-language tasks create actionable plans.
-   [ ] Agent actions are supervised.
-   [ ] Changes and commands are visible.
-   [ ] Approval and rejection work.
-   [ ] Tests are executed and evidenced.
-   [ ] Changes can be reverted.

### Creative

-   [ ] Basic UI design can be created and exported.
-   [ ] Basic 2D art can be created and exported.
-   [ ] Basic 3D model can be created, saved and exported.
-   [ ] Godot and Roblox workflows accurately reflect their limitations.

### Extensibility

-   [ ] Plugin manifest and API are documented.
-   [ ] Plugin permissions can be granted and revoked.
-   [ ] Incompatible plugins are rejected.

### Reliability

-   [ ] Low-storage and low-memory conditions are handled.
-   [ ] Interrupted tasks recover safely.
-   [ ] No critical security issue remains.
-   [ ] Backup and restore are verified.
-   [ ] Release build and installation are reproducible.

------------------------------------------------------------------------

# 14. First action: read-only Termux audit

**Do not install, upgrade, delete, clean caches or edit configuration
yet.**

Open Termux and run the following script. It only reads device
information, package listings, directory existence, selected directory
sizes and Git status. It does not print environment variables,
credentials, API keys or configuration contents.

``` bash
echo "========== XYKEL TERMINAL AUDIT =========="
echo "Date: $(date)"
echo

echo "========== DEVICE =========="
echo "Model: $(getprop ro.product.model)"
echo "Android: $(getprop ro.build.version.release)"
echo "SDK: $(getprop ro.build.version.sdk)"
echo "CPU ABI: $(getprop ro.product.cpu.abi)"
echo "Architecture: $(uname -m)"
echo

echo "========== TERMUX =========="
echo "Home: $HOME"
echo "Prefix: $PREFIX"
termux-info 2>/dev/null | head -35
echo

echo "========== STORAGE =========="
df -h "$HOME"
df -h /storage/emulated/0 2>/dev/null
echo

echo "========== MEMORY =========="
grep -E 'MemTotal|MemAvailable|SwapTotal|SwapFree' /proc/meminfo
echo

echo "========== AVAILABLE TOOLS =========="
for tool in git gh node npm python python3 pip java javac \
go rustc cargo clang cmake make opencode claude \
gradle adb proot-distro; do
    if command -v "$tool" >/dev/null 2>&1; then
        printf "%-14s %s\n" "$tool" "$(command -v "$tool")"
    else
        printf "%-14s NOT FOUND\n" "$tool"
    fi
done
echo

echo "========== VERSIONS =========="
node --version 2>/dev/null
npm --version 2>/dev/null
python --version 2>/dev/null
java -version 2>&1 | head -2
git --version 2>/dev/null
opencode --version 2>/dev/null
echo

echo "========== IMPORTANT DIRECTORIES =========="
for dir in \
 "$HOME/projects" \
 "$HOME/projects/AshenAI" \
 "$HOME/projects/xykell-client" \
 "$HOME/.config/opencode" \
 "$HOME/.local/share/opencode" \
 "$HOME/.cache" \
 "$HOME/.npm" \
 "$HOME/.termux"; do
    if [ -d "$dir" ]; then
        echo "EXISTS: $dir"
    else
        echo "MISSING: $dir"
    fi
done
echo

echo "========== SELECTED STORAGE USAGE =========="
for dir in "$HOME/.npm" "$HOME/.cache" \
 "$HOME/.local/share/opencode" "$HOME/projects"; do
    [ -d "$dir" ] && du -sh "$dir" 2>/dev/null
done
echo

echo "========== PROJECT STATUS =========="
for dir in "$HOME/projects/AshenAI" \
 "$HOME/projects/xykell-client"; do
    if [ -d "$dir/.git" ]; then
        echo "--- $dir ---"
        GIT_OPTIONAL_LOCKS=0 git -C "$dir" status --short
        GIT_OPTIONAL_LOCKS=0 git -C "$dir" branch --show-current
        GIT_OPTIONAL_LOCKS=0 git -C "$dir" log -1 --oneline
    fi
done
echo

echo "========== PROOT DISTROS =========="
if command -v proot-distro >/dev/null 2>&1; then
    proot-distro list
else
    echo "proot-distro NOT FOUND"
fi
echo

echo "========== INSTALLED PACKAGES =========="
pkg list-installed 2>/dev/null | grep -Ei \
'^(git|nodejs|python|openjdk|clang|cmake|make|proot|proot-distro|openssh|gh|termux-api)/' \
| head -50
echo

echo "========== AUDIT COMPLETE =========="
```

After running it, review the output for any personal paths or
information you do not want to share before pasting it.

------------------------------------------------------------------------

# 15. Final recommendation and scope discipline

The strongest version of Xykel Terminal is not the one with the most
features on its first day. It is the one that reliably turns an idea
into a working project, protects the user's files, gives AI useful tools
and gradually grows into a creative workstation.

**Build order priority:**

1.  Safe local workspace and Termux bridge.
2.  Reliable terminal and code editor.
3.  Supervised AI agent loop.
4.  Git, preview and developer tools.
5.  UI/UX and art creation.
6.  Game-development integrations.
7.  Integrated 3D modeling.
8.  Plugin ecosystem.
9.  Advanced workstation polish and stable release.

Keep the first milestone small: one native app, one authorized project
workspace, one terminal session, one editor and one supervised AI task
that can make a reviewable change and run a test.

Everything else builds on that foundation.

**Current status:** Architecture and roadmap proposed. Environment audit
not yet run. No device changes or application implementation have been
performed.
