package com.pocketdevstudio.app.workspace

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.nio.file.Files

class LocalFileStoreTest {

    private lateinit var root: java.io.File
    private lateinit var store: LocalFileStore

    @Before
    fun setUp() {
        root = Files.createTempDirectory("pds-store").toFile()
        store = LocalFileStore(Workspace(name = "test", rootPath = root.path))
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `list returns empty for missing folder`() {
        assertTrue(store.list("does-not-exist").isEmpty())
        assertTrue(store.list("").isEmpty())
    }

    @Test
    fun `write creates nested file and parent directories`() {
        val ok = store.writeAtomic("src/deep/Note.kt", "hello")

        assertTrue(ok)
        assertEquals("hello", store.read("src/deep/Note.kt"))
    }

    @Test
    fun `read returns null for missing file`() {
        assertNull(store.read("nope.txt"))
    }

    @Test
    fun `escape path is rejected and nothing written outside root`() {
        val ok = store.writeAtomic("../escaped.txt", "evil")

        assertFalse(ok)
        assertFalse(java.io.File(root.parentFile, "escaped.txt").exists())
    }

    @Test
    fun `second write backs up previous content`() {
        store.writeAtomic("config.json", "v1")
        store.writeAtomic("config.json", "v2")

        assertEquals("v2", store.read("config.json"))
        assertEquals("v1", java.io.File(root, ".config.json.bak").readText())
    }

    @Test
    fun `restore recovers previous content from backup`() {
        store.writeAtomic("config.json", "v1")
        store.writeAtomic("config.json", "v2")

        assertTrue(store.restore("config.json"))

        assertEquals("v1", store.read("config.json"))
    }

    @Test
    fun `restore fails when no backup exists`() {
        assertFalse(store.restore("never-written.txt"))
    }

    @Test
    fun `list hides dotfiles including backups`() {
        store.writeAtomic("a.txt", "1")
        store.writeAtomic("a.txt", "2")

        val names = store.list("").map { it.name }

        assertEquals(listOf("a.txt"), names)
    }

    @Test
    fun `write to directory path returns false`() {
        java.io.File(root, "adir").mkdirs()

        assertFalse(store.writeAtomic("adir", "content"))
    }

    @Test
    fun `checkpoint backs up current content before any write`() {
        store.writeAtomic("config.json", "v1")
        java.io.File(root, ".config.json.bak").delete()

        assertTrue(store.checkpoint("config.json"))

        assertEquals("v1", store.read("config.json"))
        assertEquals("v1", java.io.File(root, ".config.json.bak").readText())
    }

    @Test
    fun `checkpoint treats a missing file as nothing to lose`() {
        assertTrue(store.checkpoint("brand-new.txt"))
        assertFalse(java.io.File(root, ".brand-new.txt.bak").exists())
    }

    @Test
    fun `folders sort before files`() {
        store.writeAtomic("zeta.txt", "1")
        java.io.File(root, "alpha-dir").mkdirs()

        val listed = store.list("")

        assertEquals(listOf("alpha-dir", "zeta.txt"), listed.map { it.name })
        assertTrue(listed[0].isDirectory)
    }
}
