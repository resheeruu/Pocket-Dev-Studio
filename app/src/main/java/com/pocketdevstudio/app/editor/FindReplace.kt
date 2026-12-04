package com.pocketdevstudio.app.editor

/**
 * Literal (non-regex) find/replace over a document.
 * Offsets are UTF-16 indices, matching Compose text selection.
 */
object FindReplace {

    /** All non-overlapping match ranges, left to right. */
    fun findAll(text: String, query: String, matchCase: Boolean): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val haystack = if (matchCase) text else text.lowercase()
        val needle = if (matchCase) query else query.lowercase()
        val result = mutableListOf<IntRange>()
        var from = 0
        while (from <= haystack.length - needle.length) {
            val idx = haystack.indexOf(needle, from)
            if (idx == -1) break
            result.add(idx until idx + needle.length)
            from = idx + needle.length.coerceAtLeast(1)
        }
        return result
    }

    /** First match starting after [caret], wrapping around. Returns 0 when no match. */
    fun nextMatchIndex(matches: List<IntRange>, caret: Int): Int {
        if (matches.isEmpty()) return 0
        val idx = matches.indexOfFirst { it.first > caret }
        return if (idx == -1) 0 else idx
    }

    /** Last match starting before [caret], wrapping around. */
    fun previousMatchIndex(matches: List<IntRange>, caret: Int): Int {
        if (matches.isEmpty()) return 0
        val idx = matches.indexOfLast { it.first < caret }
        return if (idx == -1) matches.lastIndex else idx
    }

    /** Replaces match [index] only; returns the new text. */
    fun replaceOne(text: String, matches: List<IntRange>, index: Int, replacement: String): String {
        val range = matches.getOrNull(index) ?: return text
        return text.substring(0, range.first) + replacement + text.substring(range.last + 1)
    }

    /** Replaces every match; returns the new text. */
    fun replaceAll(text: String, matches: List<IntRange>, replacement: String): String {
        if (matches.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var cursor = 0
        for (range in matches) {
            sb.append(text, cursor, range.first).append(replacement)
            cursor = range.last + 1
        }
        sb.append(text, cursor, text.length)
        return sb.toString()
    }
}
