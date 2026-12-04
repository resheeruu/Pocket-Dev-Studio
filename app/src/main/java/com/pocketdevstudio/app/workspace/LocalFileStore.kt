package com.pocketdevstudio.app.workspace

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Local-filesystem workspace store. All paths pass through
 * [PathValidator]; writes are atomic (temp file + rename) and back up
 * the previous version to a hidden `.<name>.bak` sibling first.
 */
class LocalFileStore(private val workspace: Workspace) : WorkspaceFileStore {

    override fun list(relativePath: String): List<WorkspaceFile> {
        val dir = PathValidator.resolve(workspace.rootPath, relativePath)
            ?.takeIf { it.isDirectory } ?: return emptyList()
        val base = relativePath.trim('/')
        return dir.listFiles()
            ?.filter { !it.name.startsWith('.') }
            ?.map { child ->
                WorkspaceFile(
                    path = if (base.isEmpty()) child.name else "$base/${child.name}",
                    name = child.name,
                    isDirectory = child.isDirectory,
                    size = child.length(),
                    modifiedAt = child.lastModified()
                )
            }
            ?.sortedWith(compareByDescending<WorkspaceFile> { it.isDirectory }.thenBy { it.name.lowercase() })
            ?: emptyList()
    }

    override fun read(relativePath: String): String? {
        val file = PathValidator.resolve(workspace.rootPath, relativePath)
            ?.takeIf { it.isFile } ?: return null
        return runCatching { file.readText() }.getOrNull()
    }

    override fun writeAtomic(relativePath: String, content: String): Boolean {
        val target = PathValidator.resolve(workspace.rootPath, relativePath) ?: return false
        if (target.isDirectory) return false
        val parent = target.parentFile ?: return false
        if (!parent.isDirectory && !parent.mkdirs()) return false
        if (target.exists()) {
            val backup = File(parent, ".${target.name}.bak")
            runCatching { backup.writeText(target.readText()) }.getOrElse { return false }
        }
        return atomicWrite(target, content)
    }

    override fun checkpoint(relativePath: String): Boolean {
        val target = PathValidator.resolve(workspace.rootPath, relativePath) ?: return false
        if (!target.exists()) return true // new file: nothing to lose
        if (target.isDirectory) return false
        val backup = File(target.parentFile, ".${target.name}.bak")
        return runCatching { backup.writeText(target.readText()) }.isSuccess
    }

    override fun restore(relativePath: String): Boolean {
        val name = relativePath.substringAfterLast('/')
        if (name.isEmpty()) return false
        val parentRel = relativePath.substringBeforeLast('/', "")
        val parent = PathValidator.resolve(workspace.rootPath, parentRel) ?: return false
        val backup = File(parent, ".$name.bak")
        if (!backup.isFile) return false
        val content = runCatching { backup.readText() }.getOrNull() ?: return false
        return atomicWrite(File(parent, name), content)
    }

    private fun atomicWrite(target: File, content: String): Boolean {
        val tmp = File(target.parentFile, ".${target.name}.tmp")
        return try {
            tmp.writeText(content)
            try {
                Files.move(
                    tmp.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (e: Exception) {
            tmp.delete()
            false
        }
    }
}
