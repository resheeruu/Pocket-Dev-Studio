package com.pocketdevstudio.app.workspace

import java.io.File

/**
 * Keeps resolved paths inside the workspace root. Lexical check:
 * normalizes `.`/`..`, then requires the result to live under the root.
 * Symlink escapes are not detected (shortcut: switch to canonical paths
 * if workspaces ever contain symlinks).
 */
object PathValidator {
    fun resolve(rootPath: String, relativePath: String): File? {
        if (relativePath.contains(0.toChar())) return null
        val root = File(rootPath).normalize()
        val target = if (relativePath.isBlank()) root else File(root, relativePath).normalize()
        val prefix = if (root.path.endsWith(File.separator)) root.path else root.path + File.separator
        if (target.path != root.path && !target.path.startsWith(prefix)) return null
        return target
    }
}
