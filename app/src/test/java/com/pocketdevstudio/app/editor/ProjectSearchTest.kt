package com.pocketdevstudio.app.editor

import com.pocketdevstudio.app.workspace.WorkspaceFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectSearchTest {

    private fun file(path: String, size: Long = 10, isDir: Boolean = false) =
        WorkspaceFile(
            path = path,
            name = path.substringAfterLast('/'),
            isDirectory = isDir,
            size = size,
            modifiedAt = 0L
        )

    @Test
    fun `finds matches with line numbers and previews`() {
        val files = mapOf(
            "" to listOf(file("src", isDir = true)),
            "src" to listOf(file("src/Main.kt"))
        )
        val content = mapOf("src/Main.kt" to "line one\nneedle here\nline three")

        val hits = ProjectSearch.search(
            list = { dir -> files[dir].orEmpty() },
            read = { path -> content[path] },
            query = "needle",
            matchCase = true
        )

        assertEquals(1, hits.size)
        assertEquals("src/Main.kt", hits[0].path)
        assertEquals(2, hits[0].line)
        assertEquals("needle here", hits[0].preview)
    }

    @Test
    fun `case-insensitive search matches any case`() {
        val content = mapOf("a.txt" to "Hello WORLD")
        val hits = ProjectSearch.search(
            list = { dir -> if (dir.isEmpty()) listOf(file("a.txt")) else emptyList() },
            read = { path -> content[path] },
            query = "world",
            matchCase = false
        )
        assertEquals(1, hits.size)
    }

    @Test
    fun `empty query returns nothing`() {
        val hits = ProjectSearch.search(
            list = { emptyList() },
            read = { null },
            query = "",
            matchCase = true
        )
        assertTrue(hits.isEmpty())
    }

    @Test
    fun `files over the size cap are skipped`() {
        val big = file("big.log", size = ProjectSearch.MAX_FILE_BYTES.toLong() + 1)
        val hits = ProjectSearch.search(
            list = { dir -> if (dir.isEmpty()) listOf(big) else emptyList() },
            read = { error("must not read oversized file") },
            query = "x",
            matchCase = true
        )
        assertTrue(hits.isEmpty())
    }

    @Test
    fun `walk stops at the depth cap`() {
        // Tree deeper than MAX_DEPTH; only the deepest level holds a real
        // file, so a single read proves the cap was breached.
        val depth = ProjectSearch.MAX_DEPTH + 3
        val tree: Map<String, List<WorkspaceFile>> = buildMap {
            for (level in 0 until depth) {
                val dir = (0 until level).joinToString("/") { "d$it" }
                val child = if (dir.isEmpty()) "d0" else "$dir/d${level + 1}"
                put(dir, listOf(file(child, isDir = level + 1 < depth)))
            }
        }
        var reads = 0
        ProjectSearch.search(
            list = { dir -> tree[dir].orEmpty() },
            read = { reads++; null },
            query = "x",
            matchCase = true
        )
        assertEquals("depth cap must prevent reaching the deepest file", 0, reads)
    }

    @Test
    fun `unreadable file (null) is skipped without failing`() {
        val hits = ProjectSearch.search(
            list = { dir -> if (dir.isEmpty()) listOf(file("x.txt")) else emptyList() },
            read = { null },
            query = "x",
            matchCase = true
        )
        assertTrue(hits.isEmpty())
    }
}
