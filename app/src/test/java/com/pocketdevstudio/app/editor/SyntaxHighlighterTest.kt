package com.pocketdevstudio.app.editor

import com.pocketdevstudio.app.editor.SyntaxHighlighter.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxHighlighterTest {

    @Test
    fun `detects language from extension`() {
        assertEquals("kotlin", SyntaxHighlighter.languageFor("src/Main.kt"))
        assertEquals("java", SyntaxHighlighter.languageFor("A.java"))
        assertEquals("python", SyntaxHighlighter.languageFor("script.py"))
        assertEquals("javascript", SyntaxHighlighter.languageFor("app.mjs"))
        assertEquals("generic", SyntaxHighlighter.languageFor("README"))
        assertEquals("generic", SyntaxHighlighter.languageFor("Makefile"))
    }

    @Test
    fun `kotlin code produces keyword string and comment spans`() {
        val code = "fun main() { val x = \"hi\" // note\n}"
        val spans = SyntaxHighlighter.highlight(code, "kotlin")

        val kinds = spans.map { it.kind }.toSet()
        assertTrue(TokenKind.KEYWORD in kinds)
        assertTrue(TokenKind.STRING in kinds)
        assertTrue(TokenKind.COMMENT in kinds)
        assertTrue(TokenKind.FUNCTION in kinds)
    }

    @Test
    fun `spans are sorted and never overlap`() {
        val code = """class A { /* block */ val s = "x" @Ann fun f() = 42 }"""
        val spans = SyntaxHighlighter.highlight(code, "kotlin")

        assertTrue(spans.isNotEmpty())
        for (i in 1 until spans.size) {
            assertTrue(
                "span $i overlaps previous",
                spans[i].start >= spans[i - 1].end
            )
        }
    }

    @Test
    fun `spans stay within text bounds including surrogate pairs`() {
        val code = "val emoji = \"😀😀\" val n = 1"
        val spans = SyntaxHighlighter.highlight(code, "kotlin")

        assertTrue(spans.isNotEmpty())
        for (span in spans) {
            assertTrue(span.start >= 0)
            assertTrue(span.end <= code.length)
            assertTrue(span.start < span.end)
        }
    }

    @Test
    fun `oversized text is not highlighted (freeze guard)`() {
        val big = "val x = 1\n".repeat(SyntaxHighlighter.MAX_HIGHLIGHT_CHARS / 10 + 1)
        assertTrue(big.length > SyntaxHighlighter.MAX_HIGHLIGHT_CHARS)
        assertEquals(
            emptyList<SyntaxHighlighter.TokenSpan>(),
            SyntaxHighlighter.highlight(big, "kotlin")
        )
    }

    @Test
    fun `css hex color is a number not a comment`() {
        val css = "div { color: #fff; }"
        val spans = SyntaxHighlighter.highlight(css, "css")

        val hex = spans.firstOrNull { css.substring(it.start, it.end) == "#fff" }
        assertEquals(TokenKind.NUMBER, hex?.kind)
    }

    @Test
    fun `multiline block comment is one span`() {
        val code = "/* line1\nline2 */ val x = 1"
        val spans = SyntaxHighlighter.highlight(code, "kotlin")

        val comment = spans.first { it.kind == TokenKind.COMMENT }
        assertEquals(0, comment.start)
        assertTrue(comment.end > "/* line1\nline2 */".length - 1)
    }

    @Test
    fun `unknown language yields empty list`() {
        assertEquals(
            emptyList<SyntaxHighlighter.TokenSpan>(),
            SyntaxHighlighter.highlight("val x = 1", "no-such-lang")
        )
    }
}
