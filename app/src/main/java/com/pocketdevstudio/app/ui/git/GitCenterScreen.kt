package com.pocketdevstudio.app.ui.git

import android.content.Context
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.devapi.ApiClient
import com.pocketdevstudio.app.devapi.ApiHeader
import com.pocketdevstudio.app.devapi.ApiRequestSpec
import com.pocketdevstudio.app.git.GitBranchInfo
import com.pocketdevstudio.app.git.GitCredentials
import com.pocketdevstudio.app.git.GitFileStatus
import com.pocketdevstudio.app.git.GitLogEntry
import com.pocketdevstudio.app.git.GitRemoteInfo
import com.pocketdevstudio.app.git.GitSecrets
import com.pocketdevstudio.app.git.GitService
import com.pocketdevstudio.app.git.TreePaths
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS = "git_credentials"
private const val KEY_GIT_USER = "username"
private const val KEY_GIT_TOKEN = "token"

/**
 * Git surface of the Developer Center (Phase 7, tasks 1-6).
 *
 * All Git work runs on Dispatchers.IO against a resolved filesystem
 * path; credentials live in SharedPreferences, are masked in the UI,
 * and pass through GitSecrets.redact before any error is shown.
 * Push is gated behind an explicit confirmation dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitCenterScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    val root = remember(project.path) { resolveRoot(project.path) }

    var hasRepo by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errorLine by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }

    var status by remember { mutableStateOf<List<GitFileStatus>>(emptyList()) }
    var branches by remember { mutableStateOf<List<GitBranchInfo>>(emptyList()) }
    var log by remember { mutableStateOf<List<GitLogEntry>>(emptyList()) }
    var remotes by remember { mutableStateOf<List<GitRemoteInfo>>(emptyList()) }
    var diffUnstaged by remember { mutableStateOf("") }
    var diffStaged by remember { mutableStateOf("") }
    var showStagedDiff by remember { mutableStateOf(false) }

    var commitMessage by remember { mutableStateOf("") }
    var newBranch by remember { mutableStateOf("") }
    var remoteName by remember { mutableStateOf("origin") }
    var remoteUrl by remember { mutableStateOf("") }
    var gitUser by remember { mutableStateOf(prefs.getString(KEY_GIT_USER, "") ?: "") }
    var gitToken by remember { mutableStateOf(prefs.getString(KEY_GIT_TOKEN, "") ?: "") }
    var confirmPush by remember { mutableStateOf(false) }

    var githubLogin by remember { mutableStateOf<String?>(null) }
    var githubError by remember { mutableStateOf<String?>(null) }
    var githubBusy by remember { mutableStateOf(false) }

    fun checkGithub() {
        val token = gitToken
        githubBusy = true
        githubError = null
        githubLogin = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val res = ApiClient.execute(
                        ApiRequestSpec(
                            method = "GET",
                            url = "https://api.github.com/user",
                            headers = if (token.isBlank()) emptyList() else listOf(ApiHeader("Authorization", "token $token")),
                            body = ""
                        )
                    )
                    if (res.status == 200) {
                        githubLogin = Regex("\"login\"\\s*:\\s*\"([^\"]+)\"").find(res.body)?.groupValues?.get(1)
                    } else {
                        githubError = "GitHub returned HTTP ${res.status}"
                    }
                }
            } catch (e: Exception) {
                githubError = e.message
            } finally {
                githubBusy = false
            }
        }
    }

    // Runs on the caller's IO context; reloads every read model.
    suspend fun reload() {
        val dir = root ?: return
        hasRepo = GitService.isRepository(dir)
        if (hasRepo) {
            status = GitService.status(dir)
            branches = GitService.branches(dir)
            log = GitService.log(dir, 30)
            remotes = GitService.remotes(dir)
            diffUnstaged = GitService.diff(dir, cached = false)
            diffStaged = GitService.diff(dir, cached = true)
        }
    }

    fun runOp(failurePrefix: String, op: suspend () -> Unit) {
        busy = true
        errorLine = ""
        notice = ""
        scope.launch {
            try {
                withContext(Dispatchers.IO) { op() }
            } catch (e: Exception) {
                errorLine = "$failurePrefix: " +
                    GitSecrets.redact(e.message ?: e.javaClass.simpleName, gitToken)
            } finally {
                busy = false
            }
        }
    }

    fun refresh() = runOp("Refresh failed") { reload() }

    LaunchedEffect(root) { refresh() }

    fun credentials(): GitCredentials? =
        if (gitToken.isBlank()) null else GitCredentials(gitUser.ifBlank { "x" }, gitToken)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Git") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { refresh() }, enabled = !busy && root != null) {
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
                Text(
                    "This workspace is served by a documents/cloud provider with no " +
                        "mounted filesystem path, so in-process Git cannot operate on it. " +
                        "Pick a folder under internal or SD-card storage to use Git.",
                    style = MaterialTheme.typography.bodyMedium
                )
                return@Column
            }

            if (!hasRepo) {
                SectionTitle("Repository")
                Text(
                    "No Git repository in ${GitSecrets.describeUrl(root.path)}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        runOp("Init failed") {
                            GitService.initOrOpen(root)
                            reload()
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Initialize repository") }
                StatusBlock(busy, notice, errorLine)
                return@Column
            }

            val currentBranch = branches.firstOrNull { it.current }?.name ?: "—"
            SectionTitle("Branch: $currentBranch")

            SectionTitle("Changes")
            if (status.isEmpty()) {
                Text("Working tree clean.", style = MaterialTheme.typography.bodyMedium)
            }
            status.forEach { s -> StatusRow(s) }
            Row(modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton(
                    onClick = {
                        runOp("Stage failed") {
                            GitService.stageAll(root)
                            reload()
                        }
                    },
                    enabled = !busy
                ) { Text("Stage all") }
                OutlinedButton(
                    onClick = {
                        runOp("Unstage failed") {
                            GitService.unstageAll(root)
                            reload()
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("Unstage all") }
            }

            SectionTitle("Diff")
            Row {
                FilterChip(
                    selected = !showStagedDiff,
                    onClick = { showStagedDiff = false },
                    label = { Text("Working tree") },
                    modifier = Modifier.padding(end = 6.dp)
                )
                FilterChip(
                    selected = showStagedDiff,
                    onClick = { showStagedDiff = true },
                    label = { Text("Staged") }
                )
            }
            MonoBlock(if (showStagedDiff) diffStaged else diffUnstaged, "(no diff)")

            SectionTitle("Commit")
            OutlinedTextField(
                value = commitMessage,
                onValueChange = { commitMessage = it },
                label = { Text("Commit message") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                enabled = !busy
            )
            val canCommit = status.any { it.state == "staged" || it.state == "deleted" }
            Button(
                onClick = {
                    runOp("Commit failed") {
                        GitService.commit(root, commitMessage.trim())
                        commitMessage = ""
                        reload()
                    }
                },
                enabled = !busy && canCommit && commitMessage.isNotBlank(),
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("Commit") }

            SectionTitle("Branches")
            Row(modifier = Modifier.padding(top = 4.dp)) {
                OutlinedTextField(
                    value = newBranch,
                    onValueChange = { newBranch = it },
                    label = { Text("New branch") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !busy
                )
                Button(
                    onClick = {
                        runOp("Create branch failed") {
                            GitService.createBranch(root, newBranch.trim())
                            newBranch = ""
                            reload()
                        }
                    },
                    enabled = !busy && newBranch.isNotBlank(),
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("Create") }
            }
            Row(modifier = Modifier.padding(top = 4.dp)) {
                branches.forEach { b ->
                    FilterChip(
                        selected = b.current,
                        onClick = {
                            if (!b.current) {
                                runOp("Checkout failed") {
                                    GitService.checkout(root, b.name)
                                    reload()
                                }
                            }
                        },
                        label = { Text(b.name) },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            SectionTitle("History")
            if (log.isEmpty()) {
                Text("No commits yet.", style = MaterialTheme.typography.bodyMedium)
            }
            log.forEach { entry ->
                Text(
                    "${entry.hash}  ${entry.author}  ${entry.subject}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            SectionTitle("Remote")
            if (remotes.isEmpty()) {
                Text("No remote configured.", style = MaterialTheme.typography.bodyMedium)
            }
            remotes.forEach { r ->
                Text(
                    "${r.name} → ${GitSecrets.describeUrl(r.uris.firstOrNull() ?: "")}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            OutlinedTextField(
                value = remoteName,
                onValueChange = { remoteName = it },
                label = { Text("Remote name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !busy
            )
            OutlinedTextField(
                value = remoteUrl,
                onValueChange = { remoteUrl = it },
                label = { Text("Remote URL (https)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = true,
                enabled = !busy
            )
            Row(modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton(
                    onClick = {
                        runOp("Save remote failed") {
                            GitService.setRemote(root, remoteName.trim(), remoteUrl.trim())
                            remoteUrl = ""
                            reload()
                        }
                    },
                    enabled = !busy && remoteName.isNotBlank() && remoteUrl.isNotBlank()
                ) { Text("Save remote") }
                OutlinedButton(
                    onClick = {
                        runOp("Pull failed") {
                            GitService.pull(root, credentials())
                            reload()
                        }
                    },
                    enabled = !busy
                ) { Text("Pull") }
                Button(
                    onClick = { confirmPush = true },
                    enabled = !busy && remotes.any { it.name == remoteName.trim() },
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("Push…") }
            }

            SectionTitle("GitHub")
            Button(
                onClick = { checkGithub() },
                enabled = !busy && gitToken.isNotBlank() && !githubBusy
            ) { Text("Check GitHub account") }
            if (githubBusy) {
                Text("Checking GitHub account…")
            }
            githubLogin?.let { Text("Signed in as $it (token accepted).") }
            githubError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            SectionTitle("Credentials")
            OutlinedTextField(
                value = gitUser,
                onValueChange = {
                    gitUser = it
                    prefs.edit().putString(KEY_GIT_USER, it).apply()
                },
                label = { Text("Username") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = gitToken,
                onValueChange = {
                    gitToken = it
                    prefs.edit().putString(KEY_GIT_TOKEN, it).apply()
                },
                label = { Text("Token / password") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Text(
                "Stored on this device only. Never logged; errors are redacted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            StatusBlock(busy, notice, errorLine)
        }
    }

    if (confirmPush && root != null) {
        val targetUrl = remotes.firstOrNull { it.name == remoteName.trim() }
            ?.uris?.firstOrNull() ?: remoteUrl
        AlertDialog(
            onDismissRequest = { confirmPush = false },
            title = { Text("Push to ${remoteName.trim()}?") },
            text = {
                Text(
                    "This publishes local commits to ${GitSecrets.describeUrl(targetUrl)}. " +
                        "Push requires your explicit approval."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPush = false
                    runOp("Push failed") {
                        notice = GitService.push(root, remoteName.trim(), credentials())
                        reload()
                    }
                }) { Text("Push") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPush = false }) { Text("Cancel") }
            }
        )
    }
}

private fun resolveRoot(path: String): File? {
    val treeId = runCatching {
        DocumentsContract.getTreeDocumentId(Uri.parse(path))
    }.getOrNull() ?: return null
    return TreePaths.documentIdToPath(treeId)?.let { File(it) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun StatusRow(s: GitFileStatus) {
    val color = if (s.state == "conflict") {
                    MaterialTheme.colorScheme.error
                } else if (s.state == "staged") {
                    Color(0xFF2E7D32)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
    Row(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            s.state.uppercase(),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            s.path,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun MonoBlock(text: String, emptyLabel: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text.ifBlank { emptyLabel },
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
private fun StatusBlock(busy: Boolean, notice: String, errorLine: String) {
    if (busy) {
        StatusLine("Working…", MaterialTheme.colorScheme.primary)
    }
    if (notice.isNotBlank()) {
        StatusLine(notice, Color(0xFF2E7D32))
    }
    if (errorLine.isNotBlank()) {
        StatusLine(errorLine, MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun StatusLine(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier.padding(top = 8.dp)
    )
}
