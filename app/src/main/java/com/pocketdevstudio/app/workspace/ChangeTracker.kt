package com.pocketdevstudio.app.workspace

/**
 * Detects which workspace files changed between two listings by
 * comparing (modifiedAt, size) snapshots. First sighting of a path is
 * not a change.
 */
class ChangeTracker {
    private val snapshot = mutableMapOf<String, Pair<Long, Long>>()

    fun update(files: List<WorkspaceFile>): Set<String> {
        val changed = mutableSetOf<String>()
        for (file in files) {
            val current = file.modifiedAt to file.size
            val previous = snapshot.put(file.path, current)
            if (previous != null && previous != current) changed.add(file.path)
        }
        return changed
    }

    fun clear() = snapshot.clear()
}
