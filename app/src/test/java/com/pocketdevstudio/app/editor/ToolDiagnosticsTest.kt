package com.pocketdevstudio.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolDiagnosticsTest {

    @Test
    fun `parses gcc style with path line column and severity`() {
        val output = "src/main.c:12:5: error: expected ';' before '}' token\n"
        val list = ToolDiagnostics.parse(output)

        assertEquals(1, list.size)
        val d = list[0]
        assertEquals("src/main.c", d.path)
        assertEquals(12, d.line)
        assertEquals(5, d.column)
        assertEquals(ToolDiagnostics.Severity.ERROR, d.severity)
        assertTrue(d.message.contains("expected ';'"))
    }

    @Test
    fun `parses line without column`() {
        val list = ToolDiagnostics.parse("Build.gradle:3: warning: deprecated API")
        assertEquals(1, list.size)
        assertEquals(3, list[0].line)
        assertEquals(1, list[0].column)
        assertEquals(ToolDiagnostics.Severity.WARNING, list[0].severity)
    }

    @Test
    fun `parses eslint stylish format`() {
        val output = "  4:11  error  'x' is defined but never used  no-unused-vars"
        val list = ToolDiagnostics.parse(output, defaultPath = "src/app.js")

        assertEquals(1, list.size)
        assertEquals("src/app.js", list[0].path)
        assertEquals(4, list[0].line)
        assertEquals(11, list[0].column)
        assertEquals(ToolDiagnostics.Severity.ERROR, list[0].severity)
        assertEquals("'x' is defined but never used", list[0].message)
    }

    @Test
    fun `ktlint style without severity word maps to error`() {
        val list = ToolDiagnostics.parse("src/A.kt:7: Missing newline after '{'")
        assertEquals(1, list.size)
        assertEquals(ToolDiagnostics.Severity.ERROR, list[0].severity)
        assertEquals("Missing newline after '{'", list[0].message)
    }

    @Test
    fun `unmatched lines are ignored and never throw`() {
        val output = """
            some banner text
            BUILD FAILED in 3s
            0 errors, 2 warnings
        """.trimIndent()
        assertTrue(ToolDiagnostics.parse(output).isEmpty())
    }

    @Test
    fun `mixed output keeps only diagnostic lines in order`() {
        val output = """
            Compiling...
            a.kt:1:1: error: first
            a.kt:2:1: error: second
            Done.
        """.trimIndent()
        val list = ToolDiagnostics.parse(output)
        assertEquals(2, list.size)
        assertEquals(1, list[0].line)
        assertEquals(2, list[1].line)
    }
}
