package com.pocketdevstudio.app.ui.screens

import android.content.Intent
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketdevstudio.app.PocketApp
import com.pocketdevstudio.app.ui.dashboard.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    onOpenRun: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenAi: (Long) -> Unit,
    onOpenGit: (Long) -> Unit,
    onOpenApi: () -> Unit,
    onOpenDb: (Long) -> Unit,
    onOpenServer: (Long) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketApp
    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(app.projectRepository)
    )
    val projects by viewModel.projects.collectAsState()

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val name = runCatching {
            val treeId = DocumentsContract.getTreeDocumentId(uri)
            treeId.substringAfterLast(':').ifEmpty { treeId }
        }.getOrDefault("Workspace")
        viewModel.addProject(name, uri.toString())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pocket Dev Studio") },
                actions = {
                    IconButton(onClick = onOpenTerminal) {
                        Icon(Icons.Filled.Terminal, contentDescription = "Terminal Studio")
                    }
                    IconButton(onClick = onOpenRun) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run command")
                    }
                    IconButton(onClick = onOpenApi) {
                        Icon(Icons.Filled.Http, contentDescription = "API requests")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { folderPicker.launch(null) }) {
                Icon(Icons.Filled.Add, contentDescription = "Add workspace folder")
            }
        }
    ) { padding ->
        if (projects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No projects yet.\nTap + to pick a workspace folder.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(projects, key = { it.id }) { project ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .clickable { onOpenProject(project.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = project.name,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { onOpenGit(project.id) }) {
                                Icon(
                                    Icons.Filled.History,
                                    contentDescription = "Git"
                                )
                            }
                            IconButton(onClick = { onOpenAi(project.id) }) {
                                Icon(
                                    Icons.Filled.SmartToy,
                                    contentDescription = "AI Command Center"
                                )
                            }
                            IconButton(onClick = { onOpenDb(project.id) }) {
                                Icon(
                                    Icons.Filled.List,
                                    contentDescription = "Database"
                                )
                            }
                            IconButton(onClick = { onOpenServer(project.id) }) {
                                Icon(
                                    Icons.Filled.Dns,
                                    contentDescription = "Server"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
