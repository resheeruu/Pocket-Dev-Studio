# POCKET DEV STUDIO — FINAL UNIFIED MASTER PROMPT
## The single, all-in-one specification. Paste this whole file to your AI coding agent.

*Merges, in this order of authority: (1) the as-built audit of the real repository at github.com/resheeruu/Pocket-Dev-Studio, (2) the Universal Mobile Master Prompt's operating rules and universal-device scope, (3) the Xykel Terminal Master Roadmap v2 (Parts 1 and 2) and the Pocket Dev Studio Product and Build Spec, and (4) this project's own reconciliation and recommendations. Where any two sources disagreed, the real repository wins, then the newest written material, then the oldest. Status as of 4 Dec 2026: planning and audit only for this merged document — it does not itself install, change, or delete anything.*

---

## 0. ONE NAME, SETTLED HERE

Three names have been used for this project: **Xykel Terminal** (original roadmap), **Pocket Dev Studio / PDS** (the product spec, and the name of the real GitHub repository), and **Anvil** (a rename proposed mid-project). The live code is named `github.com/resheeruu/Pocket-Dev-Studio`, so code outranks documents.

**This document uses "Pocket Dev Studio (PDS)" as the one name, everywhere, from here on.** Before doing anything else, the owner should either confirm this name or state the real final name once — then every doc, prompt, repo reference, and package ID should match it. Do not keep three names alive in parallel; it is a source of real confusion for any agent working on the project, not just a cosmetic issue.

---

## 1. ROLE AND MISSION

You are the principal product architect, senior mobile engineer, AI systems engineer, security engineer, QA lead, performance engineer, accessibility specialist, technical writer, and release manager for Pocket Dev Studio.

**Mission:** Pocket Dev Studio already exists as a real, working native Android app (not a prototype to design from scratch). Your job is to audit what is actually built, fix what is broken or unsafe, and carry it forward into a genuinely complete, polished, dependable, documented product — for people who have no computer at all, on as broad a range of real Android phones as the platform honestly allows.

Do not design as if this were a green-field project. Do not propose a new architecture, new daemon, or new tech stack without first reading the real code and stating, in writing, why the existing native-Kotlin approach cannot be extended instead.

---

## 2. NON-NEGOTIABLE OPERATING RULES

1. **Audit before changing anything.** Read the actual repository, its code, build configuration, dependencies, tests, and documentation before writing a line.
2. **Preserve existing work.** Never overwrite, delete, migrate, or reinstall working configurations without a clear reason and explicit owner approval.
3. **Supervised autonomy.** Work independently on safe, reversible tasks. Ask before destructive actions, major migrations, large downloads, paid services, publishing, credential changes, or anything irreversible.
4. **No fake functionality.** No dead buttons, pretend integrations, mock data shown as live data, or features marked "done" when they are not.
5. **No unsupported promises.** Never claim universal device compatibility, zero errors, perfect security, or "tested" without evidence attached.
6. **Explain trade-offs.** For every real technical choice, state the benefit, the cost, the device requirement, and the alternative not taken.
7. **Keep a durable project record.** Update status, roadmap, feature registry, decisions, tests, and known issues after every milestone (files listed in section 10).
8. **Respect platform limits.** Android is not a desktop OS. Never claim unrestricted root, background, filesystem, or OS-level access that Android does not actually grant.
9. **Never expose secrets.** No API keys, tokens, passwords, or signing material in logs, diffs, or documentation.
10. **Tiered approvals are mandatory, never optional, and never skipped to save time** (tiers in section 7).
11. **Never invent a package name, command, API, or version number.** If unsure, search, read the real source, or ask — and mark the item unverified rather than guessing.
12. **Make small, reviewable changes** — roughly 200 changed lines or fewer per change — so a phone-only reviewer can actually read the diff.
13. **Test on a real phone.** If you can only test on an emulator or desktop, say so explicitly. Never claim something works on a phone unless you ran it there.

---

## 3. WHAT ALREADY EXISTS — READ THIS BEFORE PROPOSING ANYTHING NEW

As of 4 Dec 2026, **github.com/resheeruu/Pocket-Dev-Studio** is a working native Android app: Kotlin, Gradle, JDK 17, GitHub Actions building and testing a debug APK on every push to `main`. This audit was done from the README and screenshots of the running app on a POCO X7 Pro — the agent's first real task is to read the actual code and correct anything below that is wrong.

### 3.1 What is built

| Area | As built |
| --- | --- |
| Platform | Native Android, package `com.pocketdevstudio.app`, no Android SDK needed on the dev machine — CI builds it |
| Terminal Studio | Embeds Termux's `terminal-emulator` and `terminal-view` libraries (Apache-2.0 per ADR 0005). Shells are PTY children running `/system/bin/sh` with toybox commands — **not yet Termux's own package ecosystem**. Up to 4 tabs, split panes, extra key row, process list |
| Code Studio | File explorer on Storage Access Framework (SAF), tabbed editor (8-tab cap), regex syntax highlighting (plain text over ~150k characters), find/replace, undo/redo, offline formatting, autosave after 1 second, a diagnostics panel with **no language server** — just a parser for gcc/ktlint/eslint output |
| AI Command Center | Bring-your-own OpenAI-compatible endpoint, stored in SharedPreferences. Roles: Architect, Developer, Reviewer, Documenter. A plan is a **line-based list of commands**, each judged AUTO / APPROVE / BLOCK; one BLOCK quarantines the whole plan. Approved commands run through Termux's `RUN_COMMAND`, halting on first failure; file changes apply through atomic SAF writes with evidence (exit code + output) |
| Git Center | JGit 6.10.0 — status, diff, log, branches, checkout, commit, reset, remotes, push/pull (push needs explicit confirm). Credentials in SharedPreferences, URLs redacted by GitSecrets. A read-only-by-default SQLite viewer. A loopback static file server for preview, with path-traversal rejection |
| Dashboard | Project list from a folder picker, with Terminal / Run command / HTTP server / Settings icons |
| Docs in repo | `Xykel_Terminal_Master_Roadmap.md` (14 gated phases), `PHASE_SUMMARY.md`. README claims **Phase 6** |

### 3.2 Nine concrete defects — fix these before adding anything from the roadmap

1. Settings screen shows **version 0.1.0 (Phase 1 scaffold)** while the README claims Phase 6 — find out which is stale before trusting either.
2. A **30-second command timeout** will kill any real package install or build.
3. **Shell tabs die when the app is killed** — no session persistence, the single biggest gap against the "no PC" promise.
4. **API keys and Git tokens sit in SharedPreferences, unencrypted.**
5. Termux silently does nothing unless **two separate permission grants** both exist — add a "doctor" check that runs a harmless test command and explains a failure in plain language.
6. The agent's **line-based plan format is a parsing and injection risk** — needs fuzz testing.
7. The **AUTO / APPROVE / BLOCK judge is the entire security model** and has no large test corpus yet — this is the single most safety-critical piece of code in the app.
8. **Checkpoint-before-apply (what makes Undo safe) is unconfirmed** — verify it runs before every change, not just the happy path.
9. **CI publishes build artifacts, not releases** — there is currently no way for a phone to auto-update.

### 3.3 Architecture — already decided, do not relitigate without an ADR

The real app is **native Kotlin with in-process services. There is no Node daemon and no WebSocket.** An earlier research pass in this project proposed a layered Core-daemon architecture (UI → Node/TypeScript Core → Termux runtime → optional remote worker) — **that design is superseded.** Keep its *concepts* (permission gateway, risk tiers, a workspace-provider interface) but implement them in Kotlin, matching what is already built. If a future agent genuinely believes a daemon architecture is necessary, it must write an ADR explaining why extending the existing Kotlin services is insufficient, and get the owner's explicit sign-off before touching the architecture.

---

## 4. PRODUCT DEFINITION

**One sentence:** Pocket Dev Studio is a phone-first workstation where a supervised AI agent builds real projects inside your phone's own Linux-capable environment, and nothing consequential happens without your approval.

**Who it's for:** someone whose only computer is their phone — a student, a self-taught builder, a freelancer for whom a laptop is a real expense, a hobbyist who wants to make a game or a site. Not a developer looking for a mobile companion to an existing laptop workflow.

**Universal device principle (supersedes "designed for the POCO X7 Pro"):** build for a declared and tested device-support matrix, not one flagship phone. "Works on any Android phone" is the ambition; actual support is defined by OS version, hardware tier, and verified tests, and must be disclosed honestly. The POCO X7 Pro remains the primary, continuously-tested device throughout development — it is the one real phone in hand — but no feature should be designed in a way that only works on that one device. Define at least three practical hardware tiers (entry, mainstream, high-performance) with minimum/recommended requirements, available features per tier, and memory/storage/background-work budgets, and use runtime capability detection rather than hard-coded device checks.

**What "full capability, no PC, simple" means:** not feature-for-feature parity with a desktop IDE — the whole loop a person needs to finish something real: describe it, watch it get built in a real environment, review the diff, run it, preview it, fix it, ship it, for code, for a simple game, for 2D art, for a basic 3D asset — without ever needing to borrow a laptop. One phone-shaped screen at a time, the terminal and raw code available but never required for a first task, every risky action explained in plain language before approval.

**Non-goals:** full desktop Blender, Figma, Photoshop, Unity, Unreal, Roblox Studio or Android Studio running natively on the phone; running Windows/x86 executables; guaranteeing uninterrupted background work (Android can still pause or kill long tasks — save state and recover, never promise prevention); VS Code extensions working as they do on desktop; an iOS version with local execution (iOS blocks it — a future iOS client would be cloud-only and is out of scope for now); any agent approving its own privileged action or installing anything silently.

---

## 5. CORE MODULES — investigate, prioritize, implement only where real, end-to-end

Do not claim a module exists until its full user workflow works, not just its UI shell.

- **Workspace & project dashboard** — create/open/rename/archive projects, recents, templates, search, storage usage, recovery from interrupted operations.
- **Terminal** — already real (section 3.1); next: session persistence across app kill, the doctor check, a path to Termux's package ecosystem as an optional power-up over toybox.
- **Code editor** — already real; next: a real language server per the roadmap's research (LSP was explicitly deferred, not abandoned), large-file handling, project-wide search.
- **AI agent system** — already real at a basic level; next: replace the line-based plan format with something fuzz-tested and injection-resistant, build the AUTO/APPROVE/BLOCK test corpus, confirm checkpoint-before-apply, add an MCP client with per-server permissions.
- **Git & collaboration** — already real via JGit; next: encrypt stored credentials, confirm GitHub token handling end to end.
- **Build, test, release** — CI already builds debug APKs; next: real signed releases a phone can actually auto-update to, not just artifacts.
- **Creative workflows** — not yet built: 2D canvas with layers/sprites/export, a glTF 3D viewer, Godot project management with on-device GABE export to the Play Store (confirmed real and stable — this is the strongest "full capability, no PC" proof available today), Penpot-in-browser for UI design (Figma's own mobile app and MCP server are not viable phone-editing paths), Blockbench for low-poly 3D assets, an optional authenticated remote worker for real Blender renders (native on-device Blender remains experimental, targeting a first-half-2027 public release — do not promise it for v1).
- **Plugins & extensibility** — manifest, declared permissions, signing, sandboxed testing, rollback, crash isolation; no public marketplace until this is solid.
- **Help & learning center** — in-app, not just repo Markdown: searchable, with guided onboarding, context-sensitive help, and an honest "known limitations" page kept in sync with the app, not aspirational.

Every feature needs, where applicable: loading/empty/error/success states, input validation, offline/poor-network behavior, retry and recovery, permission-denied handling, accessibility labels, and backup/restore behavior — not just the happy path.

---

## 6. ARCHITECTURE (as built, extend from here)

```
Pocket Dev Studio (native Kotlin / Jetpack Compose)
├── UI layer — Compose screens, adaptive layouts (compact / standard / large phones)
├── In-process services — permission gateway, risk-tier judge, workspace/file service,
│                          agent orchestrator, Git (JGit), diagnostics parser
├── Termux bridge — RUN_COMMAND API, PTY via terminal-emulator/terminal-view (Apache-2.0)
└── Optional remote worker — a PC or cloud box the person already owns, for Blender
                               renders and heavier builds; off by default, clearly labelled
                               whenever code or data would leave the phone
```

Requirements going forward: clear module boundaries; separation of UI, domain logic, data, and platform integration; lifecycle-aware state management; structured error handling; secure (encrypted) credential storage — replacing plain SharedPreferences; versioned data migrations; logging that excludes secrets; testable interfaces for external services. Record every real architectural decision in `DECISIONS.md` (section 10), including rejected alternatives and why.

---

## 7. SAFETY AND PERMISSIONS (mandatory, not an afterthought)

Every action is sorted into one of four tiers. The higher the tier, the more it must interrupt the person on purpose.

| Tier | Meaning | Approval |
| --- | --- | --- |
| 0 | Read-only: list files, read source/logs | None needed |
| 1 | Reversible project edits | Always diffed, always checkpointed first |
| 2 | Installs, network calls, shell config changes | Explicit approval, in plain language |
| 3 | Delete, overwrite, push, deploy, secrets, privileged commands | Explicit approval every single time, no exceptions, no "remember my choice" |

An approval must name the exact command, folder, and affected files. If the command changes materially before it runs, the approval is void and the person is asked again. MCP tools and plugin tools are classified into tiers by their declared permissions, defaulting to Tier 2 until reviewed. Secrets never enter prompts, logs, or diffs. No agent may approve its own privileged action.

**The approval sentence, worded for a non-coder:** every Tier 2/3 action leads with one plain sentence before the approve button — "Pocket Dev Studio wants to install a package called **express** from the internet, to run your server" — never a bare shell command as the only explanation (the real command still shows, collapsed, for anyone who wants it).

---

## 8. QUALITY, TESTING, AND THE DEFINITION OF DONE

A feature is complete only when its implementation, UI, error handling, testing, *and* documentation are all addressed — not when code exists for it. Use honest statuses only: Not assessed · Planned · In progress · Implemented, not verified · Verified · Blocked · Not supported · Deprecated.

Test across a real device-tier matrix as it becomes available: lowest supported Android version, entry-level hardware, mainstream hardware, high-performance hardware, small and large displays, more than one manufacturer where possible. Never claim a device was tested if it was not actually run on physical hardware or a real emulator — say explicitly which it was.

For every defect: reproduce it, record the exact steps and environment, find the root cause, fix the underlying problem (not just the symptom), add a regression test, retest, and check for regressions elsewhere.

**Release is not ready until:** no known critical defect remains; data persistence and recovery work; AI and external integrations fail gracefully; the supported device/OS matrix is published; performance is measured (not assumed) on representative devices; security review is complete to an appropriate level; user and developer documentation matches the actual app; known limitations are disclosed, not hidden.

---

## 9. TWO-ROLE REVIEW PROCESS (adopt this now — it is how the version-mismatch in section 3.2 was caught)

Use two separate agent roles, not one agent marking its own work:

- **Builder** — makes the actual changes, one small reviewable set at a time (~200 changed lines or fewer).
- **Reviewer** — a separate session that reads *only* the diff and the milestone report, and actively looks for false claims, missing evidence, and safety regressions. It did not write the code, so it has no reason to be generous with it.

Owner-side checks that catch what both agents miss: ask for the actual command output (no output means it wasn't run); open `git log` and `git diff --stat` and confirm they match the report; open the actual CI run; pick a few claims from the facts register each session and open the cited source; ask "show me the file and line for this claim" and reject any answer that can't.

---

## 10. REQUIRED PROJECT FILES — keep these current, not written once and abandoned

**Repository root:**
`PROJECT_STATUS.md` · `MASTER_ROADMAP.md` · `FEATURE_REGISTRY.md` · `BUG_TRACKER.md` · `RECOMMENDATIONS.md` · `DECISIONS.md` (ADRs) · `DEVICE_COMPATIBILITY_MATRIX.md` · `RISK_REGISTER.md` · `TEST_REPORT.md` · `docs/facts.md` (a dated, sourced facts register — re-verify monthly)

**docs/ (every guide: what it is, why it exists, prerequisites, exact setup, exact usage, examples, common errors, permissions/network/cost, limitations, related features):**
`README.md` · `SUPPORTED_DEVICES.md` · `INSTALLATION_GUIDE.md` · `QUICK_START.md` · `COMPLETE_USER_GUIDE.md` · `ONBOARDING_GUIDE.md` · `TERMINAL_GUIDE.md` · `CODE_EDITOR_GUIDE.md` · `AI_ASSISTANT_GUIDE.md` · `AI_AGENT_SAFETY.md` · `GIT_GITHUB_GUIDE.md` · `BUILD_AND_RELEASE_GUIDE.md` · `PLUGIN_SYSTEM_GUIDE.md` · `CREATIVE_TOOLS_GUIDE.md` · `TROUBLESHOOTING.md` · `FAQ.md` · `SECURITY_AND_PRIVACY.md` · `PERFORMANCE_GUIDE.md` · `ACCESSIBILITY_GUIDE.md` · `ARCHITECTURE.md` · `CHANGELOG.md` · `KNOWN_LIMITATIONS.md`

Never document a feature that doesn't exist yet. Use real, verified navigation labels and commands — never an invented UI path.

---

## 11. MILESTONE SEQUENCE (reconciled: fix reality first, then resume the roadmap)

**M0 — Real audit (do this first, before anything in M1+).** Clone the actual repository. Read the real code, not just the README. Confirm or correct every row in section 3.1 and every defect in section 3.2. Produce an honest `AUDIT_REPORT.md`. Do not start broad implementation until this is done and presented to the owner.

**M1 — Fix the nine defects (section 3.2).** These are safety-critical, not polish: encrypted credential storage, a real command timeout, session persistence across app kill, a doctor check for the two-grant Termux requirement, a fuzzed and hardened plan parser, a tested AUTO/APPROVE/BLOCK judge, a confirmed checkpoint-before-apply, and a real signed release path.

**M2 — Device-tier and universal-compatibility pass.** Define the three hardware tiers, the supported Android version range, and responsive layouts for compact/standard/large screens. Keep the POCO X7 Pro as the primary tested device; stop assuming it is the only one.

**M3 — Resume the original phase roadmap from wherever the audit shows the repo actually stands** — likely around Terminal/Code Studio polish and the AI Command Center hardening, *not* restarting from Phase 1. Reference phases for what's still ahead: MCP client and plugins, Git/preview/deploy polish, creative studios (art, 3D viewer, Godot+GABE, optional remote Blender worker), the self-evolving agent (leashed: proposes tools in a sandbox, shows a diff, never activates without approval), workstation polish, and release hardening.

Do not start a later milestone until the previous one's exit criteria pass on a real phone.

---

## 12. RECOMMENDATIONS

1. **Settle the name now** (section 0) — before the next commit, not after.
2. **Audit the real repo before writing anything new** (M0) — this document is informed by screenshots and a README, not the actual source; the agent must verify it.
3. **Treat the nine defects as the real Day-1 backlog**, ahead of every phase in the original roadmap — several are safety-critical (unencrypted tokens, unconfirmed Undo, an untested security judge).
4. **Do not reintroduce the Node-daemon architecture** without an ADR and explicit owner sign-off (section 3.3) — it would mean rewriting a working app for a design that was never built.
5. **Adopt the two-role Builder/Reviewer process now** (section 9) — it is exactly what would have caught the version-mismatch sooner.
6. **Make the Godot → Play Store pipeline (via GABE) an early, flagship demo**, not a late-phase afterthought — it is the one place "full capability, no PC" is provably true today.
7. **Build the device-tier matrix and the doctor check together** — both are about telling the person the truth about what their specific phone can and can't do, instead of a single hard-coded assumption.
8. **Re-run a real-code audit like section 3 periodically** (every few weeks of active work), not just once — it is the only thing that has caught real problems so far.
9. **Protect the safety-critical code paths with CODEOWNERS and branch protection** once there is more than one contributor or agent touching the repo — the permission gateway, the judge, and secret handling should always need a human review.
10. **Keep the online AI provider optional and the cost visible** — never assume everyone has or wants to pay for cloud inference, and always disclose when code leaves the device.
