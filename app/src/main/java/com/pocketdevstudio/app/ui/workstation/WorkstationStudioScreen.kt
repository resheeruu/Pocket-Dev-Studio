package com.pocketdevstudio.app.ui.workstation

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity

/** Phase 13: Workstation and external devices — initial implementation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkstationStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val screenSize = affordableSizeClass()
    var shortcutsEnabled by rememberSaveable { mutableStateOf(true) }
    val isExpanded = screenSize == AffordableSizeClass.Expanded

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = if (screenSize == AffordableSizeClass.Expanded) {
                        "Workstation Mode"
                    } else if (screenSize == AffordableSizeClass.Compact) {
                        "Mobile Mode"
                    } else {
                        "Adaptive Mode"
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Checkbox(
                            checked = shortcutsEnabled,
                            onCheckedChange = { shortcutsEnabled = it }
                        )
                        Text("Shortcuts", style = MaterialTheme.typography.bodySmall)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp)
                    ) {
                        PanelContent(
                            title = "Left Panel — Adaptive Layout",
                            subtitle = "Size class: ${screenSize.name}",
                            extra = "Project: ${project.name}"
                        )
                    }
                    Divider(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp)
                    ) {
                        PanelContent(
                            title = "Right Panel — Workstation",
                            subtitle = "Shortcuts: ${if (shortcutsEnabled) "on" else "off"}",
                            extra = "Path: ${initialPath.ifBlank { "(none)" }}"
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top
                ) {
                    PanelContent(
                        title = "Left Panel — Adaptive Layout",
                        subtitle = "Size class: ${screenSize.name}",
                        extra = "Project: ${project.name}"
                    )
                    Divider()
                    PanelContent(
                        title = "Right Panel — Workstation",
                        subtitle = "Shortcuts: ${if (shortcutsEnabled) "on" else "off"}",
                        extra = "Path: ${initialPath.ifBlank { "(none)" }}"
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Keyboard shortcuts (Alt + hotkey):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "toggle-panels · focus-terminal · focus-editor",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelContent(title: String, subtitle: String, extra: String) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        Text(text = extra, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun affordableSizeClass(): AffordableSizeClass {
    val config = LocalConfiguration.current
    return if (config.smallestScreenWidthDp >= 600) {
        AffordableSizeClass.Expanded
    } else {
        AffordableSizeClass.Compact
    }
}

enum class AffordableSizeClass {
    Expanded,
    Compact
}

@Composable
fun currentUiMode(): String {
    val config = LocalConfiguration.current
    return if (config.smallestScreenWidthDp >= 600 && config.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        "workstation"
    } else if (config.smallestScreenWidthDp >= 600) {
        "desktop"
    } else {
        "mobile"
    }
}
