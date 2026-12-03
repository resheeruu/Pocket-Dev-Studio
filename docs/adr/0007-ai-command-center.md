# ADR 0007: AI Command Center

- **Status:** accepted (Phase 6)
- **Date:** 2026-12-03

## Context

Phase 6 needs a supervised coding-agent loop: natural language in,
reviewed plan, explicit approval, executed commands, real evidence.
Options:

1. Ship a hosted agent backend — no local control over the approval
   boundary, requires our own server.
2. Bring-your-own OpenAI-compatible endpoint with a local state
   machine that owns judging, approval, execution, and evidence.

## Decision

Option 2, zero new dependencies.

- `ChatProvider` seam; `OpenAiCompatProvider` implements it with
   `HttpURLConnection` + platform `org.json` (request-body and reply
   parsing are pure, unit-tested functions).
- Line-based plan wire format (`SUMMARY:` / `COMMAND: … :: reason` /
   `FILE: … :: CREATE|MODIFY` + `BEGIN_CONTENT`/`END_CONTENT`) parsed
   by `PlanFormat` — one grammar, two implementations (model prompt
   in `AgentRoles.PLAN_FORMAT`, parser in `PlanFormat`).
- `TaskSession` is the state machine: IDLE → PLANNING →
  AWAITING_APPROVAL → EXECUTING → DONE/ERROR, plus BLOCKED and
  REJECTED. `submit()` judges every item through `PermissionGateway`
  BEFORE the UI can show Approve; one BLOCK quarantines the whole
  plan. Limits: 8 commands/plan, 200k cumulative tokens, 30s per
  command, cooperative cancel.
- `CommandRunner` (Termux RUN_COMMAND via `TermuxCommandRunner`) and
  `FileChangeApplier` (SAF `writeAtomic` via `SafFileChangeApplier`)
  are the only two effect seams; evidence rows come from real
  outcomes only.
- API key stored in SharedPreferences (never committed, never
  logged); config edits apply on the next submit without losing
  usage/evidence.

## Consequences

- Works against any OpenAI-compatible endpoint (OpenAI, local
  llama.cpp/Ollama with a compatible router, etc.) — user supplies
  base URL + key + model.
- No streaming, no tool-calling API: one plan per submit, parsed
  from plain text. Multi-step follow-ups are new submits.
- Approval is per-plan, not per-command; BLOCK is absolute (not
  overridable by Approve).
- Diff preview is prefix/suffix-based (no LCS); files >200 lines
  show a line-count summary instead of a diff.
