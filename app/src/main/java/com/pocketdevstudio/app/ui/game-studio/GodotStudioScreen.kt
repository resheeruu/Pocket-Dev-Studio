package com.pocketdevstudio.app.ui.game.studio

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.rememberTable
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.editor.EditorTabs
import com.pocketdevstudio.app.ui.screen.AppNavDestination
import com.pocketdevstudio.app.ui.studio.CodeStudioScreen
import com.pocketdevstudio.app.ui.studio.DesignStudioScreen
import com.pocketdevstudio.app.ui.studio.DesktopStudioScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Godot Studio: project detection, file management, and script editing.
 *  Phase 10: Game Studio — Godot track.
 *
 *  Detects Godot project files (.godot/project.godot, project.settings),
 *  provides folder browsing, and supports basic script diagnostics.
 *  Godot Android editor integration requires compatible Termux build.
 */
@Composable
fun GodotStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(project.id) { DesktopFileStore(context, Uri.parse(project.path)) }
    val scope = rememberCoroutineScope()

    var showBrowser by rememberSaveable(project.id) { mutableStateOf(initialPath.isEmpty()) }
    val tabs = rememberSaveable(project.id) { EditorTabs() }
    var tabRevision by rememberSaveable(project.id) { mutableStateOf(0) }
    var buffers by rememberSaveable(project.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var savedTexts by rememberSaveable(project.id) { mutableStateOf<Map<String, String>>(emptyMap()) }

    var findOpen by rememberSaveable(project.id) { mutableStateOf(false) }
    var findQuery by rememberSaveable(project.id) { mutableStateOf("") }
    var matchCase by rememberSaveable(project.id) { mutableStateOf(false) }
    var matchIndex by rememberSaveable(project.id) { mutableStateOf(0) }
    var diagnosticsOpen by rememberSaveable(project.id) { mutableStateOf(false) }

    // Godot project state
    var godotProject by rememberSaveable(project.id) { mutableStateOf<GodotProject?>(null) }
    var projectScripts by rememberSaveable(project.id) { mutableStateOf<List<GodotScript>>(emptyList()) }
    var scriptContent by rememberSaveable(project.id) { mutableStateOf<String>("") }

    // Load project on first entry or deep-link restore
    LaunchedEffect(initialPath) {
        if (initialPath.isNotEmpty()) loadGodotProject(initialPath)
    }

    fun loadGodotProject(path: String) {
        val gdtFile = java.io.File(path, "project.godot")
        if (gdtFile.exists()) {
            val content = String(gdtFile.readBytes()).trimIndent()
            // Parse key-value pairs: "name", "description", "version", "main"
            val fields = content.lines().filter { it.contains("=") }.map { it.split("=", limit = 2) }
            val map = fields.associate { it[0].trim() to it[1].trim() }
            godotProject = GodotProject(
                name = map["name"] ?: "Unknown Project",
                description = map["description"],
                version = map["version"] ?: "3.5",
                mainScript = map["main"] ?: "res://script.gd"
            )
            // Scan scripts folder
            scanScripts(path)
        } else {
            godotProject = null
            projectScripts = emptyList()
        }
    }

    fun scanScripts(basePath: String) {
        val scriptsDir = java.io.File(basePath, "assets/scripts")
        if (scriptsDir.exists() && scriptsDir.isDirectory) {
            val found = scriptsDir.listFiles()
                ?.filter { it.extension == "gd" || it.extension == "gdc" }
                ?.map { GodotScript(path = it.absolutePath, name = it.name) }
                ?: emptyList()
            projectScripts = rememberSaveable(project.id) { found }
        } else {
            projectScripts = emptyList()
        }
    }

    fun onScriptSelect(script: GodotScript) {
        scriptContent = buffers[script.path] ?: ""
        tabRevision++
    }

    fun editScript(script: GodotScript) {
        if (!tabs.open(script.path)) {
            // Handle tab limit
        } else {
            tabRevision++
            loadScriptContent(script.path)
        }
    }

    fun loadScriptContent(path: String) {
        val content = withContext(java.io.File(path).readBytes()) { String(it) }
        buffers = buffers + (path to content)
        savedTexts = savedTexts + (path to content)
    }

    // Detect Godot project from current path
    LaunchedEffect(initialPath) {
        loadGodotProject(initialPath.isEmpty() ? project.path : initialPath)
    }

    if (showBrowser) {
        DesktopStudioScreen(
            project = project,
            onOpenFile = { loadGodotProject(it) },
            onBack = {
                if (tabs.paths.isNotEmpty()) showBrowser = false else onBack()
            }
        )
        return
    }

    Scaffold(
        topBar = { TopAppBar(
            title = { val name = godotProject?.name ?: "Godot Studio"; Text(name) },
            navigationIcon = {
                IconButton(onClick = { showBrowser = true }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Godot Projects")
                }
            },
            actions = {
                IconButton(onClick = {}) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Project")
                }
            }
        )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (godotProject == null) {
                Text(
                    text = "No Godot project detected — select a folder with project.godot",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                // Project info card
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Name: ${godotProject.name}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Version: ${godotProject.version}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (godotProject.description != null) {
                        Text(text = "Description: ${godotProject.description}")
                    }
                    Text(
                        text = "Main script: ${godotProject.mainScript}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Scripts list
                if (projectScripts.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Scripts (${projectScripts.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        projectScripts.sortedBy { it.name }.forEach { script ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                verticalArrangement = Alignment.Start
                            ) {
                                Text(
                                    text = script.name,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                OutlinedTextButton onClick = { onScriptSelect(script) } {
                                    Text("Edit")
                                }
                                OutlinedTextButton onClick = { editScript(script) } {
                                    Text("View")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No scripts found — ensure assets/scripts/ contains .gd files",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** Godot project metadata. */
data class GodotProject(
    var name: String = "",
    var description: String? = null,
    var version: String = "3.5",
    var mainScript: String = "res://script.gd"
) : Cloneable<GodotProject> {
    override fun clone(): GodotProject = GodotProject(
        name = name,
        description = description,
        version = version,
        mainScript = mainScript
    )
}

/** Godot script asset. */
data class GodotScript(
    val path: String,
    val name: String
) : Cloneable<GodotScript> {
    override fun clone(): GodotScript = GodotScript(path = path, name = name)
}