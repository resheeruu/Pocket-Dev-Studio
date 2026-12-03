package com.pocketdevstudio.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoStackTest {

    @Test
    fun `undo returns previous snapshot and redo returns forward`() {
        val stack = UndoStack()
        stack.record("one", nowMs = 0)
        stack.record("two", nowMs = 1_000)

        assertEquals("two", stack.undo("three"))
        assertEquals("one", stack.undo("two"))
        assertNull(stack.undo("one"))

        assertEquals("two", stack.redo("one"))
        assertEquals("three", stack.redo("two"))
    }

    @Test
    fun `records inside the coalesce window collapse into one step`() {
        val stack = UndoStack(coalesceMs = 500)
        stack.record("a", nowMs = 0)
        stack.record("ab", nowMs = 100) // same burst
        stack.record("abc", nowMs = 200) // same burst

        assertEquals("a", stack.undo("abcd"))
        assertFalse(stack.canUndo)
    }

    @Test
    fun `records after the window start new steps`() {
        val stack = UndoStack(coalesceMs = 500)
        stack.record("a", nowMs = 0)
        stack.record("ab", nowMs = 600)

        // Undo reverts the last burst only ("ab" was the pre-edit state
        // of the second burst); the first burst stays reachable.
        assertEquals("ab", stack.undo("abc"))
        assertTrue(stack.canUndo)
        assertEquals("a", stack.undo("ab"))
        assertNull(stack.undo("a"))
    }

    @Test
    fun `new record clears the redo branch`() {
        val stack = UndoStack()
        stack.record("a", 0)
        stack.record("b", 1_000)
        stack.undo("c")
        assertTrue(stack.canRedo)

        stack.record("c", 2_000)
        assertFalse(stack.canRedo)
    }

    @Test
    fun `history is capped at the limit`() {
        val stack = UndoStack(limit = 3)
        for (i in 0 until 10) stack.record("v$i", nowMs = i * 1_000L)

        var current = "v10"
        var steps = 0
        while (true) {
            val previous = stack.undo(current) ?: break
            current = previous
            steps++
        }
        assertEquals(3, steps)
    }

    @Test
    fun `undo after undo starts a fresh coalesce burst`() {
        val stack = UndoStack(coalesceMs = 500)
        stack.record("a", 0)
        stack.record("b", 1_000)
        stack.undo("c")

        // Immediately record: must NOT coalesce with the pre-undo record.
        stack.record("c", 1_100)
        stack.record("cd", 1_150) // coalesces with "c"
        assertEquals("c", stack.undo("cd2"))
        // "b" was popped by the undo at line 82 and its redo branch was
        // destroyed by record("c") — test 5 pins that clear. Snapshot
        // semantics make the step before "c" the "a" record.
        assertEquals("a", stack.undo("c"))
    }
}
