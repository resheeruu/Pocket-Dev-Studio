package com.pocketdevstudio.app.editor

import com.pocketdevstudio.app.workspace.WorkspaceFile

/**
 * Literal text search across a workspace tree.
 *
 * The store is injected as lambdas so the walk runs blocking on the
 * IO dispatcher and stays JVM-testable with fakes. Caps bound worst
 * case: [MAX_FILES] visited, [MAX_FILE_BYTES] per file, [MAX_DEPTH]
 * directory levels — a huge tree can never freeze the UI thread's
 * caller indefinitely.
 */
object ProjectSearch {

    data class Hit(val path: String, val line: Int, val preview: String)

    const val MAX_FILES = 500
    const val MAX_FILE_BYTES = 512 * 1024
    const val MAX_DEPTH = 10

    fun search(
        list: (String) -> List<WorkspaceFile>,
        read: (String) -> String?,
        query: String,
        matchCase: Boolean
    ): List<Hit> {
        if (query.isEmpty()) return emptyList()
        val needle = if (matchCase) query else query.lowercase()
        val hits = mutableListOf<Hit>()
        var visited = 0
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add("" to 0)

        while (queue.isNotEmpty() && visited < MAX_FILES) {
            val (dir, depth) = queue.removeFirst()
            if (depth > MAX_DEPTH) continue
            for (file in list(dir)) {
                if (visited >= MAX_FILES) break
                if (file.isDirectory) {
                    if (depth < MAX_DEPTH) queue.add(file.path to depth + 1)
                    continue
                }
                if (file.size > MAX_FILE_BYTES) continue
                visited++
                val content = read(file.path) ?: continue
                for ((lineIndex, line) in content.lineSequence().withIndex()) {
                    val haystack = if (matchCase) line else line.lowercase()
                    if (haystack.contains(needle)) {
                        hits.add(Hit(file.path, lineIndex + 1, line.trim().take(120)))
                    }
                }
            }
        }
        return hits
    }
}
