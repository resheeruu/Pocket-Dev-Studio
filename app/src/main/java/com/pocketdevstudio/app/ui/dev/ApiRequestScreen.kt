package com.pocketdevstudio.app.ui.dev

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.devapi.ApiClient
import com.pocketdevstudio.app.devapi.ApiHeader
import com.pocketdevstudio.app.devapi.ApiRequestSpec
import com.pocketdevstudio.app.devapi.ApiResult
import kotlinx.coroutines.launch

/**
 * API request workspace (Phase 7, task 8): build a request, see the
 * real response. Secret header values are masked as soon as they are
 * added, and the response view only ever shows redacted headers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiRequestScreen(onBack: () -> Unit) {
    var method by remember { mutableStateOf("GET") }
    var url by remember { mutableStateOf("https://") }
    var body by remember { mutableStateOf("") }
    var headerName by remember { mutableStateOf("") }
    var headerValue by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf<List<ApiHeader>>(emptyList()) }

    var busy by remember { mutableStateOf(false) }
    var errorLine by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ApiResult?>(null) }
    val scope = rememberCoroutineScope()

    fun send() {
        val spec = ApiRequestSpec(method, url.trim(), headers, body)
        ApiClient.validate(spec)?.let {
            errorLine = it
            return
        }
        busy = true
        errorLine = ""
        result = null
        scope.launch {
            val r = ApiClient.execute(spec)
            result = r
            errorLine = r.transportError ?: ""
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API requests") },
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
            Row(modifier = Modifier.padding(bottom = 8.dp)) {
                ApiClient.methods.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { if (!busy) method = m },
                        label = { Text(m) },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL (http/https)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !busy
            )

            Text(
                "Headers",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
            headers.forEach { h ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        "${h.name}: ${h.value}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { headers = headers.filterNot { it === h } },
                        enabled = !busy
                    ) { Text("Remove") }
                }
            }
            Row(modifier = Modifier.padding(top = 4.dp)) {
                OutlinedTextField(
                    value = headerName,
                    onValueChange = { headerName = it },
                    label = { Text("Name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !busy
                )
                OutlinedTextField(
                    value = headerValue,
                    onValueChange = { headerValue = it },
                    label = { Text("Value") },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    singleLine = true,
                    enabled = !busy
                )
            }
            OutlinedButton(
                onClick = {
                    if (headerName.isNotBlank()) {
                        headers = headers + ApiHeader(headerName.trim(), headerValue)
                        headerName = ""
                        headerValue = ""
                    }
                },
                enabled = !busy && headerName.isNotBlank(),
                modifier = Modifier.padding(top = 4.dp)
            ) { Text("Add header") }
            Text(
                "Secret values (Authorization, cookies, keys) are masked once added.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (method != "GET") {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Request body") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    minLines = 3,
                    enabled = !busy
                )
            }

            Button(
                onClick = ::send,
                enabled = !busy,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Icon(Icons.Filled.Send, contentDescription = null)
                Text("  Send")
            }

            if (busy) {
                StatusText("Waiting for response…", MaterialTheme.colorScheme.primary)
            }
            if (errorLine.isNotBlank()) {
                StatusText(errorLine, MaterialTheme.colorScheme.error)
            }

            result?.let { r ->
                if (r.transportError == null) {
                    Text(
                        "HTTP ${r.status}  ·  ${r.elapsedMs} ms",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (r.status in 200..399) Color(0xFF2E7D32)
                        else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    if (r.headers.isNotEmpty()) {
                        Text(
                            "Response headers (secret values masked)",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        r.headers.forEach { h ->
                            Text(
                                "${h.name}: ${h.value}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            r.body.ifBlank { "(empty body)" },
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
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
