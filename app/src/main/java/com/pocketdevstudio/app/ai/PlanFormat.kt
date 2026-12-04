package com.pocketdevstudio.app.ai

/**
 * Line-based plan wire format (Phase 6, tasks 8-9).
 *
 * Deliberately NOT JSON: parsing stays a prefix scan that is trivially
 * unit-testable on the JVM (no org.json in unit tests) and robust to
 * prose around the markers. The same grammar is dictated to the model
 * by [AgentRoles.PLAN_FORMAT].
 *
 *   SUMMARY: <one line>
 *   COMMAND: <shell line> :: <reason>
 *   FILE: <workspace/relative/path> :: CREATE|MODIFY
 *   BEGIN_CONTENT <same path>
 *   ...raw file content...
 *   END_CONTENT
 *
 * Hardening: input, command count, file count and per-file content are
 * bounded; NUL bytes are rejected; malformed or ambiguous constructs are
 * reported through [AiPlan.problems] instead of being silently dropped.
 * A plan with problems is not executable (see TaskSession.submit).
 *
 * Protocol limitation: file content must not contain a line that is only
 * `END_CONTENT`, because that line always closes the block. Editing files
 * that contain this exact marker line is out of scope for v1.
 */
data class ProposedCommand(val command: String, val reason: String)

data class ProposedFileChange(
    val path: String,
    /** CREATE | MODIFY (DELETE is parsed but rejected by the gateway). */
    val kind: String,
    /** Full new file text; empty when absent. */
    val content: String
)

data class AiPlan(
    val summary: String,
    val commands: List<ProposedCommand>,
    val fileChanges: List<ProposedFileChange>,
    /** Structural problems found while parsing; non-empty means do not run. */
    val problems: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = commands.isEmpty() && fileChanges.isEmpty()
}

object PlanFormat {

    const val MAX_INPUT_CHARS = 200_000
    const val MAX_COMMANDS = 100
    const val MAX_FILES = 50
    const val MAX_CONTENT_CHARS = 100_000

    fun parse(modelText: String): AiPlan {
        val problems = mutableListOf<String>()

        var text = modelText
        if (text.contains('\u0000')) {
            problems += "Plan contains NUL bytes"
            text = text.replace("\u0000", "")
        }
        if (text.length > MAX_INPUT_CHARS) {
            problems += "Plan exceeds $MAX_INPUT_CHARS characters"
            text = text.take(MAX_INPUT_CHARS)
        }

        var summary = ""
        val commands = mutableListOf<ProposedCommand>()
        val changes = mutableListOf<ProposedFileChange>()
        val changeIndex = mutableMapOf<String, Int>()

        var contentBuf: StringBuilder? = null
        var collectingIndex = -1

        fun finishContent() {
            val buf = contentBuf ?: return
            if (collectingIndex in changes.indices) {
                changes[collectingIndex] = changes[collectingIndex]
                    .copy(content = buf.toString().trimEnd('\n'))
            }
            contentBuf = null
            collectingIndex = -1
        }

        for (raw in text.lineSequence()) {
            val line = raw.removeSuffix("\r")

            val buf = contentBuf
            if (buf != null) {
                if (line.trim() == "END_CONTENT") {
                    finishContent()
                } else {
                    if (line.trimStart().startsWith("BEGIN_CONTENT")) {
                        problems += "Nested BEGIN_CONTENT inside file content"
                    }
                    buf.append(line).append('\n')
                    if (buf.length > MAX_CONTENT_CHARS) {
                        problems += "File content exceeds $MAX_CONTENT_CHARS characters"
                        finishContent()
                    }
                }
                continue
            }

            when {
                line.startsWith("SUMMARY:") && summary.isEmpty() ->
                    summary = line.removePrefix("SUMMARY:").trim()

                line.startsWith("COMMAND:") -> {
                    val payload = line.removePrefix("COMMAND:").trim()
                    val reason = payload.substringAfter(" :: ", "").trim()
                    val cmd = if (reason.isEmpty()) payload else payload.substringBefore(" :: ").trim()
                    when {
                        cmd.isEmpty() || cmd.startsWith("::") -> problems += "Blank COMMAND line"
                        commands.size >= MAX_COMMANDS ->
                            problems += "Plan exceeds $MAX_COMMANDS commands"
                        else -> commands += ProposedCommand(cmd, reason)
                    }
                }

                line.startsWith("FILE:") -> {
                    val payload = line.removePrefix("FILE:").trim()
                    val path = payload.substringBefore(" :: ").trim()
                    val kind = payload.substringAfter(" :: ", "").trim().uppercase()
                    when {
                        path.isEmpty() -> problems += "FILE line with blank path"
                        kind !in setOf("CREATE", "MODIFY", "DELETE") ->
                            problems += "Unknown file kind '$kind' for $path"
                        changes.size >= MAX_FILES ->
                            problems += "Plan exceeds $MAX_FILES file changes"
                        changeIndex.containsKey(path) ->
                            problems += "Duplicate FILE entry for $path"
                        else -> {
                            changeIndex[path] = changes.size
                            changes += ProposedFileChange(path, kind, "")
                        }
                    }
                }

                line.startsWith("BEGIN_CONTENT") -> {
                    val path = line.removePrefix("BEGIN_CONTENT").trim()
                    val idx = changeIndex[path]
                    when {
                        path.isEmpty() -> problems += "BEGIN_CONTENT without a path"
                        idx == null -> problems += "BEGIN_CONTENT for undeclared file $path"
                        changes[idx].content.isNotEmpty() ->
                            problems += "Repeated content block for $path"
                        else -> {
                            collectingIndex = idx
                            contentBuf = StringBuilder()
                        }
                    }
                }
            }
        }

        // Unterminated block: keep what was gathered, but flag the plan so
        // it cannot execute on a guess about where the file ends.
        if (contentBuf != null) {
            problems += "Unterminated file content block"
            finishContent()
        }

        if (summary.isEmpty()) {
            summary = modelText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }
        return AiPlan(summary, commands, changes, problems)
    }
}
