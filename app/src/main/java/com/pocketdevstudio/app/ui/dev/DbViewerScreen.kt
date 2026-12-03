package com.pocketdevstudio.app.ui.dev

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.db.DbService
import com.pocketdevstudio.app.db.DbException
import com.pocketdevstudio.app.db.SqlGuard
import com.pocketdevstudio.app.db.TableData
import com.pocketdevstudio.app.git.GitSecrets
import com.pocketdevstudio.app.git.TreePaths
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Database viewer/editor (Phase 7, task 9) for SQLite files inside a
 * picked workspace. Read path is read-only; write path needs the UI
 * confirm dialog and passes through SqlGuard before reaching SQLite.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DbViewerScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val root = remember(project.path) { resolveRoot(project.path) }

    var dbFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var selected by remember { mutableStateOf<File?>(null) }
    var tables by remember { mutableStateOf<List<String>>(emptyList()) }
    var preview by remember { mutableStateOf<TableData?>(null) }
    var query by remember { mutableStateOf("SELECT * FROM sqlite_master LIMIT 20") }
    var queryError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var confirmWrite by remember { mutableStateOf(false) }
    var queryText by remember { mutableStateOf("") }

    LaunchedEffect(root) {
        dbFiles = root?.let { DbService.listDatabaseFiles(it) } ?: emptyList()
    }

    fun loadTables(path: File) {
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { tables = DbService.listTables(path) }
            } catch (e: Exception) {
                queryError = e.message
            } finally {
                busy = false
            }
        }
    }

    fun runRead() {
        val path = selected ?: return
        val sql = queryText.ifEmpty { query }
        val reason = SqlGuard.validateRead(sql)
        if (reason != null) {
            queryError = reason
            return
        }
        busy = true
        queryError = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val data = DbService.preview(path, firstTable(sql) ?: tables.firstOrNull() ?: return@withContext)
                    preview = data
                }
            } catch (e: Exception) {
                queryError = e.message
            } finally {
                busy = false
            }
        }
    }

    fun runWrite() {
        val path = selected ?: return
        val reason = SqlGuard.validateWrite(queryText)
        if (reason != null) {
            queryError = reason
            return
        }
        busy = true
        queryError = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { DbService.executeWrite(path, queryText) }
                notice = "Write statement executed."
                queryText = ""
            } catch (e: Exception) {
                queryError = e.message
            } finally {
                busy = false
            }
        }
    }

    fun firstTable(sql: String): String? {
        val m = Regex("(?is)\\bfrom\\s+([A-Za-z_][A-Za-z0-9_]*)").find(sql)
        return m?.groupValues?.get(1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Database") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val path = selected ?: return@IconButton
                            loadTables(path)
                        },
                        enabled = !busy && selected != null
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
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

            if (selected == null) {
                Text("SQLite files in workspace:")
                dbFiles.forEach { f ->
                    OutlinedButton(
                        onClick = { selected = f; loadTables(f) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                    ) { Text(f.absolutePath) }
                }
                return@Column
            }

            Text(
                "File: ${GitSecrets.describeUrl(selected.absolutePath)}",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "Tables (${tables.size}):",
                style = MaterialTheme.typography.titleMedium
            )
            if (tables.isEmpty()) {
                Text("No tables found.")
            }
            tables.forEach { t ->
                OutlinedButton(
                    onClick = {
                        val data = DbService.preview(selected, t)
                        preview = data
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) { Text(t) }
            }

            if (preview != null) {
                Text(
                    "Columns: ${preview.columns.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium
                )
                preview.rows.forEach { row ->
                    Text(
                        row.joinToString(" | "),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Rows: ${preview.rows.size}")
            }

            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                label = { Text("Query (SELECT/WITH/PRAGMA/EXPLAIN or guarded write)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                enabled = !busy
            )
            OutlinedButton(
                onClick = { runRead() },
                enabled = !busy
            ) { Text("Run read query") }
            OutlinedButton(
                onClick = { confirmWrite = true },
                enabled = !busy
            ) { Text("Run write (confirmed)") }

            queryError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            notice.ifBlank { }?.let { Text(it) }
        }
    }

    if (confirmWrite && selected != null) {
        AlertDialog(
            onDismissRequest = { confirmWrite = false },
            title = { Text("Run write on database?") },
            text = {
                Text(
                    "This executes one guarded SQL write statement against " +
                        "${GitSecrets.describeUrl(selected.absolutePath)}. Confirm to proceed."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmWrite = false; runWrite() }) { Text("Write") }
            },
            dismissButton = { TextButton(onClick = { confirmWrite = false }) { Text("Cancel") } }
        )
    }
}

private fun resolveRoot(path: String): File? {
    val treeId = runCatching {
        DocumentsContract.getTreeDocumentId(Uri.parse(path))
    }.getOrNull() ?: return null
    return TreePaths.documentIdToPath(treeId)?.let { File(it) }
}
