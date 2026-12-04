package com.pocketdevstudio.app.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTabsTest {

    @Test
    fun `creates tabs with increasing ids and selects the newest`() {
        val tabs = SessionTabs(4)
        val a = tabs.create()
        val b = tabs.create()

        assertEquals(1, a)
        assertEquals(2, b)
        assertEquals(listOf(1, 2), tabs.ids)
        assertEquals(2, tabs.currentId)
    }

    @Test
    fun `refuses to create beyond the session limit`() {
        val tabs = SessionTabs(2)
        tabs.create()
        tabs.create()

        assertTrue(tabs.atLimit)
        assertNull(tabs.create())
        assertEquals(2, tabs.ids.size)
    }

    @Test
    fun `closing current tab selects the neighbour`() {
        val tabs = SessionTabs(4)
        tabs.create()
        tabs.create()
        tabs.create()

        val next = tabs.close(2)

        assertEquals(listOf(1, 3), tabs.ids)
        assertEquals(3, next)
        assertEquals(3, tabs.currentId)
    }

    @Test
    fun `closing last remaining tab clears selection`() {
        val tabs = SessionTabs(4)
        tabs.create()

        val next = tabs.close(1)

        assertNull(next)
        assertNull(tabs.currentId)
        assertTrue(tabs.ids.isEmpty())
    }

    @Test
    fun `closing a non-current tab keeps the selection`() {
        val tabs = SessionTabs(4)
        tabs.create()
        tabs.create()

        tabs.close(1)

        assertEquals(2, tabs.currentId)
    }

    @Test
    fun `closing an unknown id is a no-op`() {
        val tabs = SessionTabs(4)
        tabs.create()

        assertNull(tabs.close(99))
        assertEquals(listOf(1), tabs.ids)
    }

    @Test
    fun `setCurrent ignores ids that are not open`() {
        val tabs = SessionTabs(4)
        tabs.create()

        assertFalse(tabs.setCurrent(7))
        assertEquals(1, tabs.currentId)
        assertTrue(tabs.setCurrent(1))
    }

    @Test
    fun `restore re-adds a persisted id and keeps nextId ahead`() {
        val tabs = SessionTabs(4)

        assertTrue(tabs.restore(5))
        assertEquals(listOf(5), tabs.ids)
        assertEquals(null, tabs.currentId)
        assertFalse(tabs.restore(5))
        assertEquals(6, tabs.create())
    }

    @Test
    fun `restore respects the session limit`() {
        val tabs = SessionTabs(1)
        tabs.create()

        assertFalse(tabs.restore(9))
        assertEquals(listOf(1), tabs.ids)
    }
}
