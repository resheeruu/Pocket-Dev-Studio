package com.pocketdevstudio.app.terminal

import java.util.Base64

/**
 * Serialized tab list for Terminal Studio.
 *
 * A PTY cannot outlive the Android app process, so "persistence" here
 * means the tab list survives: after a restart the same tabs re-open as
 * fresh shells at HOME. Scrollback and running processes are gone.
 */
data class SavedTab(val id: Int, val title: String)

data class SavedSessions(val currentId: Int?, val tabs: List<SavedTab>)

/**
 * Plain-text, line-oriented format so the store is unit-testable on the
 * JVM without Android's org.json stubs.
 *
 * Layout:
 *   v1
 *   current=<id or -1>
 *   tab=<id>\t<base64 title>
 */
object TerminalSessionStore {

    private const val HEADER = "v1"
    private const val CURRENT = "current="
    private const val TAB = "tab="

    fun encode(state: SavedSessions): String {
        val encoder = Base64.getEncoder()
        return buildString {
            appendLine(HEADER)
            appendLine(CURRENT + (state.currentId ?: -1))
            for (tab in state.tabs) {
                val title = encoder.encodeToString(tab.title.toByteArray(Charsets.UTF_8))
                appendLine("$TAB${tab.id}\t$title")
            }
        }
    }

    fun decode(text: String): SavedSessions {
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.firstOrNull() != HEADER) return SavedSessions(null, emptyList())
        val decoder = Base64.getDecoder()
        var currentId: Int? = null
        val tabs = mutableListOf<SavedTab>()
        for (line in lines.drop(1)) {
            when {
                line.startsWith(CURRENT) -> {
                    val raw = line.removePrefix(CURRENT).toIntOrNull() ?: -1
                    currentId = raw.takeIf { it >= 0 }
                }
                line.startsWith(TAB) -> {
                    val body = line.removePrefix(TAB)
                    val fields = body.split('\t', limit = 2)
                    val id = fields.getOrNull(0)?.toIntOrNull() ?: continue
                    val title = fields.getOrNull(1)
                        ?.let { runCatching { String(decoder.decode(it), Charsets.UTF_8) }.getOrNull() }
                        ?: "Shell $id"
                    tabs += SavedTab(id, title)
                }
            }
        }
        // A dangling currentId must not survive into the restored state.
        val validCurrent = currentId?.takeIf { id -> tabs.any { it.id == id } }
            ?: tabs.lastOrNull()?.id
        return SavedSessions(validCurrent, tabs)
    }
}
