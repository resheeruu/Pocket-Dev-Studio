package com.pocketdevstudio.app.git

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GitServiceTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var repo: File

    @Before
    fun setUp() {
        repo = tmp.newFolder("repo")
    }

    @Test
    fun `initOrOpen creates a repository and is idempotent`() {
        assertFalse(GitService.isRepository(repo))
        GitService.initOrOpen(repo)
        assertTrue(GitService.isRepository(repo))
        GitService.initOrOpen(repo) // second call must not throw
    }

    @Test
    fun `status reports untracked then staged then committed`() {
        GitService.initOrOpen(repo)
        File(repo, "hello.txt").writeText("hi\n")

        var status = GitService.status(repo)
        assertTrue(status.any { it.path == "hello.txt" && it.state == "untracked" })

        GitService.stageAll(repo)
        status = GitService.status(repo)
        assertTrue(status.any { it.path == "hello.txt" && it.state == "staged" })

        val hash = GitService.commit(repo, "add hello")
        assertEquals(40, hash.length)
        assertTrue(GitService.status(repo).isEmpty())
    }

    @Test
    fun `diff shows added content and log shows the commit`() {
        GitService.initOrOpen(repo)
        File(repo, "a.txt").writeText("line1\n")
        GitService.stageAll(repo)
        GitService.commit(repo, "first")

        File(repo, "a.txt").writeText("line1\nline2\n")
        val diff = GitService.diff(repo)
        assertTrue(diff.contains("+line2"))

        val log = GitService.log(repo)
        assertEquals(1, log.size)
        assertEquals("first", log[0].subject)
        assertEquals(8, log[0].hash.length)
    }

    @Test
    fun `staged diff is separate from working tree diff`() {
        GitService.initOrOpen(repo)
        File(repo, "b.txt").writeText("one\n")
        GitService.stageAll(repo)
        GitService.commit(repo, "base")

        File(repo, "b.txt").writeText("one\ntwo\n")
        // Not staged yet: working-tree diff sees it, cached diff does not.
        assertTrue(GitService.diff(repo).contains("+two"))
        assertEquals("", GitService.diff(repo, cached = true))

        GitService.stageAll(repo)
        assertTrue(GitService.diff(repo, cached = true).contains("+two"))
    }

    @Test
    fun `branch create and checkout switch current`() {
        GitService.initOrOpen(repo)
        File(repo, "c.txt").writeText("x\n")
        GitService.stageAll(repo)
        GitService.commit(repo, "base")

        GitService.createBranch(repo, "feature-x")
        val names = GitService.branches(repo).map { it.name }
        assertTrue(names.contains("feature-x"))
        assertTrue(names.contains("main") || names.contains("master"))

        GitService.checkout(repo, "feature-x")
        val current = GitService.branches(repo).filter { it.current }.map { it.name }
        assertEquals(listOf("feature-x"), current)
    }

    @Test
    fun `unstageAll clears the index after a commit exists`() {
        GitService.initOrOpen(repo)
        File(repo, "d.txt").writeText("d\n")
        GitService.stageAll(repo)
        GitService.commit(repo, "base")

        File(repo, "d.txt").writeText("d\nchanged\n")
        GitService.stageAll(repo)
        assertTrue(GitService.status(repo).any { it.state == "staged" })

        GitService.unstageAll(repo)
        val status = GitService.status(repo)
        assertFalse(status.any { it.state == "staged" })
        assertTrue(status.any { it.path == "d.txt" && it.state == "modified" })
    }

    @Test
    fun `setRemote adds and replaces without duplicating`() {
        GitService.initOrOpen(repo)
        GitService.setRemote(repo, "origin", "https://example.com/a.git")
        GitService.setRemote(repo, "origin", "https://example.com/b.git")

        val remotes = GitService.remotes(repo)
        assertEquals(1, remotes.size)
        assertEquals(listOf("https://example.com/b.git"), remotes[0].uris)
    }

    @Test
    fun `status on a non-repo throws GitException`() {
        val plain = tmp.newFolder("plain")
        try {
            GitService.status(plain)
            throw AssertionError("expected GitException")
        } catch (e: GitException) {
            assertTrue(e.message!!.contains("Not a git repository"))
        }
    }

    @Test
    fun `commit with blank message is rejected`() {
        GitService.initOrOpen(repo)
        File(repo, "e.txt").writeText("e\n")
        GitService.stageAll(repo)
        try {
            GitService.commit(repo, "  ")
            throw AssertionError("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("blank"))
        }
    }
}
