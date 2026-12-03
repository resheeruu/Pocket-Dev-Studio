package com.pocketdevstudio.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorAdaptersTest {

    @Test
    fun `formatter normalizes line endings and strips trailing whitespace`() {
        val raw = "a  \r\nb\t\r\nc"
        assertEquals("a\nb\nc\n", WhitespaceFormatter.format("x.txt", raw))
    }

    @Test
    fun `formatter guarantees exactly one final newline`() {
        assertEquals("x\n", WhitespaceFormatter.format("x.txt", "x\n\n\n"))
        assertEquals("x\n", WhitespaceFormatter.format("x.txt", "x"))
    }

    @Test
    fun `formatter leaves markdown trailing spaces alone`() {
        val md = "line one  \nline two\n"
        assertEquals(md, WhitespaceFormatter.format("README.md", md))
    }

    @Test
    fun `formatter returns empty string for whitespace-only input`() {
        assertEquals("", WhitespaceFormatter.format("x.txt", "   \n  \n"))
    }

    @Test
    fun `no diagnostics source reports none and no problems`() {
        assertEquals("none", NoDiagnosticsSource.name)
        assertEquals(
            emptyList<ToolDiagnostics.Diagnostic>(),
            NoDiagnosticsSource.compute("a.kt", "val x = 1")
        )
    }
}
