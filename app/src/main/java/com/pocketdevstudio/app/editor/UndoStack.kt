package com.pocketdevstudio.app.editor

/**
 * Snapshot undo/redo with time-based coalescing.
 *
 * The owning screen keeps the current text; this class only stores
 * history. Consecutive records within [coalesceMs] collapse into one
 * undo step (a burst of typing = one undo), so tests drive time
 * explicitly through [record]'s `nowMs` parameter.
 */
class UndoStack(
    private val limit: Int = 100,
    private val coalesceMs: Long = 500
) {
    private val past = ArrayDeque<String>()
    private val future = ArrayDeque<String>()
    private var lastRecordAt = Long.MIN_VALUE

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    /** Stores [text] as an undo point (the state BEFORE the next edit). */
    fun record(text: String, nowMs: Long) {
        if (past.isNotEmpty() && nowMs - lastRecordAt < coalesceMs) return
        past.addLast(text)
        if (past.size > limit) past.removeFirst()
        future.clear()
        lastRecordAt = nowMs
    }

    /** Returns the previous snapshot, or null when nothing to undo. */
    fun undo(current: String): String? {
        val previous = past.removeLastOrNull() ?: return null
        future.addLast(current)
        lastRecordAt = Long.MIN_VALUE // next edit starts a new burst
        return previous
    }

    /** Returns the reverted snapshot, or null when nothing to redo. */
    fun redo(current: String): String? {
        val next = future.removeLastOrNull() ?: return null
        past.addLast(current)
        lastRecordAt = Long.MIN_VALUE
        return next
    }

    fun clear() {
        past.clear()
        future.clear()
        lastRecordAt = Long.MIN_VALUE
    }
}
