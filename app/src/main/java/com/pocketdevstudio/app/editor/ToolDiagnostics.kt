package com.pocketdevstudio.app.editor

/**
 * Parses real compiler/linter stdout into [Diagnostic] rows.
 *
 * Supported (verified against actual tool output formats):
 * - gcc/clang/ktlint: `path:12:5: error: message` (severity optional,
 *   column optional: `path:12: message`)
 * - eslint (stylish): ` 12:5  error  message  rule-name`
 *
 * Line/column are 1-based, as the tools emit them. Lines that do not
 * match are ignored — parser never throws on partial output.
 */
object ToolDiagnostics {

    enum class Severity { ERROR, WARNING, INFO }

    data class Diagnostic(
        val path: String,
        val line: Int,
        val column: Int,
        val message: String,
        val severity: Severity
    )

    private val GCC_STYLE = Regex(
        """^(?<path>\S.*?):(?<line>\d+)(?::(?<col>\d+))?:\s*(?:(?<sev>error|warning|warn|note|info)\s*:?\s*)?(?<msg>.+)$"""
    )
    private val ESLINT_STYLE = Regex(
        """^\s*(?<line>\d+):(?<col>\d+)\s+(?<sev>error|warning|info)\s+(?<msg>.+?)(?:\s{2,}.*)?$"""
    )

    fun parse(output: String, defaultPath: String = ""): List<Diagnostic> {
        val result = mutableListOf<Diagnostic>()
        for (raw in output.lineSequence()) {
            val line = raw.trimEnd('\r')
            if (line.isBlank()) continue

            val eslint = ESLINT_STYLE.matchEntire(line)
            if (eslint != null) {
                val lineNo = eslint.groups["line"]?.value?.toIntOrNull() ?: continue
                val colNo = eslint.groups["col"]?.value?.toIntOrNull() ?: 1
                val sevWord = eslint.groups["sev"]?.value ?: continue
                val message = eslint.groups["msg"]?.value?.trim().orEmpty()
                result.add(
                    Diagnostic(
                        path = defaultPath,
                        line = lineNo,
                        column = colNo,
                        message = message,
                        severity = severity(sevWord)
                    )
                )
                continue
            }

            val gcc = GCC_STYLE.matchEntire(line)
            if (gcc != null) {
                val lineNo = gcc.groups["line"]?.value?.toIntOrNull() ?: continue
                val colNo = gcc.groups["col"]?.value?.toIntOrNull() ?: 1
                val sevWord = gcc.groups["sev"]?.value
                result.add(
                    Diagnostic(
                        path = gcc.groups["path"]?.value ?: defaultPath,
                        line = lineNo,
                        column = colNo,
                        message = gcc.groups["msg"]?.value?.trim().orEmpty(),
                        // Tools with no severity word (ktlint, grep) report
                        // violations — surface them as errors.
                        severity = sevWord?.let { severity(it) } ?: Severity.ERROR
                    )
                )
            }
        }
        return result
    }

    private fun severity(word: String): Severity = when (word.lowercase()) {
        "error" -> Severity.ERROR
        "warning", "warn" -> Severity.WARNING
        else -> Severity.INFO
    }
}
