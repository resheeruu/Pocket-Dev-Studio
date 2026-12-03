package com.pocketdevstudio.app.ui.ai

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.pocketdevstudio.app.ai.AiPlan
import com.pocketdevstudio.app.ai.AgentRole
import com.pocketdevstudio.app.ai.ChatMessage
import com.pocketdevstudio.app.ai.ChatProvider
import com.pocketdevstudio.app.ai.DiffFormat
import com.pocketdevstudio.app.ai.OpenAiCompatProvider
import com.pocketdevstudio.app.ai.PermissionGateway
import com.pocketdevstudio.app.ai.ProviderReply
import com.pocketdevstudio.app.ai.SafFileChangeApplier
import com.pocketdevstudio.app.ai.TaskSession
import com.pocketdevstudio.app.ai.TermuxCommandRunner
import com.pocketdevstudio.app.ai.Verdict
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.workspace.SafFileStore
import kotlinx.coroutines.launch

private const val PREFS = "ai_command_center"
private const val KEY_BASE_URL = "base_url"
private const val KEY_API_KEY = "api_key"
private const val KEY_MODEL = "model"

private const val DEFAULT_BASE_URL = "https://api.openai.com/v1"
private const val DEFAULT_MODEL = "gpt-4o-mini"

/**
 * AI Command Center (Phase 6): natural-language task -> judged plan ->
 * explicit approval -> supervised execution with real evidence.
 *
 * The session judges every item through PermissionGateway BEFORE this
 * screen shows Approve, so a BLOCK plan never offers an execute button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandCenterScreen(
    project: ProjectEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val store = remember(project.id) { SafFileStore(context, Uri.parse(project.path)) }

    var baseUrl by remember {
        mutableStateOf(prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL)
    }
    var apiKey by remember { mutableStateOf(prefs.getString(KEY_API_KEY, "") ?: "") }
    var model by remember {
        mutableStateOf(prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL)
    }
    var showConfig by remember { mutableStateOf(apiKey.isEmpty()) }

    var task by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AgentRole.ARCHITECT) }
    var busy by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(TaskSession.Phase.IDLE) }
    var plan by remember { mutableStateOf<AiPlan?>(null) }
    var statusLine by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()

    // Config reads happen at call time, so edits apply to the next
    // submit without rebuilding the session (usage/evidence survive).
    val session = remember(project.id) {
        val dynamicProvider = object : ChatProvider {
            override suspend fun complete(messages: List<ChatMessage>): ProviderReply =
                OpenAiCompatProvider(
                    baseUrl.trim().ifEmpty { DEFAULT_BASE_URL },
                    apiKey.trim(),
                    model.trim().ifEmpty { DEFAULT_MODEL }
                ).complete(messages)
        }
        TaskSession(
            provider = dynamicProvider,
            runner = TermuxCommandRunner(context),
            applier = SafFileChangeApplier(store)
        )
    }

    fun persistConfig() {
        prefs.edit()
            .putString(KEY_BASE_URL, baseUrl.trim())
            .putString(KEY_API_KEY, apiKey.trim())
            .putString(KEY_MODEL, model.trim())
            .apply()
    }

    fun refresh() {
        phase = session.phase
        plan = session.plan
        revision++
    }

    fun submit() {
        persistConfig()
        busy = true
        statusLine = ""
        refresh()
        scope.launch {
            try {
                session.submit(task.trim(), role)
                if (session.phase == TaskSession.Phase.BLOCKED) {
                    statusLine = session.lastError ?: "Plan blocked"
                } else if (session.phase == TaskSession.Phase.AWAITING_APPROVAL) {
                    statusLine = "Plan ready — review and approve."
                } else {
                    statusLine = ""
                }
            } catch (e: Exception) {
                statusLine = e.message ?: e.javaClass.simpleName
            } finally {
                busy = false
                refresh()
            }
        }
    }

    fun approve() {
        busy = true
        refresh()
        scope.launch {
            try {
                session.executeApproved()
                if (session.phase == TaskSession.Phase.DONE) {
                    statusLine = "Done — ${session.evidence.size} command(s) verified."
                } else {
                    statusLine = session.lastError ?: "Execution stopped."
                }
            } catch (e: Exception) {
                statusLine = e.message ?: e.javaClass.simpleName
            } finally {
                busy = false
                refresh()
            }
        }
    }

    fun reject() {
        session.reject()
        statusLine = "Plan rejected."
        refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Command Center") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showConfig = !showConfig }) {
                        Text(
                            if (showConfig) "✓" else "⚙",
                            style = MaterialTheme.typography.titleMedium
                        )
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
            if (showConfig) {
                ConfigCard(
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    model = model,
                    onBaseUrlChange = { baseUrl = it },
                    onApiKeyChange = { apiKey = it },
                    onModelChange = { model = it }
                )
            }

            Text("Role", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.padding(top = 4.dp)) {
                AgentRole.entries.forEach { r ->
                    FilterChip(
                        selected = role == r,
                        onClick = { if (!busy) role = r },
                        label = {
                            Text(r.name.lowercase().replaceFirstChar { it.uppercase() })
                        },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            OutlinedTextField(
                value = task,
                onValueChange = { task = it },
                label = { Text("Task (natural language)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                minLines = 3,
                enabled = !busy
            )

            Row(modifier = Modifier.padding(top = 8.dp)) {
                Button(
                    onClick = ::submit,
                    enabled = !busy && task.isNotBlank() && apiKey.isNotBlank()
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null)
                    Text("  Plan")
                }
                if (phase == TaskSession.Phase.AWAITING_APPROVAL) {
                    OutlinedButton(
                        onClick = ::reject,
                        enabled = !busy,
                        modifier = Modifier.padding(start = 8.dp)
                    ) { Text("Reject") }
                    Button(
                        onClick = ::approve,
                        enabled = !busy,
                        modifier = Modifier.padding(start = 8.dp)
                    ) { Text("Approve & run") }
                }
            }

            if (apiKey.isBlank()) {
                StatusText(
                    "Set an API key (⚙) to enable planning.",
                    MaterialTheme.colorScheme.primary
                )
            }
            if (busy) {
                StatusText("Working…", MaterialTheme.colorScheme.primary)
            }
            if (statusLine.isNotBlank()) {
                val color = if (phase == TaskSession.Phase.BLOCKED || phase == TaskSession.Phase.ERROR) {
                    MaterialTheme.colorScheme.error
                } else if (phase == TaskSession.Phase.DONE) {
                    Color(0xFF2E7D32)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                StatusText(statusLine, color)
            }

            plan?.let { p -> PlanCard(p, store) }

            if (revision > 0) {
                EvidenceList(session)
                val usage = session.usage()
                StatusText(
                    "Usage: ${usage.commandsRun} command(s), " +
                        "${usage.promptTokens}+${usage.completionTokens} tokens",
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ConfigCard(
    baseUrl: String,
    apiKey: String,
    model: String,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = baseUrl,
                onValueChange = onBaseUrlChange,
                label = { Text("Base URL (OpenAI-compatible)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                label = { Text("API key") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            OutlinedTextField(
                value = model,
                onValueChange = onModelChange,
                label = { Text("Model") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = true
            )
        }
    }
}

@Composable
private fun PlanCard(plan: AiPlan, store: SafFileStore) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Plan", style = MaterialTheme.typography.titleMedium)
            Text(
                plan.summary.ifBlank { "(no summary)" },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            plan.commands.forEach { cmd ->
                val verdict = PermissionGateway.judgeCommand(cmd.command)
                Row(modifier = Modifier.padding(top = 8.dp)) {
                    VerdictBadge(verdict)
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            cmd.command,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (cmd.reason.isNotBlank()) {
                            Text(
                                cmd.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            plan.fileChanges.forEach { change ->
                val verdict = PermissionGateway.judgeFileChange(change)
                Row(modifier = Modifier.padding(top = 8.dp)) {
                    VerdictBadge(verdict)
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            "${change.kind} ${change.path}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        DiffBlock(change.path, change.kind, change.content, store)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffBlock(path: String, kind: String, newContent: String, store: SafFileStore) {
    // One read per plan review, not per recomposition.
    val diff = remember(path, kind, newContent) {
        val old = if (kind == "MODIFY") store.read(path).orEmpty() else ""
        DiffFormat.unified(path, old, newContent)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            diff,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
private fun VerdictBadge(verdict: Verdict) {
    val (label, color) = if (verdict == Verdict.AUTO) {
        "AUTO" to Color(0xFF2E7D32)
    } else if (verdict == Verdict.APPROVE) {
        "APPROVE" to Color(0xFFE65100)
    } else if (verdict == Verdict.BLOCK) {
        "BLOCK" to Color(0xFFB3261E)
    } else {
        "UNKNOWN" to Color(0xFF757575)
    }
    Surface(color = color.copy(alpha = 0.15f)) {
        Text(
            label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EvidenceList(session: TaskSession) {
    if (session.evidence.isEmpty()) return
    Text(
        "Evidence",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp)
    )
    session.evidence.forEach { e ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            color = if (e.ok) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    "${if (e.ok) "✓" else "✗"} exit=${e.exitCode ?: "?"}  ${e.command}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
                val out = (e.stdout + e.stderr).trim()
                if (out.isNotBlank()) {
                    Text(
                        out.take(2_000),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier.padding(top = 8.dp)
    )
}
