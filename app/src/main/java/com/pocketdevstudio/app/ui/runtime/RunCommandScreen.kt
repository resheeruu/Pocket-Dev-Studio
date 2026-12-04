package com.pocketdevstudio.app.ui.runtime

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.runtime.ExecutionOutcome
import com.pocketdevstudio.app.runtime.TermuxRuntime

/**
 * Phase 3 proof of concept: run one authorized command in Termux,
 * show stdout/stderr/exit code, cancel a running command, and surface
 * runtime health (install/version/permission) before the user tries.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunCommandScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val health = remember { TermuxRuntime.healthCheck(context) }

    var command by rememberSaveable { mutableStateOf("echo hello-from-xykel") }
    var running by remember { mutableStateOf(false) }
    var runningId by remember { mutableStateOf<Int?>(null) }
    var output by remember { mutableStateOf("") }
    var exitLine by remember { mutableStateOf("") }
    var errorLine by remember { mutableStateOf("") }

    fun start() {
        running = true
        output = ""
        exitLine = ""
        errorLine = ""
        runningId = TermuxRuntime.run(context, command) { outcome ->
            running = false
            if (outcome is ExecutionOutcome.Completed) {
                    val r = outcome.result
                    val combined = listOf(r.stdout, r.stderr)
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                    output = combined
                    exitLine = "exit code: ${r.exitCode}"
                } else if (outcome is ExecutionOutcome.Failed) {
                    errorLine = outcome.error.message
                }
        }
    }

    fun cancel() {
        runningId?.let { TermuxRuntime.cancel(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Run command") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            HealthBanner(health)

            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                label = { Text("Command (runs in Termux)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                enabled = !running
            )

            Row(modifier = Modifier.padding(top = 12.dp)) {
                Button(onClick = ::start, enabled = !running && command.isNotBlank()) {
                    Icon(Icons.Filled.Terminal, contentDescription = null)
                    Text("  Run")
                }
                OutlinedButton(
                    onClick = ::cancel,
                    enabled = running,
                    modifier = Modifier.padding(start = 12.dp)
                ) {
                    Text("Cancel")
                }
            }

            if (running) {
                Text(
                    "Running…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            if (errorLine.isNotBlank()) {
                Text(
                    errorLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            if (exitLine.isNotBlank()) {
                Text(
                    exitLine,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            if (output.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        output,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthBanner(health: TermuxRuntime.HealthStatus) {
    val (text, color) = when {
        !health.termuxInstalled ->
            "Termux not installed — install it from F-Droid first." to Color(0xFFB3261E)
        !health.resultApiSupported ->
            "Termux ${health.termuxVersion} is too old — 0.109+ needed for results." to Color(0xFFB3261E)
        !health.permissionGranted ->
            "Grant Pocket Dev Studio the \"Run commands in Termux environment\" " +
                "permission in Android Settings → Apps → Permissions → Additional." to Color(0xFFB3261E)
        else ->
            "Termux ${health.termuxVersion} ready · permission granted." to Color(0xFF2E7D32)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = color
    )
}
