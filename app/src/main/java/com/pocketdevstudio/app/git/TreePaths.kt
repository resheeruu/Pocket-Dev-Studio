package com.pocketdevstudio.app.git

/**
 * Maps a SAF tree document id to a real filesystem path (Phase 7).
 *
 * JGit needs a plain File; SAF workspaces are URIs. For storage the
 * OS exposes as a normal path (`primary:Projects/foo`,
 * `1A2B-3C4D:proj`) the mapping is pure string surgery and works;
 * cloud/documents providers that do not sit on a mounted filesystem
 * return null and the UI says Git is unavailable there.
 */
object TreePaths {

    private val sdCardId = Regex("^[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}$")

    /** Document id → absolute path, or null when not a mounted volume. */
    fun documentIdToPath(treeId: String): String? {
        val id = treeId.trim()
        if (id.startsWith("/")) return id // already a raw path
        if (':' !in id) return null

        val storage = id.substringBefore(':')
        val rest = id.substringAfter(':').trim('/')
        val base = when {
            storage == "primary" || storage == "home" -> "/storage/emulated/0"
            sdCardId.matches(storage) -> "/storage/$storage"
            else -> return null
        }
        return if (rest.isEmpty()) base else "$base/$rest"
    }
}
