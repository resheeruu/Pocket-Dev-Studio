package com.pocketdevstudio.app.ai

/**
 * Supervised-execution policy (Phase 6, tasks 7 + 14).
 *
 * Every proposed command and file change is judged BEFORE anything
 * reaches a shell or the workspace:
 *  - AUTO     read-only, safe to run without a prompt;
 *  - APPROVE  consequential - user must explicitly approve;
 *  - BLOCK    destructive/unsupported - never executed, even if the
 *             user taps Approve (approveAll only sees non-BLOCK).
 */
enum class Verdict { AUTO, APPROVE, BLOCK }

object PermissionGateway {

    /** Commands allowed to run without approval (read-only). */
    private val autoCommands = setOf(
        "ls", "cat", "head", "tail", "grep", "rg", "find", "pwd",
        "echo", "which", "uname", "wc", "date", "ps", "df", "du",
        "file", "stat", "basename", "dirname", "sort", "uniq", "seq"
    )

    private val autoGitSubcommands = setOf("status", "diff", "log", "show", "branch")

    private val blockedPatterns = listOf(
        Regex("""\brm\s+-[a-zA-Z]*[rf]"""),                 // rm -r / rm -rf
        Regex("""\bsudo\b"""),                             // privilege escalation
        Regex("""\bmkfs\b"""),                             // filesystem wipe
        Regex("""\bdd\s+if=""", RegexOption.IGNORE_CASE),  // raw device write
        Regex(""":\(\)\s*\{"""),                          // fork bomb
        Regex("""\|\s*(ba|z|da)?sh\b"""),                  // curl|sh style pipes
        Regex("""\bwget\b[^|]*\|\s*sh\b"""),
        Regex("""\bgit\s+push\b.*\bforce\b""", RegexOption.IGNORE_CASE),
        Regex("""\bchmod\s+-R\s+777\b"""),
        Regex("""\b(shutdown|reboot|halt|poweroff)\b"""),
        Regex("""\bkill\s+-9\s+1\b"""),
        Regex(""">\s*/(etc|system|vendor|boot)""", RegexOption.IGNORE_CASE),
        Regex("""\bcrontab\b\s+-r"""),
        Regex("""\bhistory\s+-c\b""")
    )

    private val allowedPathKinds = setOf("CREATE", "MODIFY")

    fun judgeCommand(command: String): Verdict {
        val cmd = command.trim()
        if (cmd.isEmpty()) return Verdict.BLOCK
        if (blockedPatterns.any { it.containsMatchIn(cmd) }) return Verdict.BLOCK

        // Workspace-relative policy: no absolute system paths, no traversal.
        if (Regex("""(^|[\s"'`(])\.\./""").containsMatchIn(cmd)) return Verdict.BLOCK
        if (Regex("""(^|[\s"'`(])/(etc|system|vendor|boot|proc|sys)\b""").containsMatchIn(cmd)) {
            return Verdict.BLOCK
        }

        return if (isReadOnly(cmd)) Verdict.AUTO else Verdict.APPROVE
    }

    fun judgeFileChange(change: ProposedFileChange): Verdict {
        if (change.kind !in allowedPathKinds) return Verdict.BLOCK      // DELETE unsupported v1
        if (change.path.isBlank()) return Verdict.BLOCK
        if (change.path.startsWith("/") || change.path.startsWith("~")) return Verdict.BLOCK
        if (change.path.contains("..")) return Verdict.BLOCK
        if (change.path.contains('\\')) return Verdict.BLOCK
        if (change.kind == "MODIFY" && change.content.isEmpty()) return Verdict.BLOCK
        return Verdict.APPROVE
    }

    private fun isReadOnly(cmd: String): Boolean {
        val first = cmd.substringBefore(' ').substringBefore('\t')
        if (first in autoCommands) return true
        // `git status` / `git diff` ... but never `git push` / `git checkout`.
        if (first == "git") {
            val sub = cmd.substringAfter(' ', "").substringBefore(' ')
            return sub in autoGitSubcommands
        }
        // Bare `tool --version` style probes.
        val tokens = cmd.split(' ', '\t')
        if (tokens.size == 2 && tokens[1].startsWith("-")) return true
        return false
    }
}
