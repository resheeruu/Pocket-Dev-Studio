package com.pocketdevstudio.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTabsTest {

    @Test
    fun `open adds path and selects it`() {
        val tabs = EditorTabs()

        assertTrue(tabs.open("a.kt"))
        assertEquals("a.kt", tabs.currentPath)
        assertTrue(tabs.isOpen("a.kt"))

        assertTrue(tabs.open("b.kt"))
        assertEquals(listOf("a.kt", "b.kt"), tabs.paths)
        assertEquals("b.kt", tabs.currentPath)
    }

    @Test
    fun `opening an already-open path just reselects it`() {
        val tabs = EditorTabs()
        tabs.open("a.kt")
        tabs.open("b.kt")

        assertTrue(tabs.open("a.kt"))
        assertEquals(2, tabs.paths.size)
        assertEquals("a.kt", tabs.currentPath)
    }

    @Test
    fun `open is rejected at the tab cap`() {
        val tabs = EditorTabs(maxOpen = 2)
        assertTrue(tabs.open("a"))
        assertTrue(tabs.open("b"))
        assertFalse(tabs.open("c"))

        assertEquals(listOf("a", "b"), tabs.paths)
        assertEquals("b", tabs.currentPath)
    }

    @Test
    fun `closing current tab selects the neighbour`() {
        val tabs = EditorTabs()
        tabs.open("a")
        tabs.open("b")
        tabs.open("c")

        tabs.close("b")
        assertEquals(listOf("a", "c"), tabs.paths)
        assertEquals("c", tabs.currentPath)
    }

    @Test
    fun `closing last tab leaves nothing selected`() {
        val tabs = EditorTabs()
        tabs.open("a")

        assertNull(tabs.close("a"))
        assertNull(tabs.currentPath)
        assertTrue(tabs.paths.isEmpty())
    }

    @Test
    fun `closing an unopened path is a no-op`() {
        val tabs = EditorTabs()
        tabs.open("a")

        assertNull(tabs.close("ghost"))
        assertEquals("a", tabs.currentPath)
    }

    @Test
    fun `select ignores paths that are not open`() {
        val tabs = EditorTabs()
        tabs.open("a")

        assertFalse(tabs.select("ghost"))
        assertEquals("a", tabs.currentPath)
    }
}
