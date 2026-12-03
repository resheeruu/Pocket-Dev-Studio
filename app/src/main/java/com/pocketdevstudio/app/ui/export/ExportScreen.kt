package com.pocketdevstudio.app.ui.export

import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Alignment
import androidx.compose.material3.Button
import androidx.compose.material3.ChooseFilePopup
import androidx.compose.material3.Dialog
import androidx.compose.material3.FilePicker
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icon.Icons
import androidx.compose.material3.icon.filled.Close
import androidx.compose.material3.icon.filled.Download
import androidx.compose.material3.icon.filled.Share
import androidx.compose.material3.icon.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.scope_layout.given
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.editor.EditorTabs
import com.pocketdevstudio.app.ui.screen.AppNavDestination
import com.pocketdevstudio.app.ui.studio.CodeStudioScreen
import kotlin.io.path
import kotlin.io.path.pathFile
import java.io.File

/** Phase 14: Export & Share — final milestone.
 * Provides export options (JSON, preview, share), import/reimport, and project packaging.
 */
@Composable
fun ExportScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(project.id) { DesktopFileStore(context, Uri.parse(project.path)) }
    var showFilePicker by rememberSaveable(project.id) { mutableStateOf(false) }
    var showShareSheet by rememberSaveable(project.id) { mutableStateOf(false) }
    var exportFormat by rememberSaveable(project.id) { mutableStateOf<ExportFormat>(ExportFormat.JSON) }
    var exportedPath by rememberSaveable(project.id) { mutableStateOf<String?>(null) }

    // Export format options
    val formatOptions = listOf<ExportFormat>(
        ExportFormat.JSON,
        ExportFormat.Preview,
        ExportFormat.Bundle
    )

    // Top bar
    if (showFilePicker) {
        DesktopStudioScreen(
            project = project,
            onBack = {
                showFilePicker = false
                showShareSheet = false
            }
        )
        return
    }

    androidx.compose.material3.Scaffold(
        topBar = androidx.compose.material3.TopAppBar(
            title = {
                Text("Export & Share — Initial", style = MaterialTheme.typography.titleLarge)
            },
            actions = {
                Button(
                    onClick = { showFilePicker = true }
                ) {
                    Text("Export")
                }
                Button(
                    onClick = { showShareSheet = true }
                ) {
                    Text("Share")
                }
            }
        )
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // Export options grid
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Export Project",
                    style = MaterialTheme.typography.titleMedium
                )
                // Format selector
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Format: ${exportFormat.name}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            exportFormat = when (exportFormat) {
                                ExportFormat.JSON -> ExportFormat.Preview
                                ExportFormat.Preview -> ExportFormat.Bundle
                                else -> ExportFormat.JSON
                            }
                        }
                    ) {
                        Text("Change")
                    }
                }
                Divider()
                // Export button
                Button(
                    onClick = {
                        // Perform export
                        exportProject(exportFormat)
                    },
                    disabled = exportedPath != null
                ) {
                    Text(
                        if (exportedPath != null) {
                            "Exported: ${kotlin.io.path.pathFile(exportedPath).name}"
                        } else {
                            "Export Project"
                        }
                    )
                }
                if (exportedPath != null) {
                    Text(
                        text = "Saved at: ${exportedPath}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Share section
            if (showShareSheet) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Share Project",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Share via",
                        style = MaterialTheme.typography.bodySmall
                    )
                    // Share options
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(onClick = { /* share JSON */ }) {
                            Text("JSON")
                        }
                        Button(onClick = { /* share preview */ }) {
                            Text("Preview")
                        }
                        Button(onClick = { /* share bundle */ }) {
                            Text("Bundle")
                        }
                    }
                    Button(onClick = { showShareSheet = false }) {
                        Text("Cancel")
                    }
                }
            }
        }
    }

    fun exportFormat(project: ProjectEntity, format: ExportFormat) {
        exportedPath = ""
        when (format) {
            ExportFormat.JSON -> {
                // Export as JSON
                val json = store.exportJson()
                exportedPath = "${project.path}/export.json"
                store.writeBytes(exportedPath, json.toByteArray())
            }
            ExportFormat.Preview -> {
                // Export preview image/html
                exportedPath = "${project.path}/export-preview.html"
                // TODO: generate preview HTML
            }
            ExportFormat.Bundle -> {
                // Export as bundled archive
                exportedPath = "${project.path}/export-bundle.zip"
                // TODO: create bundle archive
            }
        }
    }
}

export enum class ExportFormat {
    JSON,
    Preview,
    Bundle
}