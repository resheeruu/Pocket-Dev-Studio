package com.pocketdevstudio.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiffFormatTest {

    @Test
    fun `identical texts report no changes`() {
        val out = DiffFormat.unified("a.txt", "same", "same")
        assertEquals("@@ a.txt (no changes)", out)
    }

    @Test
    fun `changed middle lines show as minus and plus with context`() {
        val old = "one\ntwo\nthree\nfour\nfive"
        val new = "one\ntwo\nTHREE\nfour\nfive"

        val out = DiffFormat.unified("src/A.kt", old, new)

        assertTrue(out.startsWith("@@ src/A.kt"))
        assertTrue(out.contains("- three"))
        assertTrue(out.contains("+ THREE"))
        assertTrue(out.contains("  one"))
        assertTrue(out.contains("  five"))
    }

    @Test
    fun `pure insertion and deletion work`() {
        val inserted = DiffFormat.unified("f", "a", "a\nb")
        assertTrue(inserted.contains("+ b"))
        assertTrue(!inserted.contains("- a"))

        val deleted = DiffFormat.unified("f", "a\nb", "a")
        assertTrue(deleted.contains("- b"))
        assertTrue(!deleted.contains("+ b"))
    }

    @Test
    fun `large files fall back to line counts`() {
        val old = (0 until DiffFormat.MAX_DIFF_LINES + 1).joinToString("\n") { "old$it" }
        val new = (0 until DiffFormat.MAX_DIFF_LINES + 1).joinToString("\n") { "new$it" }

        val out = DiffFormat.unified("big.txt", old, new)

        assertTrue(out.contains("diff omitted"))
        assertTrue(out.contains("${DiffFormat.MAX_DIFF_LINES + 1} lines"))
    }
}
