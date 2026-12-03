package com.pocketdevstudio.app.ui.terminal

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pocketdevstudio.app.terminal.TerminalStudioManager
import com.termux.terminal.TerminalSession
import com.termux.view.TerminalView

/**
 * Roadmap Phase 4: interactive PTY shells with tabs, split panes,
 * selection/copy/paste, a keyboard toolbar, and a process list with
 * cancellation. Sessions live in [TerminalStudioManager] so leaving the
 * screen never kills a running shell.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TerminalStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val tabs by TerminalStudioManager.ui.collectAsState()
    val currentId by TerminalStudioManager.currentId.collectAsState()
    val ctrlLatch by TerminalStudioManager.ctrlLatch.collectAsState()
    val altLatch by TerminalStudioManager.altLatch.collectAsState()

    var showProcesses by remember { mutableStateOf(false) }
    var split by remember { mutableStateOf(false) }
    var primaryView by remember { mutableStateOf<TerminalView?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        TerminalStudioManager.ensureSession(context)
    }
    LaunchedEffect(currentId) {
        if (currentId != null) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    val currentTab = tabs.firstOrNull { it.id == currentId } ?: tabs.firstOrNull()
    val currentSession = TerminalStudioManager.session(currentTab?.id)
    val secondaryTab = tabs.firstOrNull { it.id != currentTab?.id }
    val secondarySession = TerminalStudioManager.session(secondaryTab?.id)

    fun pressKey(action: () -> Unit) {
        if (currentSession?.isRunning != true) return
        action()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Terminal") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { split = !split },
                        enabled = tabs.size >= 2
                    ) {
                        Icon(Icons.Filled.VerticalSplit, contentDescription = "Split panes")
                    }
                    IconButton(onClick = { showProcesses = true }) {
                        Icon(Icons.Filled.List, contentDescription = "Process list")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (tabs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No sessions")
                    Button(
                        onClick = {
                            if (TerminalStudioManager.createSession(context) == null) {
                                Toast.makeText(
                                    context,
                                    "Limit of ${TerminalStudioManager.MAX_SESSIONS} sessions",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    ) { Text("New session") }
                }
                return@Column
            }

            // Tab row: switch sessions, close them, open new ones.
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOfFirst { it.id == currentTab?.id }.coerceAtLeast(0),
                edgePadding = 0.dp
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = tab.id == currentTab?.id,
                        onClick = {
                            TerminalStudioManager.setCurrent(tab.id)
                            focusRequester.requestFocus()
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                tab.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Close ${tab.title}",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        TerminalStudioManager.closeSession(tab.id)
                                    },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Tab(
                    selected = false,
                    onClick = {
                        if (TerminalStudioManager.createSession(context) == null) {
                            Toast.makeText(
                                context,
                                "Limit of ${TerminalStudioManager.MAX_SESSIONS} sessions",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "New session",
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val paneModifier = Modifier
                .fillMaxWidth()
                .weight(1f)

            if (split && secondarySession != null) {
                TerminalPane(
                    session = currentSession ?: secondarySession,
                    onView = { primaryView = it },
                    modifier = paneModifier
                        .focusRequester(focusRequester)
                )
                HorizontalDivider()
                TerminalPane(
                    session = secondarySession,
                    onView = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (currentSession != null) {
                TerminalPane(
                    session = currentSession,
                    onView = { primaryView = it },
                    modifier = paneModifier
                        .focusRequester(focusRequester)
                )
            }

            KeyboardToolbar(
                ctrlLatch = ctrlLatch,
                altLatch = altLatch,
                onEsc = { pressKey { val b = byteArrayOf(27); currentSession?.write(b, 0, b.size) } },
                onTab = { pressKey { val b = byteArrayOf(9); currentSession?.write(b, 0, b.size) } },
                onArrow = { keyCode ->
                    pressKey { primaryView?.handleKeyCode(keyCode, 0) }
                },
                onToggleCtrl = TerminalStudioManager::toggleCtrl,
                onToggleAlt = TerminalStudioManager::toggleAlt,
                onPaste = { pressKey { currentSession?.let { TerminalStudioManager.pasteTo(it) } } },
                onCopy = {
                    val view = primaryView ?: return@onCopy
                    if (view.isSelectingText) {
                        TerminalStudioManager.copyText(view.selectedText ?: "")
                    }
                }
            )
        }
    }

    if (showProcesses) {
        ProcessListDialog(
            tabs = tabs,
            onKill = { TerminalStudioManager.killSession(it) },
            onClose = { TerminalStudioManager.closeSession(it) },
            onDismiss = { showProcesses = false }
        )
    }
}

/** One PTY-backed terminal pane. */
@Composable
private fun TerminalPane(
    session: TerminalSession,
    onView: (TerminalView) -> Unit,
    modifier: Modifier = Modifier
) {
    val manager = TerminalStudioManager
    AndroidView(
        factory = { ctx ->
            TerminalView(ctx, null).apply {
                setTerminalViewClient(manager.viewClient)
                // The renderer (and thus cell metrics) only exists after
                // setTextSize; attachSession -> updateSize needs it.
                setTextSize((14f * ctx.resources.displayMetrics.density).toInt())
                manager.registerView(this)
                onView(this)
            }
        },
        update = { view ->
            if (view.currentSession !== session) view.attachSession(session)
        },
        onRelease = { view -> manager.unregisterView(view) },
        modifier = modifier
    )
}

/** Esc/Ctrl/Alt/Tab/arrows + clipboard row above the soft keyboard. */
@Composable
private fun KeyboardToolbar(
    ctrlLatch: Boolean,
    altLatch: Boolean,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onArrow: (Int) -> Unit,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onPaste: () -> Unit,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ToolButton("Esc", onClick = onEsc)
        ToolButton("Ctrl", active = ctrlLatch, onClick = onToggleCtrl)
        ToolButton("Alt", active = altLatch, onClick = onToggleAlt)
        ToolButton("Tab", onClick = onTab)
        ToolButton("←", onClick = { onArrow(KeyEvent.KEYCODE_DPAD_LEFT) })
        ToolButton("↓", onClick = { onArrow(KeyEvent.KEYCODE_DPAD_DOWN) })
        ToolButton("↑", onClick = { onArrow(KeyEvent.KEYCODE_DPAD_UP) })
        ToolButton("→", onClick = { onArrow(KeyEvent.KEYCODE_DPAD_RIGHT) })
        ToolButton("Paste", onClick = onPaste)
        ToolButton("Copy", onClick = onCopy)
    }
}

@Composable
private fun ToolButton(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(
        shape = MaterialTheme.shapes.small,
        color = if (active) colors.primaryContainer else colors.surfaceVariant,
        onClick = onClick
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun ProcessListDialog(
    tabs: List<TerminalStudioManager.TabUi>,
    onKill: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Processes") },
        text = {
            Column {
                if (tabs.isEmpty()) Text("No sessions")
                tabs.forEach { tab ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tab.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                when {
                                    tab.pid > 0 && tab.running -> "pid ${tab.pid} · running"
                                    tab.pid == 0 -> "not started"
                                    else -> "exited"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (tab.running) {
                            TextButton(onClick = { onKill(tab.id) }) { Text("Kill") }
                        }
                        TextButton(onClick = { onClose(tab.id) }) { Text("Close") }
                    }
                    if (tab != tabs.last()) HorizontalDivider()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
