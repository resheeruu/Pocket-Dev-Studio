package com.pocketdevstudio.app.ui.workspace

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.workspace.ChangeTracker
import com.pocketdevstudio.app.workspace.SafFileStore
import com.pocketdevstudio.app.workspace.WorkspaceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceBrowserScreen(
    project: ProjectEntity,
    onOpenFile: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(project.id) { SafFileStore(context, Uri.parse(project.path)) }
    val tracker = remember(project.id) { ChangeTracker() }
    var currentPath by remember(project.id) { mutableStateOf("") }
    var files by remember(project.id) { mutableStateOf<List<WorkspaceFile>>(emptyList()) }
    var changedPaths by remember(project.id) { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(project.id, currentPath) {
        val listed = withContext(Dispatchers.IO) { store.list(currentPath) }
        changedPaths = tracker.update(listed)
        files = listed
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (currentPath.isEmpty()) project.name else currentPath.substringAfterLast('/')) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentPath.isEmpty()) onBack()
                        else currentPath = currentPath.substringBeforeLast('/', "")
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (files.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (currentPath.isEmpty()) "Empty workspace" else "Empty folder",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(files, key = { it.path }) { file ->
                    val isChanged = file.path in changedPaths
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (file.isDirectory) currentPath = file.path
                                else onOpenFile(file.path)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (file.isDirectory) Icons.Filled.Folder
                            else Icons.Filled.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = file.name,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (isChanged) {
                            Text(
                                text = "•",
                                color = MaterialTheme.colorScheme.tertiary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
