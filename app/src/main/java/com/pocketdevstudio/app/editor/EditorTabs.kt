package com.pocketdevstudio.app.editor

/**
 * Pure open-file tab bookkeeping for the Code Studio: open/close/select
 * with an open-tab cap. No Android types — unit-testable on the JVM.
 * Document buffers themselves live in the screen (per-path map).
 * Serializable so `rememberSaveable` restores open tabs after
 * process recreation (Phase 5 exit criterion).
 */
class EditorTabs(private val maxOpen: Int = 8) : java.io.Serializable {

    val paths = mutableListOf<String>()
    var currentPath: String? = null
        private set

    val atCap: Boolean get() = paths.size >= maxOpen

    /** Opens [path] (or reselects it). false when the tab cap is hit. */
    fun open(path: String): Boolean {
        if (path in paths) {
            currentPath = path
            return true
        }
        if (atCap) return false
        paths.add(path)
        currentPath = path
        return true
    }

    /** Closes [path]; returns the tab that becomes current, null if none. */
    fun close(path: String): String? {
        val index = paths.indexOf(path)
        if (index == -1) return null
        paths.removeAt(index)
        if (currentPath == path) {
            currentPath = paths.getOrNull(minOf(index, paths.lastIndex))
        }
        return currentPath
    }

    fun select(path: String): Boolean {
        if (path !in paths) return false
        currentPath = path
        return true
    }

    fun isOpen(path: String): Boolean = path in paths
}
