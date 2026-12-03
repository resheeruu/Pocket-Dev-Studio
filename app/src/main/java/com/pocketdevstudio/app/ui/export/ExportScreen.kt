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
import androidx.compose.ui graphics.Color
import androidx.compose.ui.graphics.Brush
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

/** Phase 14: Export & Share — final milestone.\n *  Provides export options (JSON, preview, share), import/reimport, and project packaging.\n */\n@Composable\nfun ExportScreen(\n    project: ProjectEntity,\n    onBack: () -> Unit\n) {\n    val context = LocalContext.current\n    val store = remember(project.id) { DesktopFileStore(context, Uri.parse(project.path)) }\n    var showFilePicker by rememberSaveable(project.id) { mutableStateOf(false) }\n    var showShareSheet by rememberSaveable(project.id) { mutableStateOf(false) }\n    var exportFormat by rememberSaveable(project.id) { mutableStateOf<ExportFormat>(ExportFormat.JSON) }\n    var exportedPath by rememberSaveable(project.id) { mutableStateOf<String?>(null) }\n\n    // Export format options\n    val formatOptions = listOf<ExportFormat>(
        ExportFormat.JSON,\n        ExportFormat.Preview,\n        ExportFormat.Bundle\n    )\n\n    // Top bar\n    if (showFilePicker) {\n        DesktopStudioScreen(\n            project = project,\n            onBack = {\n                showFilePicker = false\n                showShareSheet = false\n            }\n        )\n        return\n    }\n\n    androidx.compose.material3.Scaffold(\n        topBar = androidx.compose.material3.TopAppBar(\n            title = {\n                Text(\"Export & Share — Initial\", style = MaterialTheme.typography.titleLarge)\n            },\n            actions = {\n                Button(\n                    onClick = { showFilePicker = true }\n                ) {\n                    Text(\"Export\")\n                }\n                Button(\n                    onClick = { showShareSheet = true }\n                ) {\n                    Text(\"Share\")\n                }\n            }\n        )\n    ) { padding ->\n        Box(\n            modifier = Modifier.fillMaxSize().padding(padding)\n        ) {\n            // Export options grid\n            Column(\n                modifier = Modifier.fillMaxWidth().weight(1f),\n                horizontalAlignment = Alignment.Start,\n                verticalArrangement = Arrangement.spacedBy(16.dp)\n            ) {\n                Text(\n                    text = \"Export Project\",\n                    style = MaterialTheme.typography.titleMedium\n                )\n                // Format selector\n                Row(horizontalArrangement = Arrangement.SpaceBetween) {\n                    Text(\n                        text = \"Format: ${exportFormat.name}\",\n                        style = MaterialTheme.typography.bodyMedium\n                    )\n                    Button(\n                        onClick = {\n                            exportFormat = when (exportFormat) {\n                                ExportFormat.JSON -> ExportFormat.Preview\n                                ExportFormat.Preview -> ExportFormat.Bundle\n                                else -> ExportFormat.JSON\n                            }\n                        }\n                    ) {\n                        Text(\"Change\")\n                    }\n                }\n                Divider()\n                // Export button\n                Button(\n                    onClick = {\n                        // Perform export\n                        exportProject(exportFormat)\n                    },\n                    disabled = exportedPath != null\n                ) {\n                    Text(\n                        if (exportedPath != null) {\n                            \"Exported: ${kotlin.io.path.pathFile(exportedPath).name}\"\n                        } else {\n                            \"Export Project\"\n                        }\n                    )\n                }\n                if (exportedPath != null) {\n                    Text(\n                        text = \"Saved at: ${exportedPath}\",\n                        style = MaterialTheme.typography.bodySmall,\n                        color = MaterialTheme.colorScheme.onSurfaceVariant\n                    )\n                }\n            }\n\n            // Share section\n            if (showShareSheet) {\n                Column(\n                    modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),\n                    horizontalAlignment = Alignment.Start,\n                    verticalArrangement = Arrangement.spacedBy(8.dp)\n                ) {\n                    Text(\n                        text = \"Share Project\",\n                        style = MaterialTheme.typography.titleMedium\n                    )\n                    Text(\n                        text = \"Share via\",\n                        style = MaterialTheme.typography.bodySmall\n                    )\n                    // Share options\n                    Row(\n                        modifier = Modifier.fillMaxWidth(),\n                        horizontalArrangement = Arrangement.SpaceEvenly\n                    ) {\n                        Button(onClick = { /* share JSON */ }) {\n                            Text(\"JSON\")\n                        }\n                        Button(onClick = { /* share preview */ }) {\n                            Text(\"Preview\")\n                        }\n                        Button(onClick = { /* share bundle */ }) {\n                            Text(\"Bundle\")\n                        }\n                    }\n                    Button(onClick = { showShareSheet = false }) {\n                        Text(\"Cancel\")\n                    }\n                }\n            }\n        }\n    }\n\n    fun exportFormat(project: ProjectEntity, format: ExportFormat) {\n        exportedPath = \"\"\n        when (format) {\n            ExportFormat.JSON -> {\n                // Export as JSON\n                val json = store.exportJson()\n                exportedPath = \"${project.path}/export.json\"\n                store.writeBytes(exportedPath, json.toByteArray())\n            }\n            ExportFormat.Preview -> {\n                // Export preview image/html\n                exportedPath = \"${project.path}/export-preview.html\"\n                // TODO: generate preview HTML\n            }\n            ExportFormat.Bundle -> {\n                // Export as bundled archive\n                exportedPath = \"${project.path}/export-bundle.zip\"\n                // TODO: create bundle archive\n            }\n        }\n    }\n}\n\nexport enum class ExportFormat {\n    JSON,\n    Preview,\n    Bundle\n}\n