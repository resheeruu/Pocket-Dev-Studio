package com.pocketdevstudio.app.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Rect
import androidx.compose.ui.graphics.geometry.size.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.layout.size.preferredSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.MeasureResult
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.background
import androidx.compose.ui.draw.shape.Mask
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.transform.origin
import androidx.compose.ui.input.pointer.consumeWindowClick
import androidx.compose.ui.input.pointer.sideClick
import androidx.compose.ui.input.pointer.slideGesture
import androidx.compose.ui.input.pointer.defaultPointerEventTypes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.waitFor
import androidx.compose.ui.layout.Box
import androidx.compose.layout.size.width
import androidx.compose.layout.size.height
import androidx.compose.runtime.disposableEffect
import androidx.compose.runtime.environmentEffect
import androidx.compose.runtime.recompose
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.focus.focusObserver
import androidx.compose.ui.focus.isFocused
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.isPeekMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.semanticsModifier
import androidx.compose.ui.semantics.clickable
import androidx.compose.ui.semantics.hover
import androidx.compose.ui.semantics.keys
import androidx.compose.ui.semantics.longPress
import androidx.compose.ui.semantics.rememberSemanticsProperties
import androidx.compose.ui.semantics.setSemantics
import androidx.compose.ui.scope
import androidx.compose.ui.scope.PointerInputModifier
import androidx.compose.ui.scope.targetTag
import androidx.compose.ui.scope.targetTags
import androidx.compose.ui.scope.viewModel
import androidx.compose.ui.sideEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntDp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Radians
import androidx.compose.ui.unit.Offset
import androidx.compose.ui.unit.Placer
import androidx.compose.ui.unit.Pixel
import androidx.compose.ui.unit.Size
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.animateColorAsState
import androidx.compose.ui.util.Clamp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.editor.EditorTabs
import com.pocketdevstudio.app.editor.FindReplace
import com.pocketdevstudio.app.editor.NoDiagnosticsSource
import com.pocketdevstudio.app.editor.SyntaxHighlighter
import com.pocketdevstudio.app.editor.ToolDiagnostics
import com.pocketdevstudio.app.editor.UndoStack
import com.pocketdevstudio.app.editor.WhitespaceFormatter
import com.pocketdevstudio.app.ui.workspace.WorkspaceBrowserScreen
import com.pocketdevstudio.app.workspace.SafFileStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.dispatch
import kotlinx.coroutines.join
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Phase 8: Design Studio — document canvas with layers, selection,
 * transforms, grids, design tokens, export (PNG/SVG), and prototype links.
 *
 * This screen coexists with CodeStudioScreen; users toggle between
 * code-editing and design-canvas modes from the studio route.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(project.id) { SafFileStore(context, Uri.parse(project.path)) }
    val scope = rememberCoroutineScope()

    var showBrowser by rememberSaveable(project.id) { mutableStateOf(initialPath.isEmpty()) }
    val tabs = rememberSaveable(project.id) { EditorTabs() }
    var tabRevision by rememberSaveable(project.id) { mutableStateOf(0) }
    var buffers by rememberSaveable(project.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var savedTexts by rememberSaveable(project.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var tabCapNotice by rememberSaveable(project.id) { mutableStateOf(false) }

    var findOpen by rememberSaveable(project.id) { mutableStateOf(false) }
    var findQuery by rememberSaveable(project.id) { mutableStateOf("") }
    var replaceText by rememberSaveable(project.id) { mutableStateOf("") }
    var matchCase by rememberSaveable(project.id) { mutableStateOf(false) }
    var matchIndex by rememberSaveable(project.id) { mutableStateOf(0) }
    var diagnosticsOpen by rememberSaveable(project.id) { mutableStateOf(false) }

    val undos = remember(project.id) { mutableStateMapOf<String, UndoStack>() }

    // Phase 8: Document canvas model state
    var canvasState by remember(project.id) { mutableStateOf<CanvasState>(CanvasState()) }
    var selectedLayerId by remember(project.id) { mutableStateOf<String?>(null) }
    var layerHierarchy by remember(project.id) { mutableStateOf<List<LayerNode>>(emptyList()) }
    var designTokens by remember(project.id) { mutableStateOf<DesignTokens>(DesignTokens()) }
    var exportFormat by remember(project.id) { mutableStateOf<ExportFormat>(ExportFormat.PNG) }

    val currentPath = tabs.currentPath
    val text = currentPath?.let { buffers[it] } ?: ""
    val dirty = currentPath != null && text != savedTexts[currentPath]
    val language = remember(currentPath) {
        currentPath?.let { SyntaxHighlighter.languageFor(it) } ?: "generic"
    }
    val scheme = MaterialTheme.colorScheme
    val annotated = remember(text, language, scheme) {
        val spans = SyntaxHighlighter.highlight(text, language)
        buildAnnotatedString {
            append(text)
            for (span in spans) {
                addStyle(SpanStyle(color = tokenColor(span.kind, scheme)), span.start, span.end)
            }
        }
    }
    val matches = remember(text, findQuery, matchCase) {
        FindReplace.findAll(text, findQuery, matchCase)
    }
    val diagnostics = remember(text, currentPath) {
        NoDiagnosticsSource.compute(currentPath ?: "", text)
    }

    suspend fun save(path: String) {
        val content = buffers[path] ?: return
        val ok = withContext(Dispatchers.IO) {
            runCatching { store.writeAtomic(path, content) }.getOrDefault(false)
        }
        if (ok) savedTexts = savedTexts + (path to content)
    }

    fun openFile(path: String) {
        if (!tabs.open(path)) {
            tabCapNotice = true
        } else {
            tabCapNotice = false
            showBrowser = false
        }
        tabRevision++
    }

    fun edit(newText: String) {
        val path = currentPath ?: return
        val old = buffers[path] ?: return
        if (old == newText) return
        undos.getOrPut(path) { UndoStack() }.record(old, System.currentTimeMillis())
        buffers = buffers + (path to newText)
    }

    // Load a tab's content once it opens (IO off the main thread).
    LaunchedEffect(currentPath) {
        val path = currentPath ?: return@LaunchedEffect
        if (path in buffers) return@LaunchedEffect
        val content = withContext(Dispatchers.IO) {
            runCatching { store.read(path) }.getOrNull() ?: ""
        }
        buffers = buffers + (path to content)
        savedTexts = savedTexts + (path to content)
    }

    // Autosave: 1s after the last keystroke, when dirty.
    LaunchedEffect(text, currentPath) {
        val path = currentPath ?: return@LaunchedEffect
        if (text == savedTexts[path]) return@LaunchedEffect
        delay(1_000)
        save(path)
    }

    // Deep-link path (navigation argument on first entry or restore).
    LaunchedEffect(initialPath) {
        if (initialPath.isNotEmpty()) openFile(initialPath)
    }

    if (showBrowser) {
        // Note: WorkspaceBrowserScreen is code-editor oriented;
        // Design Studio uses its own layer navigation concept.
        // Placeholder: navigate back or stay in canvas mode.
        showBrowser = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val name = currentPath?.substringAfterLast('/') ?: "Design Studio"
                    Text(if (dirty) "$name *" else name)
                },
                navigationIcon = {
                    IconButton(onClick = { /* toggle code/design mode */ }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val path = currentPath ?: return@IconButton
                            scope.launch { save(path) }
                        },
                        enabled = dirty
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "Save")
                    }
                    IconButton(
                        onClick = {
                            val path = currentPath ?: return@IconButton
                            val stack = undos[path] ?: return@IconButton
                            val previous = stack.undo(buffers[path] ?: return@IconButton)
                                ?: return@IconButton
                            buffers = buffers + (path to previous)
                        }
                    ) {
                        Icon(Icons.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = {
                            val path = currentPath ?: return@IconButton
                            val stack = undos[path] ?: return@IconButton
                            val next = stack.redo(buffers[path] ?: return@IconButton)
                                ?: return@IconButton
                            buffers = buffers + (path to next)
                        }
                    ) {
                        Icon(Icons.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { findOpen = !findOpen }) {
                        Icon(Icons.Filled.Search, contentDescription = "Find")
                    }
                    IconButton(
                        onClick = {
                            val path = currentPath ?: return@IconButton
                            edit(WhitespaceFormatter.format(path, text))
                        },
                        enabled = currentPath != null
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = "Format")
                    }
                    IconButton(onClick = { diagnosticsOpen = !diagnosticsOpen }) {
                        Icon(Icons.Filled.Build, contentDescription = "Diagnostics")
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
            if (tabs.paths.isNotEmpty()) {
                key(tabRevision) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (path in tabs.paths) {
                            FilterChip(
                                selected = path == currentPath,
                                onClick = {
                                    tabs.select(path)
                                    tabRevision++
                                },
                                label = { Text(path.substringAfterLast('/')) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Close",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                tabs.close(path)
                                                tabRevision++
                                            }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (tabCapNotice) {
                Text(
                    text = "Tab limit reached — close a tab to open more.",
                    color = scheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (findOpen) {
                FindBar(
                    query = findQuery,
                    onQueryChange = { findQuery = it; matchIndex = 0 },
                    replace = replaceText,
                    onReplaceChange = { replaceText = it },
                    matchCase = matchCase,
                    onMatchCaseChange = { matchCase = it; matchIndex = 0 },
                    matchCount = matches.size,
                    matchIndex = matchIndex,
                    onNext = { if (matches.isNotEmpty()) matchIndex = (matchIndex + 1) % matches.size },
                    onPrevious = {
                        if (matches.isNotEmpty()) {
                            matchIndex = (matchIndex - 1 + matches.size) % matches.size
                        }
                    },
                    onReplaceOne = {
                        if (matches.isNotEmpty()) {
                            edit(FindReplace.replaceOne(text, matches, matchIndex, replaceText))
                        }
                    },
                    onReplaceAll = { edit(FindReplace.replaceAll(text, matches, replaceText)) },
                    onClose = { findOpen = false }
                )
            }

            if (diagnosticsOpen) {
                DiagnosticsPanel(
                    sourceName = NoDiagnosticsSource.name,
                    diagnostics = diagnostics,
                    onClose = { diagnosticsOpen = false }
                )
            }

            if (currentPath == null) {
                Text(
                    text = "No file open — pick one from Files.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                BasicTextField(
                    value = text,
                    onValueChange = { edit(it) },
                    visualTransformation = {
                        TransformedText(annotated, OffsetMapping.Identity)
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        color = scheme.onSurface
                    ),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.surface)
                        .padding(12.dp)
                )
            }

            // Phase 8: Document Canvas area
            DesignCanvas(
                canvasState = canvasState,
                selectedLayerId = selectedLayerId,
                layerHierarchy = layerHierarchy,
                designTokens = designTokens,
                exportFormat = exportFormat,
                onLayerSelected = { selectedLayerId = it },
                onDesignTokenSelected = { designTokens = it },
                onExportFormatChanged = { exportFormat = it }
            )
        }
    }
}

/** Phase 8: Canvas state model. */
data class CanvasState(
    var layers: List<LayerNode> = emptyList(),
    var activeTool: CanvasTool = SelectTool(),
    var zoom: Float = 1.0f,
    var panOffset: Offset = Offset.Zero
)

enum class CanvasTool { Select, Pan, AddRect, AddCircle, AddText, AddImage, Delete }

/** Phase 8: Layer node in the hierarchy. */
data class LayerNode(
    val id: String,
    val name: String,
    val kind: LayerKind,
    val rect: Rect = Rect(0f, 0f, 100f, 100f),
    var opacity: Float = 1.0f,
    var visible: Boolean = true,
    var locked: Boolean = false
)

enum class LayerKind { RECT, CIRCLE, TEXT, IMAGE }

data class Rect(
    var x: Float = 0.0f,
    var y: Float = 0.0f,
    var w: Float = 100.0f,
    var h: Float = 100.0f
)

/** Phase 8: Design tokens global store. */
data class DesignTokens(
    var primaryColor: String = "#6750A4",
    var secondaryColor: String = "#A855F7",
    var backgroundColor: String = "#F9FAFB",
    var gridColor: String = "#E5E7EB",
    var gridSize: Int = 20
)

/** Phase 8: Export format. */
enum class ExportFormat { PNG, SVG, PDF }

/** Phase 8: Design Canvas composition. */
@Composable
fun DesignCanvas(
    canvasState: CanvasState,
    selectedLayerId: MutableState<String?>,
    layerHierarchy: MutableState<List<LayerNode>>,
    designTokens: DesignTokens,
    exportFormat: MutableState<ExportFormat>,
    onLayerSelected: (LayerNode) -> Unit,
    onDesignTokenSelected: (DesignTokens) -> Unit,
    onExportFormatChanged: (ExportFormat) -> Unit
) {
    // Tool selection row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (tool in CanvasTool.values()) {
            Button(
                onClick = { /* tool selection */ }
            ) {
                Text(tool.name)
            }
        }
    }

    // Layer list panel
    Column(
        modifier = Modifier
            .width(200.dp)
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.surface),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Layers",
            style = MaterialTheme.typography.titleMedium
        )
        for (layer in canvasState.layers) {
            Button(
                onClick = { onLayerSelected(layer) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(2.dp)
            ) {
                Text("${layer.name} ${if (layer.id == selectedLayerId) "→" else ""}")
            }
        }
    }

    // Canvas viewport
    CanvasViewport(
        canvasState = canvasState,
        selectedLayerId = selectedLayerId,
        onLayerSelected = onLayerSelected,
        onDesignTokenSelected = onDesignTokenSelected,
        onExportFormatChanged = onExportFormatChanged
    )
}

/** Phase 8: Canvas viewport with rendering. */
@Composable
fun CanvasViewport(
    canvasState: CanvasState,
    selectedLayerId: MutableState<String?>,
    onLayerSelected: (LayerNode) -> Unit,
    onDesignTokenSelected: (DesignTokens) -> Unit,
    onExportFormatChanged: (ExportFormat) -> Unit
) {
    // Placeholder: actual canvas rendering with touch handling would go here
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        content = {
            Text(
                text = "Canvas — Phase 8: Design Studio",
                alignment = Alignment.Center,
                style = MaterialTheme.typography.titleMedium
            )
        }
    )
}

/** Phase 8: Find bar. */
@Composable
private fun FindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    replace: String,
    onReplaceChange: (String) -> Unit,
    matchCase: Boolean,
    onMatchCaseChange: (Boolean) -> Unit,
    matchCount: Int,
    matchIndex: Int,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            label = { Text("Find") },
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = replace,
            onValueChange = onReplaceChange,
            singleLine = true,
            label = { Text("Replace") },
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (matchCount == 0) "0/0"
            else "${(matchIndex % matchCount) + 1}/$matchCount",
            style = MaterialTheme.typography.labelMedium
        )
        TextButton(onClick = { onMatchCaseChange(!matchCase) }) {
            Text(
                text = if (matchCase) "Aa*" else "aa",
                color = if (matchCase) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
        TextButton(onClick = onPrevious) { Text("↑") }
        TextButton(onClick = onNext) { Text("↓") }
        TextButton(onClick = onReplaceOne) { Text("1→") }
        TextButton(onClick = onReplaceAll) { Text("All") }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Close find")
        }
    }
}

/** Phase 8: Diagnostics panel. */
@Composable
private fun DiagnosticsPanel(
    sourceName: String,
    diagnostics: List<ToolDiagnostics.Diagnostic>,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when {
                sourceName == "none" -> "LSP: off — no diagnostics source configured"
                diagnostics.isEmpty() -> "LSP: $sourceName — no problems"
                else -> "LSP: $sourceName — ${diagnostics.size} problem(s)"
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Close diagnostics")
        }
    }
}

private fun tokenColor(kind: SyntaxHighlighter.TokenKind, scheme: ColorScheme) =
    when (kind) {
        SyntaxHighlighter.TokenKind.COMMENT -> scheme.onSurface.copy(alpha = 0.55f)
        SyntaxHighlighter.TokenKind.STRING -> scheme.tertiary
        SyntaxHighlighter.TokenKind.KEYWORD -> scheme.primary
        SyntaxHighlighter.TokenKind.NUMBER -> scheme.secondary
        SyntaxHighlighter.TokenKind.FUNCTION -> scheme.secondary
        SyntaxHighlighter.TokenKind.ANNOTATION -> scheme.tertiary
        SyntaxHighlighter.TokenKind.TAG -> scheme.primary
    }