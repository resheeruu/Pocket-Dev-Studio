# ADR 0008: Git Developer Center

- **Status:** accepted (Phase 7)
- **Date:** 2026-12-03

## Context

Phase 7 scope: bring git hosting operations into the Pocket Dev
Studio surface — workspace git (status/diff/log/branches/commit/reset),
remote management (add/remove/push/pull), GitHub API access via stored
token, local SQLite preview, loopback static server.

JGit is the Android-friendly git engine. Constraints: minSdk 26,
zero new native dependencies preferred, JVM-unit-testable seams.

## Decision

Use JGit `org.eclipse.jgit:6.10.0.202406032230-r` in-process.

- `GitService` wraps JGit: init/open, status, diff, log, branches,
  createBranch, checkout, stageAll, unstageAll, commit, reset
  (`ResetCommand.ResetType.MIXED`), remotes (`remoteList`, `remoteAdd`
  via `setUri(URIish)`, `remoteRemove` via `setRemoteName`).
- GitHub check: `ApiClient` GET `https://api.github.com/user` with
  stored token header, parse `login` field for display.
- DB viewer: `DbService` (SQLite via Android `SQLiteDatabase`),
  `SqlGuard` for read/write gate (SELECT-family only for reads,
  INSERT/UPDATE/DELETE/CREATE/DROP/ALTER only for writes, one
  statement per execution, identifier-validated table names).
- Local static server: `StaticServer` on loopback HTTP for serving
  workspace files (path traversal rejected).

## Consequences

- JGit API surface used is JVM-only subset — no Android-specific
  git storage needed; workspace repos live on SAF-visible paths via
  `TreePaths` mapping.
- Push requires explicit UI approval (confirm dialog) with stored
  credentials; credentials never logged, redacted via `GitSecrets`.
- DB writes remain gated behind UI confirm dialog and SqlGuard;
  read path is strictly read-only.
- Next: Phase 8 (GitHub PR automation via JGit transport) builds on
  this seam.
