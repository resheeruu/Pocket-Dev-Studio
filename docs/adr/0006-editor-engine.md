# ADR 0006: Code Studio editor engine

- **Status:** accepted (Phase 5)
- **Date:** 2026-12-02

## Context

Phase 5 needs a mobile code editor: tabs, syntax highlighting,
find/replace, autosave, undo/redo, project search, and a diagnostics
path. Options:

1. A heavyweight editor library (e.g. a CodeMirror/LeafView-style
   component) — rich features, but another native dependency to
   audit, weight, and align with our Compose UI.
2. Compose `BasicTextField` + pure-Kotlin engine — no new
   dependency, every behavior unit-tested on the JVM, full control
   over the mobile keyboard path.

## Decision

Option 2. The editor engine lives in `app/editor/` as pure Kotlin:

- `SyntaxHighlighter` — one alternation regex per language producing
  non-overlapping UTF-16 spans; hard cap at 150k chars (plain-text
  fallback) so highlighting can never freeze the UI.
- `FindReplace` — literal search with surrogate-safe offsets.
- `UndoStack` — snapshot undo/redo with 500ms typing-burst
  coalescing, capped at 100 steps.
- `ProjectSearch` — BFS walk capped at 500 files / 512KB per file /
  depth 10.
- `ToolDiagnostics` — parses real gcc/ktlint/eslint stdout into
  diagnostic rows; unknown lines are ignored, never thrown on.
- `EditorTabs` — open/close/select with an 8-tab cap; Serializable
  so `rememberSaveable` restores tabs after process death.
- `EditorAdapters` — `DiagnosticsSource` / `FormatterAdapter`
  seams; v1 ships `NoDiagnosticsSource` ("LSP: off") and an offline
  whitespace formatter.

The screen (`ui/studio/CodeStudioScreen`) embeds the existing SAF
explorer for browsing and owns per-path buffers with debounced
autosave (1s). Tabs + buffers are saveable; undo history is not.

## Consequences

- No new dependency; total Phase 5 surface is ~5 Kotlin files + 6
  test files.
- Highlighting is lexical (no AST): no semantic tokens, no
  go-to-definition. A future LSP integration plugs into
  `DiagnosticsSource` without UI changes.
- Find/replace does not scroll to the match yet; replace operates
  on the whole buffer through the undo stack.
