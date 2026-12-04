package com.pocketdevstudio.app.workspace

/**
 * A workspace is a root folder the user authorized. Every file operation
 * in the app must stay inside this boundary.
 */
data class Workspace(val name: String, val rootPath: String)
