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
    val fileChanges: List<ProposedFileChange>
) {
    val isEmpty: Boolean get() = commands.isEmpty() && fileChanges.isEmpty()
}

object PlanFormat {

    fun parse(modelText: String): AiPlan {
        var summary = ""
        val commands = mutableListOf<ProposedCommand>()
        val changes = mutableListOf<ProposedFileChange>()

        var collecting: ProposedFileChange? = null
        var contentBuf: StringBuilder? = null
        val contentOrder = mutableListOf<ProposedFileChange>()

        for (raw in modelText.lineSequence()) {
            val line = raw.removeSuffix("\r")
            if (contentBuf != null) {
                if (line.trim() == "END_CONTENT") {
                    val idx = contentOrder.indexOfLast { it === collecting }
                    if (idx != -1) {
                        val done = collecting!!.copy(content = contentBuf.toString().trimEnd('\n'))
                        contentOrder[idx] = done
                        changes[changes.indexOfFirst { it.path == done.path && it.content.isEmpty() }] = done
                    }
                    contentBuf = null
                    collecting = null
                } else {
                    contentBuf.append(line).append('\n')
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
                    if (cmd.isNotEmpty()) commands += ProposedCommand(cmd, reason)
                }

                line.startsWith("FILE:") -> {
                    val payload = line.removePrefix("FILE:").trim()
                    val path = payload.substringBefore(" :: ").trim()
                    val kind = payload.substringAfter(" :: ", "").trim().uppercase()
                    if (path.isNotEmpty() && kind in setOf("CREATE", "MODIFY", "DELETE")) {
                        val change = ProposedFileChange(path, kind, "")
                        changes += change
                        contentOrder += change
                    }
                }

                line.startsWith("BEGIN_CONTENT") -> {
                    val path = line.removePrefix("BEGIN_CONTENT").trim()
                    val target = changes.lastOrNull { it.path == path && it.content.isEmpty() }
                    if (target != null) {
                        collecting = target
                        contentBuf = StringBuilder()
                    }
                }
            }
        }

        // Unclosed BEGIN_CONTENT: keep whatever content was gathered.
        if (contentBuf != null && collecting != null) {
            val done = collecting.copy(content = contentBuf.toString().trimEnd('\n'))
            val idx = changes.indexOfFirst { it.path == done.path && it.content.isEmpty() }
            if (idx != -1) changes[idx] = done
        }

        if (summary.isEmpty()) {
            summary = modelText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }
        return AiPlan(summary, commands, changes)
    }
}
