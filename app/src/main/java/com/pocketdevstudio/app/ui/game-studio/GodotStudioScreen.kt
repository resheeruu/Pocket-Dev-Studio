package com.pocketdevstudio.app.ui.game.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity

/** Godot Studio: project detection, file management, and script editing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GodotStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val status = "Godot Studio is a placeholder in this build."

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Godot Studio", style = MaterialTheme.typography.titleLarge) },
                actions = { Button(onClick = onBack) { Text("Back") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Project: ${project.name}", style = MaterialTheme.typography.titleMedium)
            Text(status, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Project scanning and script editing are not implemented yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (initialPath.isNotBlank()) {
                Text("Path: $initialPath", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {},
                enabled = false
            ) {
                Text("Scan Project")
            }
            if (projectScriptsPlaceholder().isNotEmpty()) {
                Text("Scripts", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

private fun projectScriptsPlaceholder(): List<GodotScript> = emptyList()

data class GodotProject(
    var name: String = "",
    var description: String? = null,
    var version: String = "3.5",
    var mainScript: String = "res://script.gd"
)

data class GodotScript(
    val path: String,
    val name: String
)
