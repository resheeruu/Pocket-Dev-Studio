package com.pocketdevstudio.app.git

import java.io.ByteArrayOutputStream
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.ResetCommand.ResetType
import org.eclipse.jgit.diff.DiffEntry
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.dircache.DirCacheIterator
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.treewalk.AbstractTreeIterator
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import org.eclipse.jgit.treewalk.FileTreeIterator
import org.eclipse.jgit.transport.PushResult
import org.eclipse.jgit.transport.RemoteConfig
import org.eclipse.jgit.transport.URIish
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.api.errors.TransportException

data class GitFileStatus(val path: String, val state: String)

data class GitLogEntry(
    val hash: String,
    val author: String,
    val whenMs: Long,
    val subject: String
)

data class GitBranchInfo(val name: String, val current: Boolean)

data class GitRemoteInfo(val name: String, val uris: List<String>)

data class GitCredentials(val username: String, val secret: String)

class GitException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * In-process Git over JGit (Phase 7, tasks 1-5). Every operation is
 * blocking — callers run it on Dispatchers.IO. Repositories are opened
 * and closed per call, so no handle leaks when a screen rotates.
 */
object GitService {

    private const val FALLBACK_NAME = "Pocket Dev Studio"
    private const val FALLBACK_EMAIL = "pocketdevstudio@local"
    private const val MAX_DIFF_CHARS = 50_000

    fun isRepository(root: File): Boolean =
        runCatching { withRepo(root) { true } }.getOrDefault(false)

    /** Open an existing repo (searches upward) or initialize one. */
    fun initOrOpen(root: File) {
        withRepo(root, createIfMissing = true) { git ->
            git.status().call() // touch the repo so failures surface here
        }
    }

    fun status(root: File): List<GitFileStatus> = withRepo(root) { git ->
        val s = git.status().call()
        val result = mutableListOf<GitFileStatus>()
        s.untracked.forEach { result += GitFileStatus(it, "untracked") }
        diffEntries(git, cached = true).forEach { result += GitFileStatus(it.newPath, "staged") }
        diffEntries(git, cached = false).forEach { result += GitFileStatus(it.newPath, "modified") }
        s.removed.forEach { result += GitFileStatus(it, "deleted") }
        s.missing.forEach { result += GitFileStatus(it, "missing") }
        s.conflicting.forEach { result += GitFileStatus(it, "conflict") }
        result
    }

    /** Unified diff: HEAD vs worktree, or HEAD vs index when [cached]. */
    fun diff(root: File, cached: Boolean = false): String = withRepo(root) { git ->
        val entries = diffEntries(git, cached)
        if (entries.isEmpty()) return@withRepo ""
        val out = ByteArrayOutputStream()
        DiffFormatter(out).use { formatter ->
            formatter.setRepository(git.repository)
            formatter.setContext(3)
            entries.forEach { formatter.format(it) }
        }
        val text = out.toString(Charsets.UTF_8)
        if (text.length <= MAX_DIFF_CHARS) text
        else text.take(MAX_DIFF_CHARS) + "\n… (diff truncated)"
    }

    private fun diffEntries(git: Git, cached: Boolean): List<DiffEntry> {
        val headTree = git.repository.resolve("HEAD^{tree}") ?: return emptyList()
        val parser = CanonicalTreeParser()
        parser.reset(git.repository.newObjectReader(), headTree)
        val oldTree: AbstractTreeIterator = parser
        val newTree: AbstractTreeIterator = if (cached) {
            DirCacheIterator(git.repository.readDirCache())
        } else {
            FileTreeIterator(git.repository)
        }
        return git.diff().setOldTree(oldTree).setNewTree(newTree).call()
    }

    fun log(root: File, limit: Int = 50): List<GitLogEntry> = withRepo(root) { git ->
        git.log().setMaxCount(limit).call().map { c ->
            GitLogEntry(
                hash = c.name.take(8),
                author = c.authorIdent.name,
                whenMs = c.authorIdent.`when`.time,
                subject = c.shortMessage
            )
        }
    }

    fun branches(root: File): List<GitBranchInfo> = withRepo(root) { git ->
        val current = runCatching { git.repository.branch }.getOrNull()
        git.branchList().call().map { ref ->
            val name = Repository.shortenRefName(ref.name)
            GitBranchInfo(name, name == current)
        }
    }

    fun createBranch(root: File, name: String) {
        require(name.isNotBlank()) { "Branch name is blank" }
        withRepo(root) { git -> git.branchCreate().setName(name).call() }
    }

    fun checkout(root: File, name: String) {
        withRepo(root) { git -> git.checkout().setName(name).call() }
    }

    fun stageAll(root: File) {
        withRepo(root) { git ->
            git.add().addFilepattern(".").setUpdate(true).call()
            git.add().addFilepattern(".").call()
        }
    }

    fun unstageAll(root: File) {
        withRepo(root) { git ->
            // Nothing to unstage before the first commit.
            if (git.repository.resolve("HEAD") != null) {
                git.reset().setMode(ResetType.MIXED).call()
            }
        }
    }

    fun commit(root: File, message: String): String = withRepo(root) { git ->
        require(message.isNotBlank()) { "Commit message is blank" }
        val config = git.repository.config
        val name = config.getString("user", "name", null) ?: FALLBACK_NAME
        val email = config.getString("user", "email", null) ?: FALLBACK_EMAIL
        val who = PersonIdent(name, email)
        git.commit()
            .setAuthor(who)
            .setCommitter(who)
            .setMessage(message)
            .call()
            .name
    }

    fun remotes(root: File): List<GitRemoteInfo> = withRepo(root) { git ->
        git.remoteList().call().map { r: RemoteConfig ->
            GitRemoteInfo(r.name, r.getURIs().map { it.toString() })
        }
    }

    fun setRemote(root: File, name: String, url: String) {
        require(name.isNotBlank() && url.isNotBlank()) { "Remote name/URL is blank" }
        withRepo(root) { git ->
            if (git.remoteList().call().any { it.name == name }) {
                git.remoteRemove().setRemoteName(name).call()
            }
            git.remoteAdd().setName(name).setUri(URIish(url)).call()
        }
    }

    /** Explicit user action — the UI confirms before calling this. */
    fun push(root: File, remote: String, credentials: GitCredentials?): String =
        withRepo(root) { git ->
            var cmd = git.push().setRemote(remote)
            if (credentials != null && credentials.secret.isNotBlank()) {
                cmd = cmd.setCredentialsProvider(
                    UsernamePasswordCredentialsProvider(
                        credentials.username,
                        credentials.secret
                    )
                )
            }
            val results: Iterable<PushResult> = try {
                cmd.call()
            } catch (e: TransportException) {
                throw GitException(
                    GitSecrets.redact(e.message ?: "Push failed", credentials?.secret ?: ""),
                    e
                )
            }
            results.joinToString("\n") { r ->
                r.remoteUpdates.joinToString("; ") { u ->
                    "${u.remoteName} ${u.status}"
                }
            }.ifEmpty { "Pushed to $remote" }
        }

    fun pull(root: File, credentials: GitCredentials?): String = withRepo(root) { git ->
        var cmd = git.pull()
        if (credentials != null && credentials.secret.isNotBlank()) {
            cmd = cmd.setCredentialsProvider(
                UsernamePasswordCredentialsProvider(
                    credentials.username,
                    credentials.secret
                )
            )
        }
        try {
            val result = cmd.call()
            if (result.isSuccessful) "Pull OK" else "Pull finished with conflicts"
        } catch (e: TransportException) {
            throw GitException(
                GitSecrets.redact(e.message ?: "Pull failed", credentials?.secret ?: ""),
                e
            )
        }
    }

    private fun <T> withRepo(
        root: File,
        createIfMissing: Boolean = false,
        block: (Git) -> T
    ): T {
        val builder = FileRepositoryBuilder().findGitDir(root)
        if (builder.gitDir == null) {
            if (!createIfMissing) throw GitException("Not a git repository: $root")
            return Git.init().setDirectory(root).call().use { block(it) }
        }
        return Git(builder.build()).use { block(it) }
    }
}
