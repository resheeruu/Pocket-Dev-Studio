# ADR 0003: Workspace file access (SAF for user folders)

**Status:** Accepted
**Date:** 2026-12-03

## Context

Roadmap Phase 2 requires picking a user folder, browsing it, and editing
files safely. Android restricts access to shared storage; raw
`java.io.File` paths cannot reach folders the app has no permission for.

## Decision

- **User-selected folders** go through the Storage Access Framework
  (`OpenDocumentTree`), stored as a tree URI on `ProjectEntity.path`,
  with `takePersistableUriPermission` called at pick time and again
  defensively when a store is created.
- **File operations** are behind one interface, `WorkspaceFileStore`,
  with two implementations:
  - `SafFileStore` — DocumentFile/ContentResolver over the tree URI.
    Writes back up to a hidden `.<name>.bak` sibling, stage into
    `.<name>.tmp`, then delete + rename (SAF has no atomic rename over
    an existing file).
  - `LocalFileStore` — java.io for internal-storage workspaces; all
    paths pass `PathValidator` (lexical root-boundary check), writes
    are temp-file + `ATOMIC_MOVE`, backups to `.<name>.bak`.
- Hidden dotfiles are excluded from listings so backups/tmp files never
  show in the browser.
- Revoked SAF grants degrade to empty/null results (fail open); the UI
  shows empty states instead of crashing.

## Consequences

- The app never reads outside an user-authorized tree; path-traversal
  defense only matters for `LocalFileStore` and is unit-tested.
- Symlink escapes inside a local workspace are not detected (lexical
  check only) — revisit if workspaces ever contain symlinks.
- SAF operations are not unit-tested (no Robolectric); they are covered
  by Phase 2 manual exit-criteria checks on device.
