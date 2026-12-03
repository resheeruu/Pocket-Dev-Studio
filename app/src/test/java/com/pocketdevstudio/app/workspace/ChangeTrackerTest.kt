package com.pocketdevstudio.app.workspace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeTrackerTest {

    private fun file(path: String, modifiedAt: Long = 1L, size: Long = 10L) =
        WorkspaceFile(path = path, name = path, isDirectory = false, size = size, modifiedAt = modifiedAt)

    @Test
    fun `first sighting is not a change`() {
        val tracker = ChangeTracker()

        val changed = tracker.update(listOf(file("a.txt")))

        assertTrue(changed.isEmpty())
    }

    @Test
    fun `modified timestamp change is detected`() {
        val tracker = ChangeTracker()
        tracker.update(listOf(file("a.txt", modifiedAt = 1L)))

        val changed = tracker.update(listOf(file("a.txt", modifiedAt = 2L)))

        assertEquals(setOf("a.txt"), changed)
    }

    @Test
    fun `size change is detected`() {
        val tracker = ChangeTracker()
        tracker.update(listOf(file("a.txt", size = 10L)))

        val changed = tracker.update(listOf(file("a.txt", size = 99L)))

        assertEquals(setOf("a.txt"), changed)
    }

    @Test
    fun `unchanged file reported as unchanged`() {
        val tracker = ChangeTracker()
        tracker.update(listOf(file("a.txt")))

        val changed = tracker.update(listOf(file("a.txt")))

        assertTrue(changed.isEmpty())
    }

    @Test
    fun `clear forgets previous snapshot`() {
        val tracker = ChangeTracker()
        tracker.update(listOf(file("a.txt", modifiedAt = 1L)))
        tracker.clear()

        val changed = tracker.update(listOf(file("a.txt", modifiedAt = 99L)))

        assertTrue(changed.isEmpty())
    }
}
