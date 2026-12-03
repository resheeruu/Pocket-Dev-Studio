package com.pocketdevstudio.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the pure halves of the provider (body building + escaping).
 * parseReply needs org.json (Android runtime only) and stays untested
 * on the JVM - same seam rule as TermuxRuntime.
 */
class OpenAiCompatProviderTest {

    @Test
    fun `buildBody produces a well-formed request`() {
        val body = OpenAiCompatProvider.buildBody(
            "test-model",
            listOf(
                ChatMessage("system", "sys"),
                ChatMessage("user", "hello")
            )
        )
        assertTrue(body.startsWith("""{"model":"test-model","messages":"""))
        assertTrue(body.contains("""{"role":"system","content":"sys"}"""))
        assertTrue(body.contains("""{"role":"user","content":"hello"}"""))
        assertTrue(body.contains(""""temperature":0.2"""))
        assertTrue(body.endsWith("}"))
    }

    @Test
    fun `jsonString escapes quotes backslashes and newlines`() {
        val out = OpenAiCompatProvider.jsonString("say \"hi\"\nnext\\line")
        assertEquals("\"say \\\"hi\\\"\\nnext\\\\line\"", out)
    }

    @Test
    fun `jsonString escapes control characters as unicode`() {
        // 1.toChar() = U+0001; no literal control bytes in this file.
        val out = OpenAiCompatProvider.jsonString("a" + 1.toChar() + "b")
        assertEquals("\"a\\u0001b\"", out)
    }

    @Test
    fun `jsonString passes through unicode text unchanged`() {
        val out = OpenAiCompatProvider.jsonString("héllo →世界")
        assertEquals("\"héllo →世界\"", out)
    }

    @Test
    fun `buildBody escapes embedded content end to end`() {
        val body = OpenAiCompatProvider.buildBody(
            "m",
            listOf(ChatMessage("user", "line1\nline2\"quoted\""))
        )
        assertTrue(body.contains("line1\\nline2\\\"quoted\\\""))
        assertTrue(!body.contains("line1\nline2"))
    }
}
