package com.pocketdevstudio.app.editor

/**
 * Adapter seams for Phase 5 tasks 7–9 (LSP, diagnostics, formatters).
 *
 * No LSP server ships in v1: [NoDiagnosticsSource] is the honest
 * default and the UI shows "LSP: off". [ToolDiagnostics.parse] already
 * understands real compiler/linter output, so a future source only has
 * to produce tool stdout — no UI changes.
 */
interface DiagnosticsSource {
    val name: String
    /** Synchronous by contract; implementations must be fast or cached. */
    fun compute(path: String, text: String): List<ToolDiagnostics.Diagnostic>
}

object NoDiagnosticsSource : DiagnosticsSource {
    override val name: String = "none"
    override fun compute(path: String, text: String): List<ToolDiagnostics.Diagnostic> = emptyList()
}

interface FormatterAdapter {
    val name: String
    fun format(path: String, text: String): String
}

/**
 * Offline formatter: normalizes line endings, strips trailing
 * whitespace, guarantees a final newline. Markdown is left untouched —
 * two trailing spaces are a hard line break there.
 */
object WhitespaceFormatter : FormatterAdapter {
    override val name: String = "whitespace"

    override fun format(path: String, text: String): String {
        if (path.substringAfterLast('.', "").lowercase() == "md") return text
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val body = normalized
            .lineSequence()
            .joinToString("\n") { it.trimEnd() }
            .trimEnd('\n')
        return if (body.isEmpty()) "" else "$body\n"
    }
}
