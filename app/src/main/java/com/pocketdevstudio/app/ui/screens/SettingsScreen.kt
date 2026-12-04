package com.pocketdevstudio.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.device.DeviceCapabilities
import com.pocketdevstudio.app.device.DeviceTiering
import com.pocketdevstudio.app.runtime.DoctorReport
import com.pocketdevstudio.app.runtime.TermuxDoctor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "unknown"
    }
    val profile = remember { DeviceCapabilities.read(context) }

    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<DoctorReport?>(null) }

    fun runDoctor() {
        running = true
        report = null
        scope.launch {
            report = TermuxDoctor.diagnose(context)
            running = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
            Text(
                text = "Pocket Dev Studio $versionName",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Local-first, supervised AI coding and creative workstation for Android. " +
                    "Status and known gaps: PROJECT_STATUS.md in the repository.",
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            Text("This device", style = MaterialTheme.typography.titleMedium)
            Text(
                text = profile.summary(),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = if (profile.supported) {
                    "Android ${profile.apiLevel} is inside the supported range " +
                        "(API ${DeviceTiering.MIN_SUPPORTED_SDK}+). " +
                        "The tier only sets budgets and warnings; no feature is silently disabled."
                } else {
                    "Android ${profile.apiLevel} is outside the supported range " +
                        "(API ${DeviceTiering.MIN_SUPPORTED_SDK}+). " +
                        "The app may install but is not supported on this version."
                },
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            Text("Termux doctor", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Checks the two grants RUN_COMMAND needs: the Android permission and " +
                    "Termux's allow-external-apps setting. The last line runs a harmless echo " +
                    "inside Termux.",
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall
            )

            Row(modifier = Modifier.padding(top = 12.dp)) {
                Button(onClick = ::runDoctor, enabled = !running) {
                    Text(if (report == null) "Run doctor" else "Run again")
                }
                if (running) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(start = 16.dp),
                        strokeWidth = 2.dp
                    )
                }
            }

            report?.let { result ->
                Text(
                    text = if (result.healthy) "All checks passed" else "Action needed",
                    color = if (result.healthy) Color(0xFF2E7D32) else Color(0xFFB3261E),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 16.dp)
                )
                result.checks.forEach { check ->
                    Text(
                        text = (if (check.ok) "PASS  " else "FAIL  ") + check.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (check.ok) Color(0xFF2E7D32) else Color(0xFFB3261E),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    Text(
                        text = check.detail,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            Text("Terminal sessions", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Open terminals stay alive while Pocket Dev Studio is in the background. " +
                    "Android can still stop the app; force-stop or reboot ends every shell. " +
                    "After that the tab list reopens as fresh shells at HOME — running " +
                    "processes and scrollback are not restored, because Android does not let " +
                    "a shell outlive the app process.",
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.padding(top = 20.dp)
            ) {
                Text("Back to dashboard")
            }
        }
    }
}
