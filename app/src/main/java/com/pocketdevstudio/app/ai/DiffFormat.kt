package com.pocketdevstudio.app.ai

/**
 * Minimal unified-style diff for approval review (Phase 6, task 10).
 *
 * Common prefix/suffix are kept as context; the differing middle is
 * shown as -old/+new lines. Cheap (O(n) trim, no LCS) and honest —
 * large files fall back to a line-count summary instead of lying.
 */
object DiffFormat {

    const val MAX_DIFF_LINES = 200
    private const val CONTEXT = 3

    fun unified(path: String, oldText: String, newText: String): String {
        if (oldText == newText) return "@@ $path (no changes)"

        val oldLines = oldText.split('\n')
        val newLines = newText.split('\n')

        if (oldLines.size > MAX_DIFF_LINES || newLines.size > MAX_DIFF_LINES) {
            return "@@ $path (diff omitted: ${oldLines.size} lines -> ${newLines.size} lines, " +
                "limit $MAX_DIFF_LINES)"
        }

        var start = 0
        while (start < oldLines.size && start < newLines.size && oldLines[start] == newLines[start]) {
            start++
        }
        var endOld = oldLines.size - 1
        var endNew = newLines.size - 1
        while (endOld >= start && endNew >= start && oldLines[endOld] == newLines[endNew]) {
            endOld--
            endNew--
        }

        val ctxBefore = oldLines.subList(maxOf(0, start - CONTEXT), start)
        val ctxAfter = oldLines.subList(endOld + 1, minOf(oldLines.size, endOld + 1 + CONTEXT))

        return buildString {
            appendLine("@@ $path")
            ctxBefore.forEach { appendLine("  $it") }
            for (i in start..endOld) appendLine("- ${oldLines[i]}")
            for (i in start..endNew) appendLine("+ ${newLines[i]}")
            ctxAfter.forEach { appendLine("  $it") }
        }.trimEnd('\n')
    }
}
