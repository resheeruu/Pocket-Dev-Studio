package com.pocketdevstudio.app.editor

/**
 * Regex-based syntax highlighter producing plain offset spans.
 *
 * Spans are UTF-16 indices, matching Compose AnnotatedString offsets,
 * so the UI applies them directly. One alternation regex per language =
 * single pass, spans never overlap. Pure JVM — unit-testable.
 */
object SyntaxHighlighter {

    /** Freeze guard: above this size the editor renders plain text. */
    const val MAX_HIGHLIGHT_CHARS = 150_000

    enum class TokenKind { COMMENT, STRING, KEYWORD, NUMBER, FUNCTION, ANNOTATION, TAG }

    data class TokenSpan(val start: Int, val end: Int, val kind: TokenKind)

    private val LANGUAGE_BY_EXT = mapOf(
        "kt" to "kotlin", "kts" to "kotlin",
        "java" to "java",
        "js" to "javascript", "mjs" to "javascript", "cjs" to "javascript", "jsx" to "javascript",
        "ts" to "typescript", "tsx" to "typescript",
        "py" to "python",
        "json" to "json",
        "xml" to "xml", "svg" to "xml", "html" to "xml", "htm" to "xml",
        "sh" to "shell", "bash" to "shell", "zsh" to "shell",
        "css" to "css",
        "md" to "markdown"
    )

    private val PATTERNS: Map<String, Regex> = buildPatterns()

    fun languageFor(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase()
        return LANGUAGE_BY_EXT[ext] ?: "generic"
    }

    /** Empty list for oversized input (freeze guard) or unknown language. */
    fun highlight(text: String, language: String): List<TokenSpan> {
        if (text.isEmpty() || text.length > MAX_HIGHLIGHT_CHARS) return emptyList()
        val regex = PATTERNS[language] ?: return emptyList()
        return regex.findAll(text).mapNotNull { match ->
            val kind = kindOf(match) ?: return@mapNotNull null
            TokenSpan(match.range.first, match.range.last + 1, kind)
        }.sortedBy { it.start }.toList()
    }

    /** The single named group that matched, mapped to a kind. */
    private fun kindOf(match: MatchResult): TokenKind? {
        for ((name, kind) in GROUP_KINDS) {
            // Java Matcher.group(name) throws IAE when the pattern lacks the
            // group (css has no "keyword"); a missing group can't have matched.
            val group = try {
                match.groups[name]
            } catch (e: IllegalArgumentException) {
                continue
            }
            if (group != null) return kind
        }
        return null
    }

    private val GROUP_KINDS = listOf(
        "comment" to TokenKind.COMMENT,
        "string" to TokenKind.STRING,
        "keyword" to TokenKind.KEYWORD,
        "number" to TokenKind.NUMBER,
        "function" to TokenKind.FUNCTION,
        "annotation" to TokenKind.ANNOTATION,
        "tag" to TokenKind.TAG
    )

    private fun buildPatterns(): Map<String, Regex> {
        val bothComments = """(?<comment>//[^\n]*|/\*[\s\S]*?\*/)"""
        val hashComment = """(?<comment>#[^\n]*)"""
        val plainString = """(?<string>"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')"""
        // Triple-quoted + plain in ONE group: java.util.regex rejects
        // duplicate group names across alternatives.
        val tripleQuote = "\"\"\""
        val multiLineString =
            """(?<string>${tripleQuote}[\s\S]*?${tripleQuote}|'''[\s\S]*?'''|"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')"""
        val backtickString = """(?<string>`[^`\n]*`|"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')"""
        val number = """(?<number>\b\d[\d_]*(?:\.\d+)?(?:[eE][+-]?\d+)?[fLdD]?\b)"""
        val function = """(?<function>\b[A-Za-z_]\w*(?=\())"""
        val annotation = """(?<annotation>@[A-Za-z_]\w*)"""

        fun lang(vararg parts: String): Regex = parts.joinToString("|").toRegex()
        fun word(vararg words: String) = """(?<keyword>\b(?:${words.joinToString("|")})\b)"""

        val kotlinKeywords = word(
            "fun", "val", "var", "class", "object", "interface", "package", "import",
            "if", "else", "when", "for", "while", "return", "override", "private",
            "public", "internal", "protected", "suspend", "data", "sealed", "enum",
            "companion", "init", "try", "catch", "finally", "throw", "this", "super",
            "null", "true", "false", "is", "in", "as", "by", "lazy", "lateinit",
            "vararg", "const", "operator", "inline", "open", "abstract", "final"
        )
        val javaKeywords = word(
            "class", "interface", "package", "import", "public", "private", "protected",
            "static", "final", "abstract", "extends", "implements", "new", "return",
            "if", "else", "for", "while", "do", "switch", "case", "default", "break",
            "continue", "try", "catch", "finally", "throw", "throws", "this", "super",
            "null", "true", "false", "void", "boolean", "int", "long", "double",
            "float", "char", "byte", "short", "instanceof", "record", "var"
        )
        val jsKeywords = word(
            "const", "let", "var", "function", "return", "if", "else", "for", "while",
            "class", "extends", "new", "import", "export", "from", "default", "async",
            "await", "try", "catch", "finally", "throw", "switch", "case", "break",
            "continue", "typeof", "instanceof", "interface", "type", "enum", "implements",
            "public", "private", "protected", "static", "get", "set", "yield", "do",
            "delete", "void", "in", "of", "this", "true", "false", "null", "undefined"
        )
        val pyKeywords = word(
            "def", "class", "import", "from", "as", "if", "elif", "else", "for",
            "while", "return", "pass", "break", "continue", "try", "except",
            "finally", "raise", "with", "lambda", "global", "nonlocal", "assert",
            "in", "is", "not", "and", "or", "True", "False", "None", "self",
            "yield", "del", "print"
        )
        val shellKeywords = word(
            "if", "then", "else", "elif", "fi", "for", "while", "do", "done",
            "case", "esac", "function", "echo", "cd", "exit", "export", "local",
            "return", "set", "unset", "read", "printf"
        )
        val jsonLiterals = word("true", "false", "null")

        val xmlPattern = lang(
            """(?<comment><!--[\s\S]*?-->)""",
            """(?<tag></?[\w:.-]+)""",
            """(?<string>"[^"\n]*")"""
        )
        val cssPattern = lang(
            bothComments,
            plainString,
            """(?<annotation>@[A-Za-z-]+)""",
            """(?<number>#[0-9a-fA-F]{3,8}\b|\b\d+(?:\.\d+)?(?:px|em|rem|vh|vw|%|s|ms|fr)?\b)""",
            function
        )
        val markdownPattern = listOf(
            """(?<keyword>^#{1,6}[^\n]*)""",
            """(?<string>\*\*[^*\n]+\*\*|`[^`\n]+`)""",
            """(?<function>\[[^\]\n]*\]\([^)\n]*\))"""
        ).joinToString("|").toRegex(RegexOption.MULTILINE)

        return mapOf(
            "kotlin" to lang(bothComments, multiLineString, kotlinKeywords, number, annotation, function),
            "java" to lang(bothComments, plainString, javaKeywords, number, annotation, function),
            "javascript" to lang(bothComments, backtickString, jsKeywords, number, function),
            "typescript" to lang(bothComments, backtickString, jsKeywords, number, annotation, function),
            "python" to lang(hashComment, multiLineString, pyKeywords, number, function),
            "json" to lang(plainString, jsonLiterals, number),
            "xml" to xmlPattern,
            "shell" to lang(hashComment, plainString, shellKeywords, number, function),
            "css" to cssPattern,
            "markdown" to markdownPattern,
            "generic" to lang(bothComments, plainString, number)
        )
    }
}
