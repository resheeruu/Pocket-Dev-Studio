package com.pocketdevstudio.app.ui.dev

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.server.StaticServer
import com.pocketdevstudio.app.git.GitSecrets
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local static server manager (Phase 7, task 10). Serves a workspace
 * root over loopback HTTP for preview. Server itself lives on the IO
 * thread; UI shows status + URL only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    project: com.pocketdevstudio.app.data.ProjectEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val root = remember(project.path) { resolveRoot(project.path) }

    var server by remember { mutableStateOf<StaticServer?>(null) }
    var port by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("Stopped") }
    var busy by remember { mutableStateOf(false) }

    DisposableEffect(root) {
        onDispose { server?.stop() }
    }

    fun start() {
        val dir = root ?: return
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val s = StaticServer(dir)
                    val bound = s.start(0)
                    server = s
                    port = bound
                    statusText = "Running on port $bound"
                }
            } catch (e: Exception) {
                statusText = "Start failed: ${GitSecrets.redact(e.message ?: "", e.message ?: "").ifEmpty { e.javaClass.simpleName }}"
            } finally {
                busy = false
            }
        }
    }

    fun stop() {
        scope.launch {
            withContext(Dispatchers.IO) { server?.stop(); server = null }
            port = 0
            statusText = "Stopped"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Local server") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (statusText.startsWith("Running")) stop() else start()
                        },
                        enabled = !busy
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Start / stop")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (root == null) {
                Text("No mounted filesystem path for this workspace.")
                return@Column
            }
            Text(
                "Serves ${GitSecrets.describeUrl(root.absolutePath)} over loopback HTTP.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(statusText)
            if (port > 0) {
                Text("http://127.0.0.1:$port/")
                Button(onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("http://127.0.0.1:$port/"))
                    )
                }) { Text("Open in browser") }
            }
            Button(
                onClick = { if (statusText.startsWith("Running")) stop() else start() },
                enabled = !busy
            ) { Text(if (statusText.startsWith("Running")) "Stop" else "Start") }
        }
    }
}

private fun resolveRoot(path: String): File? {
    val treeId = runCatching {
        android.provider.DocumentsContract.getTreeDocumentId(android.net.Uri.parse(path))
    }.getOrNull() ?: return null
    return com.pocketdevstudio.app.git.TreePaths.documentIdToPath(treeId)?.let { File(it) }
}
