package com.pocketdevstudio.app.terminal

/**
 * Pure tab bookkeeping for the Terminal Studio: creation limit,
 * current-tab selection, close reselection. No Android types so it is
 * unit-testable on the JVM.
 */
class SessionTabs(private val maxSessions: Int) {

    val ids = mutableListOf<Int>()
    var currentId: Int? = null
        private set
    var nextId: Int = 1
        private set

    val atLimit: Boolean get() = ids.size >= maxSessions

    /** Adds a new tab and makes it current; null when at the session limit. */
    fun create(): Int? {
        if (atLimit) return null
        val id = nextId++
        ids.add(id)
        currentId = id
        return id
    }

    /** Removes [id]; returns the tab that becomes current, or null if none. */
    fun close(id: Int): Int? {
        val index = ids.indexOf(id)
        if (index == -1) return null
        ids.removeAt(index)
        if (currentId == id) {
            currentId = ids.getOrNull(minOf(index, ids.lastIndex))
        }
        return currentId
    }

    fun setCurrent(id: Int): Boolean {
        if (id !in ids) return false
        currentId = id
        return true
    }

    /** Re-adds a persisted [id] without selecting it; false if invalid. */
    fun restore(id: Int): Boolean {
        if (id in ids || atLimit) return false
        ids.add(id)
        if (id >= nextId) nextId = id + 1
        return true
    }
}
