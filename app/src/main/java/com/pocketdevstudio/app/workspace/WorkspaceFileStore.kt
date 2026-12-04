package com.pocketdevstudio.app.workspace

/**
 * Read/write access to files under one authorized workspace root.
 * [relativePath] is always relative to the root; implementations must
 * reject paths that escape it.
 */
interface WorkspaceFileStore {
    fun list(relativePath: String = ""): List<WorkspaceFile>
    fun read(relativePath: String): String?
    fun writeAtomic(relativePath: String, content: String): Boolean
    fun restore(relativePath: String): Boolean

    /**
     * Copy the current file to its hidden `.bak` sibling without changing
     * the file. Returns true when a backup exists or there is nothing to
     * lose (new file). Returns false when an existing file could not be
     * backed up; callers must then refuse to write.
     */
    fun checkpoint(relativePath: String): Boolean = true
}
