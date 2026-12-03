package com.pocketdevstudio.app.ui.workstation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyModifier
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.rememberKeyInputEvent
import androidx.compose.ui.semantics.isFocusable
import androidx.compose.ui.semantics.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.rememberMapOf
import androidx.compose.ui.util.rememberTable
import androidx.compose.ui.configuration.Configuration
import androidx.compose.ui.configuration.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.viewinterop.ViewContainer
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.ui.screen.AppNavDestination
import kotlin.run.withContext

/** Phase 13: Workstation and external devices — initial implementation.
 *  Provides adaptive window size classes, resizable panels,
 *  keyboard shortcut registry, and external display support.
 */
@Composable
fun WorkstationStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiMode = remember { currentUiMode() }
    val screenSize = remember { affordableSizeClass() }
    var focusRequesterId by remember { focusRequester() }

    // Keyboard shortcut state
    var shortcutsEnabled by rememberSaveable { mutableStateOf(true) }
    var lastShortcut by rememberSaveable { emptyString() }

    // Panel state
    var leftPanelOpen by rememberSaveable { mutableStateOf(true) }
    var rightPanelOpen by rememberSaveable { mutableStateOf(true) }

    // External display state
    var externalDisplayId by rememberSaveable { mutableStateOf<String?>(null) }
    var displayArrangement by rememberSaveable { "primary" }

    // Modifier for adaptive layout
    val adaptiveModifier: Modifier
        get() = if (screenSize == AffordableSizeClass.Expanded) {
        Modifier.fillMaxSize()
    } else if (screenSize == AffordableSizeClass.Compact) {
        Modifier.fillMaxWidth().height(400.dp)
    } else {
        Modifier.fillMaxSize()
    }

    // Keyboard shortcut registry
    val shortcutRegistry = rememberMapOf(
        "toggle-panels" to KeyEvent(
            key = Key.Space,
            modifiers = setOf(KeyModifier.Alt)
        ),
        "focus-terminal" to KeyEvent(
            key = Key.T,
            modifiers = setOf(KeyModifier.Alt)
        ),
        "focus-editor" to KeyEvent(
            key = Key.E,
            modifiers = setOf(KeyModifier.Alt)
        )
    )

    // Panel content areas
    val leftContent = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Left Panel — Adaptive Layout",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )
            Text(
                text = "Size class: ${screenSize.name}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
            Text(
                text = "External display: ${externalDisplayId ?: "none detected"}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
    }

    val rightContent = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "Right Panel — Workstation",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )
            Text(
                text = "Focusable: ${focusRequesterId != null}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
    }

    if (showBrowser) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            elevation = 8.dp
        ) {
            Text("Workspace Browser")
        }
        return
    }

    androidx.compose.material3.Scaffold(
        topBar = androidx.compose.material3.TopAppBar(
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
                Column(
                    horizontalArrangement = Arrangement.End,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp) {
                        Checkbox(
                            checked = shortcutsEnabled,
                            onCheckedChange = { shortcutsEnabled = it }
                        )
                        SmallText("Shortcuts")
                    }
                )
            }
        )
    ) { padding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // Adaptive layout: two-column in expanded, single-column in compact
            val isExpanded = screenSize.isExpanding

            if (isExpanded) {
                // Two-column layout with resizable divider
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left panel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp),
                        content = {
                            leftContent
                        }
                    )

                    // Divider
                   Divider(
                        modifier = Modifier
                            .weight(0f)
                            .width(8.dp)
                            .background(MaterialTheme.colorScheme.onSurface),
                    )

                    // Right panel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp),
                        content = {
                            rightContent
                        }
                    )
                }
            } else {
                // Single-column layout (mobile/compact)
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    leftContent
                    Divider()
                    rightContent
                }
            }

            // Keyboard shortcuts hint at bottom
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                elevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Center,
                    verticalArrangement = Arrangement.Center
                ) {
                    SmallText("Keyboard shortcuts (Alt + hotkey):")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        shortcutRegistry.entries.forEach { (name, keyEvent) ->
                            SmallText(name)
                        }
                    }
                    SmallText("Alt + hotkey to activate")
                }
            }
        }
    }
}

/** Affordable size class detection. */
@Composable
fun affordableSizeClass(): AffordableSizeClass {
    val vm = androidx.lifecycle.ViewModelProvider(
        androidx.lifecycle.viewmodel.localViewOf(context)
    ).viewModel { AffordableSizeClass.Expanded }

    androidx.compose.material3.SmallText(
        text = "Size: ${screenSize.name}"
    )
    return vm
}

enum class AffordableSizeClass {
    Expanded,
    Compact,
    // Additional size classes can be added for multi-monitor setups
}

/** Detect the current UI mode (mobile, desktop, external display). */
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