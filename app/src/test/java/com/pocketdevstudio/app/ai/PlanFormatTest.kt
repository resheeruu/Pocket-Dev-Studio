package com.pocketdevstudio.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanFormatTest {

    @Test
    fun `parses summary commands and file content`() {
        val text = """
            SUMMARY: add greeting
            COMMAND: ls -la :: inspect tree
            COMMAND: git status
            FILE: src/Main.kt :: MODIFY
            BEGIN_CONTENT src/Main.kt
            fun main() {}
            END_CONTENT
        """.trimIndent()

        val plan = PlanFormat.parse(text)

        assertEquals("add greeting", plan.summary)
        assertEquals(2, plan.commands.size)
        assertEquals("ls -la", plan.commands[0].command)
        assertEquals("inspect tree", plan.commands[0].reason)
        assertEquals("git status", plan.commands[1].command)
        assertEquals("", plan.commands[1].reason)
        assertEquals(1, plan.fileChanges.size)
        assertEquals("src/Main.kt", plan.fileChanges[0].path)
        assertEquals("MODIFY", plan.fileChanges[0].kind)
        assertEquals("fun main() {}", plan.fileChanges[0].content)
    }

    @Test
    fun `multi-line content is preserved`() {
        val text = """
            SUMMARY: s
            FILE: a.txt :: CREATE
            BEGIN_CONTENT a.txt
            line one
            line two
            END_CONTENT
        """.trimIndent()

        val plan = PlanFormat.parse(text)
        assertEquals("line one\nline two", plan.fileChanges[0].content)
    }

    @Test
    fun `prose and markdown fences around the plan are ignored`() {
        val text = """
            Sure! Here is my plan:
            ```text
            SUMMARY: do the thing
            COMMAND: mkdir build :: make dir
            ```
            Hope that helps.
        """.trimIndent()

        val plan = PlanFormat.parse(text)
        assertEquals("do the thing", plan.summary)
        assertEquals(1, plan.commands.size)
        assertTrue(plan.fileChanges.isEmpty())
    }

    @Test
    fun `unclosed content block keeps gathered text`() {
        val text = """
            SUMMARY: s
            FILE: a.txt :: CREATE
            BEGIN_CONTENT a.txt
            partial content
        """.trimIndent()

        val plan = PlanFormat.parse(text)
        assertEquals("partial content", plan.fileChanges[0].content)
    }

    @Test
    fun `falls back to first non-blank line when SUMMARY is missing`() {
        val plan = PlanFormat.parse("COMMAND: ls :: look")
        assertEquals("COMMAND: ls :: look", plan.summary)
        assertEquals(1, plan.commands.size)
    }

    @Test
    fun `unknown kinds and blank paths are dropped`() {
        val text = """
            SUMMARY: s
            FILE: a.txt :: DELETE
            FILE:  :: CREATE
            FILE: b.txt :: REWRITE
        """.trimIndent()

        val plan = PlanFormat.parse(text)
        // DELETE parses (gateway blocks it later); blank/kind-less rows drop.
        assertEquals(1, plan.fileChanges.size)
        assertEquals("DELETE", plan.fileChanges[0].kind)
    }

    @Test
    fun `empty text yields empty plan`() {
        val plan = PlanFormat.parse("")
        assertTrue(plan.isEmpty)
        assertEquals("", plan.summary)
    }

    // --- Hardening / fuzz regressions (M1) --------------------------------

    @Test
    fun `flags unterminated content but keeps what was gathered`() {
        val plan = PlanFormat.parse(
            """
            SUMMARY: s
            FILE: a.txt :: CREATE
            BEGIN_CONTENT a.txt
            partial
            """.trimIndent()
        )
        assertEquals("partial", plan.fileChanges[0].content)
        assertTrue(plan.problems.any { it.contains("Unterminated") })
    }

    @Test
    fun `flags structural mistakes instead of silently dropping them`() {
        val nested = PlanFormat.parse(
            """
            FILE: a.txt :: CREATE
            BEGIN_CONTENT a.txt
            BEGIN_CONTENT b.txt
            text
            END_CONTENT
            """.trimIndent()
        )
        assertTrue(nested.problems.any { it.contains("Nested") })

        val undeclared = PlanFormat.parse("BEGIN_CONTENT missing.txt\ntext\nEND_CONTENT")
        assertTrue(undeclared.problems.any { it.contains("undeclared") })

        val duplicate = PlanFormat.parse("FILE: a.txt :: CREATE\nFILE: a.txt :: MODIFY")
        assertTrue(duplicate.problems.any { it.contains("Duplicate") })

        val blankCommand = PlanFormat.parse("COMMAND:    :: reason")
        assertTrue(blankCommand.problems.any { it.contains("Blank COMMAND") })
    }

    @Test
    fun `rejects NUL bytes and bounds oversized input`() {
        val withNul = PlanFormat.parse("SUMMARY: a\u0000b\nCOMMAND: ls")
        assertTrue(withNul.problems.any { it.contains("NUL") })
        assertEquals("ab", withNul.summary)

        val huge = "x".repeat(PlanFormat.MAX_INPUT_CHARS + 10)
        val plan = PlanFormat.parse(huge)
        assertTrue(plan.problems.any { it.contains("exceeds") })
    }

    @Test
    fun `bounds per-file content`() {
        val longLine = "x".repeat(PlanFormat.MAX_CONTENT_CHARS + 10)
        val plan = PlanFormat.parse(
            "FILE: a.txt :: CREATE\nBEGIN_CONTENT a.txt\n$longLine\nEND_CONTENT"
        )
        assertTrue(plan.problems.any { it.contains("File content exceeds") })
    }

    @Test
    fun `arbitrary input never crashes the parser`() {
        val alphabet = "SUMMRY: COMMAND FILE BEGIN_CONTENT END_CONTENT abc/\\\n\t;|&>$()`\"'"
        val random = java.util.Random(42)
        repeat(500) {
            val length = random.nextInt(400)
            val text = buildString(length) {
                repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) }
            }
            PlanFormat.parse(text)
        }
    }
}
