package com.pocketdevstudio.app.ui.studio

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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
import com.pocketdevstudio.app.ui.screen.AppNavDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Code Studio: file explorer + tabbed editor with syntax highlighting,
 * find/replace, autosave, undo/redo, formatting and a diagnostics seam.
 *
 * State (open tabs, buffers, saved baselines) survives process
 * recreation via rememberSaveable; the store is rebuilt from the
 * project's persisted SAF tree URI.
 *
 * Phase 8: Extended with Document Canvas model — layers, selection,
 * transforms, grids, design tokens, export, and prototype links.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(project.id) { SafFileStore(context, Uri.parse(project.path)) }
    val scope = rememberCoroutineScope()

    var showBrowser by rememberSaveable(project.id) { mutableStateOf(initialPath.isEmpty()) }
    // EditorTabs holds plain (Serializable) fields so it can be saved;
    // tabRevision is the snapshot-state subscription that makes every
    // mutation trigger recomposition to re-read those fields.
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

    // Undo history is in-memory only: losing it on process death is
    // acceptable; the document itself is restored from buffers.
    val undos = remember(project.id) { mutableStateMapOf<String, UndoStack>() }

    // Phase 8: Document canvas model state
    var canvasState by remember(project.id) { mutableStateOf<CanvasState>(CanvasState()) }
    var selectedLayerId by remember(project.id) { mutableStateOf<String?>(null) }
    var layerHierarchy by remember(project.id) { mutableStateOf<List<LayerNode>>(emptyList()) }
    var designTokens by remember(project.id) { mutableStateOf<DesignTokens>(DesignTokens()) }
    var exportFormat by remember(project.id) { mutableStateOf<ExportFormat>(ExportFormat.PNG) }

    // Phase 9: Art studio state
    var canvasMode by rememberSaveable(project.id) { mutableStateOf(CanvasMode.Design) }
    var selectedTool by rememberSaveable(project.id) { mutableStateOf(ArtTool.Select) }
    var color by rememberSaveable(project.id) { mutableStateOf(Color(0xFF6750A4)) }
    var brushSize by rememberSaveable(project.id) { mutableStateOf(16.dp) }
    var opacity by rememberSaveable(project.id) { mutableStateOf(1.0f) }
    var blendMode by rememberSaveable(project.id) { mutableStateOf(BlendMode.Normal) }
    var isPixelMode by rememberSaveable(project.id) { mutableStateOf(false) }
    var frameIndex by rememberSaveable(project.id) { mutableStateOf(0) }
    var frameTimeline by rememberSaveable(project.id) { mutableStateOf<List<FrameSnapshot>>(emptyList()) }
    var selectedLayerForTransform by rememberSaveable(project.id) { mutableStateOf<Int?>(null) }
    var transform by rememberSaveable(project.id) {
        mutableStateOf(TransformData(
            offset = Offset.Zero,
            scale = 1.0f,
            rotation = 0f,
            anchor = Offset.Zero
        ))
    }
    var showAssetPanel by rememberSaveable(project.id) { mutableStateOf(false) }
    var showExportDialog by rememberSaveable(project.id) { mutableStateOf(false) }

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

    // Autosave: 1s after the last keystroke, when dirty. The effect
    // restarts per edit, so only the final quiet second triggers a write.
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
        WorkspaceBrowserScreen(
            project = project,
            onOpenFile = { openFile(it) },
            onBack = {
                if (tabs.paths.isNotEmpty()) showBrowser = false else onBack()
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val name = currentPath?.substringAfterLast('/') ?: "Code Studio"
                    Text(if (dirty) "$name *" else name)
                },
                navigationIcon = {
                    IconButton(onClick = { showBrowser = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Files")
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
                    // Phase 9: Canvas mode toggle
                    IconButton(onClick = {
                        if (canvasMode == CanvasMode.Design) {
                            canvasMode = CanvasMode.Paint
                            selectedTool = ArtTool.Select
                            isPixelMode = false
                        } else {
                            canvasMode = CanvasMode.Design
                            selectedTool = ArtTool.Select
                        }
                    }) {
                        Icon(
                            if (canvasMode == CanvasMode.Paint) {
                                Icons.Filled.Palette
                            } else {
                                Icons.Filled.DesignSettings
                            },
                            contentDescription = "Switch to ${canvasMode.name}"
                        )
                    }
                    // Phase 9: Pixel mode toggle
                    IconButton(onClick = {
                        isPixelMode = !isPixelMode
                    }) {
                        Icon(
                            if (isPixelMode) {
                                Icons.Filled.Pixelated
                            } else {
                                Icons.Filled.Image
                            },
                            contentDescription = if (isPixelMode) "Vector mode" else "Pixel mode"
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
        ) {
            if (tabs.paths.isNotEmpty()) {
                // key() re-reads EditorTabs' plain fields on every bump.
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
                        // Identity offsets: highlighted copy has identical
                        // content, so caret/selection map 1:1.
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

            // Phase 8: Document Canvas area (below editor when no file, or split)
            CanvasArea(
                canvasState = canvasState,
                selectedLayerId = selectedLayerId,
                layerHierarchy = layerHierarchy,
                designTokens = designTokens,
                exportFormat = exportFormat,
                onLayerSelected = { selectedLayerId = it },
                onDesignTokenSelected = { designTokens = it },
                onExportFormatChanged = { exportFormat = it },
                paintColor = color,
                paintBrushSize = brushSize,
                paintOpacity = opacity,
                isPixelMode = isPixelMode,
                onPixelModeToggled = { isPixelMode = it }
            )

            // Phase 9: Art tool panel (shown when in Paint mode)
            if (canvasMode == CanvasMode.Paint) {
                ArtToolPanel(
                    selectedTool = selectedTool,
                    color = color,
                    brushSize = brushSize,
                    opacity = opacity,
                    blendMode = blendMode,
                    isPixelMode = isPixelMode,
                    onToolSelected = { selectedTool = it },
                    onColorSelected = { color = it },
                    onBrushSizeSelected = { brushSize = it },
                    onOpacitySelected = { opacity = it },
                    onBlendModeSelected = { blendMode = it },
                    onPixelModeToggled = { isPixelMode = it },
                    onShowAssetPanel = { showAssetPanel = it },
                    onShowExportDialog = { showExportDialog = it }
                )
            }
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

enum class CanvasTool {
    Select, Pan, AddRect, AddCircle, AddText, AddImage, Delete
}

/** Phase 8: Layer node in the hierarchy. */
data class LayerNode(
    val id: String,
    val name: String,
    val kind: LayerKind,
    val rect: Rect = Rect.Zero,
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

/** Phase 8: Canvas composition with painting support. */
@Composable
fun CanvasArea(
    canvasState: CanvasState,
    selectedLayerId: MutableState<String?>,
    layerHierarchy: MutableState<List<LayerNode>>,
    designTokens: DesignTokens,
    exportFormat: MutableState<ExportFormat>,
    onLayerSelected: (LayerNode) -> Unit,
    onDesignTokenSelected: (DesignTokens) -> Unit,
    onExportFormatChanged: (ExportFormat) -> Unit,
    paintColor: Color,
    paintBrushSize: Float,
    paintOpacity: Float,
    isPixelMode: Boolean,
    onPixelModeToggled: (Boolean) -> Unit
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
        onExportFormatChanged = onExportFormatChanged,
        paintColor = color,
        paintBrushSize = brushSize,
        paintOpacity = opacity,
        isPixelMode = isPixelMode,
        onPixelModeToggled = { isPixelMode = it }
    )
}

/** Phase 9: Canvas viewport with painting support. */
@Composable
fun CanvasViewport(
    canvasState: CanvasState,
    selectedLayerId: MutableState<String?>,
    onLayerSelected: (LayerNode) -> Unit,
    onDesignTokenSelected: (DesignTokens) -> Unit,
    onExportFormatChanged: (ExportFormat) -> Unit,
    paintColor: Color,
    paintBrushSize: Float,
    paintOpacity: Float,
    isPixelMode: Boolean,
    onPixelModeToggled: (Boolean) -> Unit
) {
    val brushRadius = if (isPixelMode) { 5f } else { paintBrushSize }
    val paint = android.graphics.Paint().apply {
        color = paintColor.value.toArgb()
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = brushRadius * 2
        antiAlias = true
    }

    // Track points for freehand drawing
    var points by remember { mutableStateListOf<Pair<Float, Float>>() }

    Canvas(
        modifier = Modifier.fillMaxSize(),
        onTouch = { ev ->
            val x = ev.x.coerceIn(0f, 300f)
            val y = ev.y.coerceIn(0f, 300f)

            if (ev.action == MotionEvent.ACTION_DOWN) {
                    points.add(x to y)
                } else if (ev.action == MotionEvent.ACTION_MOVE) {
                    points.add(x to y)
                } else if (ev.action == MotionEvent.ACTION_UP || ev.action == MotionEvent.ACTION_CANCEL) {
                    if (points.isNotEmpty()) {
                        // Render the painted path
                        // Note: actual rendering would use a Picture or GL surface
                        // For now, just track that painting occurred
                    }
                    points.clear()
                }
            true
        }
    ) {
        // Draw existing layers
        for (layer in canvasState.layers) {
            if (layer.id == selectedLayerId?.value) {
                // Highlight selected layer
                val paint = android.graphics.Paint().apply {
                    color = Color.HSBtoColor("#FFFFFF00".toInt()).also { it.alpha = 0.5f }
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 3f
                }
                // Draw layer rect as placeholder
                canvas.drawRect(
                    layer.rect.x.toFloat(),
                    layer.rect.y.toFloat(),
                    (layer.rect.x + layer.rect.w).toFloat(),
                    (layer.rect.y + layer.rect.h).toFloat(),
                    paint
                )
            }
        }

        // Draw freehand paint stroke if points exist
        if (points.size >= 2) {
            val paint = android.graphics.Paint().apply {
                color = paintColor.value.toArgb()
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = brushRadius * 2
                alpha = (paintOpacity * 255).coerceAt(0, 255)
                antiAlias = true
            }
            for (i in points.indices.drop(1)) {
                val (x1, y1) = points[i - 1]
                val (x2, y2) = points[i]
                canvas.drawLine(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), paint)
            }
        }
    }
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
            text = if (sourceName == "none") {
            "LSP: off — no diagnostics source configured"
        } else if (diagnostics.isEmpty()) {
            "LSP: $sourceName — no problems"
        } else {
            "LSP: $sourceName — ${diagnostics.size} problem(s)"
        },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Close diagnostics")
        }
    }
}

private fun tokenColor(kind: SyntaxHighlighter.TokenKind, scheme: ColorScheme): Color {
    return if (kind == SyntaxHighlighter.TokenKind.COMMENT) {
        scheme.onSurface.copy(alpha = 0.55f)
    } else if (kind == SyntaxHighlighter.TokenKind.STRING) {
        scheme.tertiary
    } else if (kind == SyntaxHighlighter.TokenKind.KEYWORD) {
        scheme.primary
    } else if (kind == SyntaxHighlighter.TokenKind.NUMBER) {
        scheme.secondary
    } else if (kind == SyntaxHighlighter.TokenKind.FUNCTION) {
        scheme.secondary
    } else if (kind == SyntaxHighlighter.TokenKind.ANNOTATION) {
        scheme.tertiary
    } else if (kind == SyntaxHighlighter.TokenKind.TAG) {
        scheme.primary
    } else {
        scheme.onSurface
    }
}

/** Phase 9: Canvas painting modes. */
enum class CanvasMode { Design, Paint }

/** Phase 9: Art tools. */
enum class ArtTool { Select, Brush, Eraser, Fill, Text, Rectangle, Circle, Line, Sprite }

/** Phase 9: Blend modes for layers. */
enum class BlendMode {
    Normal, Multiply, Screen, Overlay, SoftLight, HardLight,
    ColorDodge, ColorBurn, Difference, Exclusion, Hue, Saturation, Color, Luminosity
}

/** Phase 9: Transform data for selected layer. */
data class TransformData(
    var offset: Offset = Offset.Zero,
    var scale: Float = 1.0f,
    var rotation: Float = 0f,
    var anchor: Offset = Offset.Zero
)

/** Phase 9: A snapshot of the canvas state at a point in time for frame timeline. */
data class FrameSnapshot(
    val layers: List<LayerNode>,
    val designTokens: DesignTokens,
    val exportFormat: ExportFormat,
    val timestamp: Long = System.currentTimeMillis
)

/** Phase 9: Art tool panel with brush, eraser, and transform controls. */
@Composable
fun ArtToolPanel(
    selectedTool: MutableState<ArtTool>,
    color: MutableState<Color>,
    brushSize: MutableState<Dp>,
    opacity: MutableState<Float>,
    blendMode: MutableState<BlendMode>,
    isPixelMode: MutableState<Boolean>,
    onToolSelected: (ArtTool) -> Unit,
    onColorSelected: (Color) -> Unit,
    onBrushSizeSelected: (Dp) -> Unit,
    onOpacitySelected: (Float) -> Unit,
    onBlendModeSelected: (BlendMode) -> Unit,
    onPixelModeToggled: (Boolean) -> Unit,
    onShowAssetPanel: (Boolean) -> Unit,
    onShowExportDialog: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .width(280.dp)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tool selection
        Text(
            text = "Tools",
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (tool in ArtTool.values()) {
                Button(
                    onClick = { onToolSelected(tool) },
                    modifier = Modifier
                        .background(
                            if (selectedTool == tool) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                ) {
                    Text(tool.name)
                }
            }
        }

        // Color picker
        OutlinedTextField(
            value = String(color.value),
            onValueChange = { /* color picker */ },
            label = { Text("Color") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Brush size
        OutlinedTextField(
            value = brushSize.value.toString(),
            onValueChange = { /* brush size */ },
            label = { Text("Brush Size") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Opacity
        OutlinedTextField(
            value = opacity.value.toString(),
            onValueChange = { /* opacity */ },
            label = { Text("Opacity") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Blend mode
        Text("Blend Mode: ${blendMode.name}").copy(
            style = MaterialTheme.typography.bodySmall
        )

        // Pixel mode toggle
        OutlinedTextButton(onClick = { onPixelModeToggled(!isPixelMode) }) {
            Text(
                if (isPixelMode) "Switch to Vector" else "Switch to Pixel"
            )
        }

        // Asset panel toggle
        OutlinedTextButton(onClick = { onShowAssetPanel(!showAssetPanel) }) {
            Text("Assets")
        }

        // Export toggle
        OutlinedTextButton(onClick = { onShowExportDialog(!showExportDialog) }) {
            Text("Export")
        }
    }
}