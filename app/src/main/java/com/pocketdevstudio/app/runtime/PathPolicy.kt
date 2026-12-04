package com.pocketdevstudio.app.runtime

/**
 * Restricts RUN_COMMAND to Termux-owned locations so the app cannot
 * silently launch executables from arbitrary paths (roadmap Phase 3,
 * "cannot silently access unauthorized paths").
 */
object PathPolicy {

    private val allowedPrefixes = listOf(
        "\$PREFIX/",
        "~/",
        "/data/data/com.termux/files/usr/",
        "/data/data/com.termux/files/home/"
    )

    fun isAllowed(commandPath: String): Boolean {
        if (commandPath.isBlank()) return false
        if (commandPath.contains(0.toChar())) return false
        if (commandPath.contains("..")) return false
        return allowedPrefixes.any { commandPath.startsWith(it) }
    }
}
