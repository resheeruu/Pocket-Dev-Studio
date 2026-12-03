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
}
