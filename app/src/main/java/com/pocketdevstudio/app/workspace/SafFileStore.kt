package com.pocketdevstudio.app.workspace

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

/**
 * SAF-backed workspace store: operates on a user-picked tree URI.
 * Access is scoped by the OS grant, so path escapes are impossible;
 * we still reject `..`/null bytes because UI-supplied relative paths
 * flow through here. Revoked grants surface as SecurityException and
 * degrade to empty/null results (fail open, never crash the UI).
 */
class SafFileStore(private val context: Context, treeUri: Uri) : WorkspaceFileStore {

    private val resolver = context.contentResolver
    private val tree: DocumentFile? = DocumentFile.fromTreeUri(context, treeUri)

    init {
        runCatching {
            resolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
    }

    override fun list(relativePath: String): List<WorkspaceFile> = runCatching {
        val dir = resolve(relativePath)?.takeIf { it.isDirectory } ?: return emptyList()
        val base = relativePath.trim('/')
        dir.listFiles()
            .filter { !it.name.isNullOrEmpty() && !it.name!!.startsWith('.') }
            .map {
                val name = it.name!!
                WorkspaceFile(
                    path = if (base.isEmpty()) name else "$base/$name",
                    name = name,
                    isDirectory = it.isDirectory,
                    size = it.length(),
                    modifiedAt = it.lastModified()
                )
            }
            .sortedWith(compareByDescending<WorkspaceFile> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }.getOrDefault(emptyList())

    override fun read(relativePath: String): String? = runCatching {
        val file = resolve(relativePath)?.takeIf { it.isFile } ?: return null
        resolver.openInputStream(file.uri)?.use { it.readBytes().decodeToString() }
    }.getOrNull()

    override fun writeAtomic(relativePath: String, content: String): Boolean = runCatching {
        val target = resolve(relativePath) ?: return false
        if (target.isDirectory) return false
        val parent = target.parentFile ?: return false
        val name = target.name ?: return false

        if (target.exists()) {
            val old = read(relativePath) ?: return false
            val backup = parent.findFile(".$name.bak")
                ?: parent.createFile(TEXT_MIME, ".$name.bak") ?: return false
            if (!writeRaw(backup, old)) return false
        }

        val tmp = parent.findFile(".$name.tmp")
            ?: parent.createFile(TEXT_MIME, ".$name.tmp") ?: return false
        if (!writeRaw(tmp, content)) return false

        if (target.exists()) DocumentsContract.deleteDocument(resolver, target.uri)
        DocumentsContract.renameDocument(resolver, tmp.uri, name) != null
    }.getOrDefault(false)

    override fun checkpoint(relativePath: String): Boolean = runCatching {
        val target = resolve(relativePath) ?: return true // new file: nothing to lose
        if (target.isDirectory) return false
        val old = read(relativePath) ?: return false
        val parent = target.parentFile ?: return false
        val name = target.name ?: return false
        val backup = parent.findFile(".$name.bak")
            ?: parent.createFile(TEXT_MIME, ".$name.bak") ?: return false
        writeRaw(backup, old)
    }.getOrDefault(false)

    override fun restore(relativePath: String): Boolean = runCatching {
        val name = relativePath.substringAfterLast('/', "")
        if (name.isEmpty()) return false
        val parentRel = relativePath.substringBeforeLast('/', "")
        val parent = resolve(parentRel)?.takeIf { it.isDirectory } ?: return false
        val backup = parent.findFile(".$name.bak") ?: return false
        val content = resolver.openInputStream(backup.uri)
            ?.use { it.readBytes().decodeToString() } ?: return false
        val target = parent.findFile(name)
            ?: parent.createFile(TEXT_MIME, name) ?: return false
        writeRaw(target, content)
    }.getOrDefault(false)

    private fun writeRaw(file: DocumentFile, content: String): Boolean = runCatching {
        resolver.openOutputStream(file.uri, "wt")?.use {
            it.write(content.toByteArray())
        } != null
    }.getOrDefault(false)

    private fun resolve(relativePath: String): DocumentFile? {
        if (relativePath.contains(0.toChar())) return null
        val root = tree ?: return null
        if (relativePath.isBlank()) return root
        var current = root
        for (segment in relativePath.split('/')) {
            if (segment.isEmpty() || segment == ".") continue
            if (segment == "..") return null
            current = current.findFile(segment) ?: return null
        }
        return current
    }

    private companion object {
        const val TEXT_MIME = "text/plain"
    }
}
