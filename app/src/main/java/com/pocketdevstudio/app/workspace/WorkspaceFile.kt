package com.pocketdevstudio.app.workspace

/** A file or directory inside a workspace, with a workspace-relative path. */
data class WorkspaceFile(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val modifiedAt: Long
)
