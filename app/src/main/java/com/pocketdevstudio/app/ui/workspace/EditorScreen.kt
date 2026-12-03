package com.pocketdevstudio.app.ui.workspace

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.workspace.SafFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    project: ProjectEntity,
    filePath: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(project.id) { SafFileStore(context, Uri.parse(project.path)) }
    var text by remember(project.id, filePath) { mutableStateOf<String?>(null) }
    var original by remember(project.id, filePath) { mutableStateOf("") }

    LaunchedEffect(project.id, filePath) {
        val content = withContext(Dispatchers.IO) { store.read(filePath) }
        original = content ?: ""
        text = content ?: ""
    }

    val current = text
    val dirty = current != null && current != original

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(filePath.substringAfterLast('/')) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        enabled = dirty,
                        onClick = {
                            val snapshot = current ?: return@Button
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    store.writeAtomic(filePath, snapshot)
                                }
                                Toast.makeText(
                                    context,
                                    if (ok) "Saved" else "Save failed",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (ok) original = snapshot
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { padding ->
        when (current) {
            null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            else -> OutlinedTextField(
                value = current,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(8.dp),
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
