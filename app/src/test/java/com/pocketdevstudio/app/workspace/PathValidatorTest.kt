package com.pocketdevstudio.app.workspace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PathValidatorTest {

    private val root: String = Files.createTempDirectory("pds-root").toString()

    @Test
    fun `resolves nested path inside root`() {
        val resolved = PathValidator.resolve(root, "src/Main.kt")

        assertNotNull(resolved)
        assertEquals(File(File(root), "src/Main.kt").normalize().path, resolved!!.path)
    }

    @Test
    fun `blank path resolves to root`() {
        val resolved = PathValidator.resolve(root, "")

        assertEquals(File(root).normalize().path, resolved!!.path)
    }

    @Test
    fun `rejects parent directory escape`() {
        assertNull(PathValidator.resolve(root, "../evil.txt"))
    }

    @Test
    fun `rejects deep escape through nested segments`() {
        assertNull(PathValidator.resolve(root, "a/../../evil.txt"))
    }

    @Test
    fun `rejects null byte`() {
        val withNull = String(charArrayOf('a', 0.toChar(), 'b'))
        assertNull(PathValidator.resolve(root, withNull))
    }

    @Test
    fun `accepts dot segments that stay inside root`() {
        val resolved = PathValidator.resolve(root, "a/./b")

        assertNotNull(resolved)
        assertEquals(File(File(root), "a/b").normalize().path, resolved!!.path)
    }
}
