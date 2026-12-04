package com.pocketdevstudio.app.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TerminalSessionStoreTest {

    @Test
    fun `round trips tabs and the selected id`() {
        val state = SavedSessions(
            currentId = 2,
            tabs = listOf(SavedTab(1, "Shell 1"), SavedTab(2, "vim ~/a.kt"))
        )

        val decoded = TerminalSessionStore.decode(TerminalSessionStore.encode(state))

        assertEquals(state, decoded)
    }

    @Test
    fun `titles with tabs, newlines and unicode survive`() {
        val state = SavedSessions(
            currentId = 1,
            tabs = listOf(SavedTab(1, "tab\there\nline ✓ 日本語"))
        )

        assertEquals(state, TerminalSessionStore.decode(TerminalSessionStore.encode(state)))
    }

    @Test
    fun `missing header yields empty state`() {
        val decoded = TerminalSessionStore.decode("garbage\ncurrent=1")

        assertNull(decoded.currentId)
        assertEquals(emptyList<SavedTab>(), decoded.tabs)
    }

    @Test
    fun `dangling current id falls back to the last tab`() {
        val text = TerminalSessionStore.encode(
            SavedSessions(currentId = 7, tabs = listOf(SavedTab(1, "a"), SavedTab(3, "b")))
        )

        assertEquals(3, TerminalSessionStore.decode(text).currentId)
    }

    @Test
    fun `empty state encodes and decodes cleanly`() {
        val decoded = TerminalSessionStore.decode(TerminalSessionStore.encode(SavedSessions(null, emptyList())))

        assertNull(decoded.currentId)
        assertEquals(emptyList<SavedTab>(), decoded.tabs)
    }
}
