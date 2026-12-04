package com.pocketdevstudio.app.ui.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity

/**
 * Export & Share placeholder. No export is written and no share intent is
 * sent in this build; every control is disabled and the screen says so.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export & Share", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    Button(onClick = onBack) { Text("Back") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Export unavailable in this build.", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Export and share are not implemented yet. Nothing is written to " +
                    "the workspace and nothing is shared.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Project: ${project.name}", style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider()

            Button(onClick = {}, enabled = false) { Text("Export Project") }
            Button(onClick = {}, enabled = false) { Text("Share") }
        }
    }
}
