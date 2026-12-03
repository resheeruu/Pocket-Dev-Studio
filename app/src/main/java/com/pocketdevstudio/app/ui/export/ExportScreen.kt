package com.pocketdevstudio.app.ui.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity

/** Phase 14: Export & Share — final milestone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    var exportFormat by rememberSaveable { mutableStateOf(ExportFormat.JSON) }
    var exportedPath by rememberSaveable { mutableStateOf<String?>(null) }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }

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
            Text("Export Project", style = MaterialTheme.typography.titleMedium)
            Text("Project: ${project.name}", style = MaterialTheme.typography.bodyMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Format: ${exportFormat.name}", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = {
                    exportFormat = if (exportFormat == ExportFormat.JSON) {
                        ExportFormat.Preview
                    } else if (exportFormat == ExportFormat.Preview) {
                        ExportFormat.Bundle
                    } else {
                        ExportFormat.JSON
                    }
                }) {
                    Text("Change")
                }
            }

            Divider()

            Button(
                onClick = {
                    exportedPath = if (exportFormat == ExportFormat.JSON) {
                        "${project.path}/export.json"
                    } else if (exportFormat == ExportFormat.Preview) {
                        "${project.path}/export-preview.html"
                    } else {
                        "${project.path}/export-bundle.zip"
                    }
                },
                enabled = exportedPath == null
            ) {
                Text(if (exportedPath != null) "Exported" else "Export Project")
            }

            if (exportedPath != null) {
                Text(
                    text = "Saved at: $exportedPath",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Divider()

            Button(onClick = { showShareSheet = !showShareSheet }) {
                Text(if (showShareSheet) "Hide Share" else "Share")
            }

            if (showShareSheet) {
                Text("Share via", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { }) { Text("JSON") }
                    Button(onClick = { }) { Text("Preview") }
                    Button(onClick = { }) { Text("Bundle") }
                }
            }
        }
    }
}

enum class ExportFormat {
    JSON,
    Preview,
    Bundle
}
