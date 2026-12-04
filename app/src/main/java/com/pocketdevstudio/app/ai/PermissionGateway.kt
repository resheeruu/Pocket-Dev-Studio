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
        Regex("""\|\s*(ba|z|da|k)?sh\b"""),                // curl|sh style pipes
        Regex("""\bgit\s+push\b.*(\s-f\b|--force)""", RegexOption.IGNORE_CASE),
        Regex("""\bchmod\s+-R\s+777\b"""),
        Regex("""\b(shutdown|reboot|halt|poweroff)\b"""),
        Regex("""\bkill\s+-9\s+1\b"""),
        Regex(""">\s*/(etc|system|vendor|boot|data)""", RegexOption.IGNORE_CASE),
        Regex("""\bcrontab\b\s+-r"""),
        Regex("""\bhistory\s+-c\b"""),
        Regex("""(^|[/\s"'`])\.ssh/"""),                   // private keys
        Regex("""\bid_(rsa|ed25519|ecdsa)\b"""),
        Regex("""(^|[/\s"'`])\.env(\.[\w-]+)?(\s|$|[/"'`])"""),
        Regex("""(^|[/\s"'`])\.git-credentials\b""")
    )

    /** Shell syntax that can chain commands, redirect output, or expand code. */
    private val shellSyntax = Regex("""[;&|<>`\n]|\$\(""")

    /** Flags that turn an otherwise read-only tool into a writer or executor. */
    private val unsafeArgs = mapOf(
        "find" to setOf("-exec", "-execdir", "-ok", "-delete", "-fprint", "-fprint0", "-fprintf", "-fls"),
        "sort" to setOf("-o", "--output"),
        "date" to setOf("-s", "--set"),
        "rg" to setOf("--pre", "--pre-glob", "--pre-glob-case-insensitive"),
        "git" to setOf("--output")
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

        // Chaining, redirection, substitution or a newline can hide a second
        // command from the checks above, so such input is never auto-run.
        if (shellSyntax.containsMatchIn(cmd)) return Verdict.APPROVE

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
        val tokens = cmd.split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        val first = tokens[0]
        val args = tokens.drop(1)

        // Flags that turn a read-only tool into a writer or executor.
        // `--output=x` counts the same as `--output x`.
        unsafeArgs[first]?.let { unsafe ->
            if (args.any { arg -> unsafe.any { arg == it || arg.startsWith("$it=") } }) return false
        }

        if (first in autoCommands) return true
        if (first == "git") {
            val sub = args.firstOrNull() ?: return false
            if (sub !in autoGitSubcommands) return false
            // `git branch` is only a read when every flag is a read flag;
            // -d/-D/-m/-M/-f/-c/-C rewrite refs and must be approved.
            if (sub == "branch") return args.drop(1).all { it in readOnlyBranchFlags }
            return true
        }
        // Bare `tool --version` style probes.
        if (args.size == 1 && args[0].startsWith("-")) return true
        return false
    }

    private val readOnlyBranchFlags = setOf(
        "-a", "--all", "-r", "--remotes", "-v", "-vv", "--verbose",
        "--list", "--show-current", "--contains", "--no-contains",
        "--merged", "--no-merged", "--points-at", "--format"
    )
}
