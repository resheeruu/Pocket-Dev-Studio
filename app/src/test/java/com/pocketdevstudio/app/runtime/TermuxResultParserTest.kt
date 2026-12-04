package com.pocketdevstudio.app.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TermuxResultParserTest {

    @Test
    fun `parses successful background command`() {
        val outcome = TermuxResultParser.parse(
            executionId = 7,
            values = mapOf(
                TermuxResultParser.KEY_STDOUT to "hello\n",
                TermuxResultParser.KEY_STDERR to "",
                TermuxResultParser.KEY_EXIT_CODE to 0,
                TermuxResultParser.KEY_ERR to -1,
                TermuxResultParser.KEY_ERRMSG to ""
            )
        )

        assertTrue(outcome is ExecutionOutcome.Completed)
        val result = (outcome as ExecutionOutcome.Completed).result
        assertEquals(7, result.executionId)
        assertEquals("hello\n", result.stdout)
        assertEquals(0, result.exitCode)
        assertTrue(result.succeeded)
    }

    @Test
    fun `nonzero exit code is completed but not succeeded`() {
        val outcome = TermuxResultParser.parse(
            executionId = 1,
            values = mapOf(
                TermuxResultParser.KEY_STDOUT to "",
                TermuxResultParser.KEY_STDERR to "boom\n",
                TermuxResultParser.KEY_EXIT_CODE to 2,
                TermuxResultParser.KEY_ERR to -1
            )
        )

        assertTrue(outcome is ExecutionOutcome.Completed)
        val result = (outcome as ExecutionOutcome.Completed).result
        assertEquals(2, result.exitCode)
        assertEquals("boom\n", result.stderr)
        assertFalse(result.succeeded)
    }

    @Test
    fun `termux internal error fails the execution`() {
        val outcome = TermuxResultParser.parse(
            executionId = 3,
            values = mapOf(
                TermuxResultParser.KEY_EXIT_CODE to 0,
                TermuxResultParser.KEY_ERR to 255,
                TermuxResultParser.KEY_ERRMSG to "service died"
            )
        )

        assertTrue(outcome is ExecutionOutcome.Failed)
        val error = (outcome as ExecutionOutcome.Failed).error
        assertTrue(error is TermuxError.Internal)
        assertEquals(255, (error as TermuxError.Internal).code)
        assertTrue(error.message.contains("service died"))
    }

    @Test
    fun `missing exit code fails the execution`() {
        val outcome = TermuxResultParser.parse(
            executionId = 4,
            values = mapOf(TermuxResultParser.KEY_ERR to -1)
        )

        assertTrue(outcome is ExecutionOutcome.Failed)
    }

    @Test
    fun `missing stdout and stderr default to empty`() {
        val outcome = TermuxResultParser.parse(
            executionId = 5,
            values = mapOf(
                TermuxResultParser.KEY_EXIT_CODE to 0,
                TermuxResultParser.KEY_ERR to -1
            )
        )

        val result = (outcome as ExecutionOutcome.Completed).result
        assertEquals("", result.stdout)
        assertEquals("", result.stderr)
    }
}
