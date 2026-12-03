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
}
