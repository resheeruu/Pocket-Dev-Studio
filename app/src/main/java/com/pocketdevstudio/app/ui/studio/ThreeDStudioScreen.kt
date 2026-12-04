package com.pocketdevstudio.app.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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

/** Phase 11: 3D Studio — Initial milestone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeDStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("3D Studio", style = MaterialTheme.typography.titleLarge) },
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
            if (initialPath.isNotBlank()) {
                Text("Path: $initialPath", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "3D scene unavailable in this build.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
