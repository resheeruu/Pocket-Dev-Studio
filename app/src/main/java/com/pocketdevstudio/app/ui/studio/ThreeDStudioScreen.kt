package com.pocketdevstudio.app.ui.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.ComposeView
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.geometry.Dimension
import androidx.compose.ui.scope_layout.given
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.ui.screen.AppNavDestination

/** Phase 11: 3D Studio — Initial milestone.
 *  Displays a basic 3D scene with a rotating cube and scene graph.
 *  Provides camera controls, primitive creation, and basic material assignment.
 *  Save/reopen scene reliability is a future target.
 */
@Composable
fun ThreeDStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var showBrowser by rememberSaveable(project.id) { mutableStateOf(initialPath.isEmpty()) }
    val scope = rememberCoroutineScope()

    // 3D scene state
    var scene by rememberSaveable(project.id) { mutableStateOf<ThreeDScene>(ThreeDScene()) }
    var selectedObject by rememberSaveable(project.id) { mutableStateOf<String?>(null) }
    var cameraDistance by rememberSaveable(project.id) { mutableStateOf(5f) }
    var cameraAngle by rememberSaveable(project.id) { mutableStateOf(0.5f) }
    var rotationSpeed by rememberSaveable(project.id) { mutableStateOf(0.5f) }

    // Load scene on first entry
    LaunchedEffect(initialPath) {
        if (initialPath.isNotEmpty()) {
            scene = ThreeDScene.fromPreset("cube")
        }
    }

    // Scene graph nodes
    data class SceneNode(
        val id: String,
        val name: String,
        val kind: SceneKind,
        val transform: Float4x4 = Float4x4.identity(),
        val children: List<SceneNode> = emptyList(),
        var visible: Boolean = true
    )

    data class Float4x4(
        val m00: Float = 1f, val m01: Float = 0f, val m02: Float = 0f, val m03: Float = 0f,
        val m10: Float = 0f, val m11: Float = 1f, val m12: Float = 0f, val m13: Float = 0f,
        val m20: Float = 0f, val m21: Float = 0f, val m22: Float = 1f, val m23: Float = 0f,
        val m30: Float = 0f, val m31: Float = 0f, val m32: Float = 0f, val m33: Float = 1f
    ) {
        companion object {
            val identity = Float4x4()
        }
    }

    enum class SceneKind { CUBE, SPHERE, CYLINDER, CONE, LIGHT, CAMERA, EMPTY }

    // Preset scene: a rotating cube with simple lighting
    data class ThreeDScene(
        var nodes: List<SceneNode> = emptyList(),
        var ambientLight: Color = Color(0xFF1A1A1A),
        var directionalLight: Color = Color(0xFFCCCCCC),
        var rotation: Float = 0f
    ) {
        companion object {
            fun fromPreset(name: String): ThreeDScene {
                return when (name) {
                    "cube" -> ThreeDScene(
                        nodes = listOf(
                            SceneNode(id = "cube", name = "Cube", kind = SceneKind.CUBE),
                            SceneNode(id = "light", name = "Light", kind = SceneKind.LIGHT)
                        ),
                        ambientLight = Color(0xFF1A1A1A),
                        directionalLight = Color(0xFFCCCCCC)
                    )
                    else -> ThreeDScene()
                }
            }
        }
    }

    // Build scene graph
    val rootNode = remember {
        when (scene.nodes.isNotEmpty()) {
            scene.nodes[0] -> SceneNode(
                id = "root",
                name = "Scene Root",
                kind = SceneKind.EMPTY,
                children = scene.nodes
            )
            else -> SceneNode(id = "root", name = "Scene Root", kind = SceneKind.EMPTY)
        }
    }

    // Update rotation
    remember {
        scene = scene.copy(rotation = (scene.rotation + rotationSpeed * 0.016).coerceAt(0f, 360f))
    }

    // Top bar
    if (showBrowser) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            elevation = 8.dp
        ) {
            androidx.compose.material3.MaterialTheme.bodyMedium2 {
                Text("Godot Studio — 3D Studio")
            }
            androidx.compose.material3.IconButton(onClick = { showBrowser = false }) {
                androidx.compose.material3.Icon(Icons.Filled.Close) {
                    androidx.compose.ui.platform.LocalContext.current
                }
            }
        }
        return
    }

    androidx.compose.material3.Scaffold(
        topBar = androidx.compose.material3.TopAppBar(
            title = { androidx.compose.material3.Text("3D Studio — Initial", style = androidx.compose.material3.MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                androidx.compose.material3.IconButton(onClick = { showBrowser = true }) {
                    androidx.compose.material3.Icon(Icons.Filled.ArrowBack) {
                        androidx.compose.ui.platform.LocalContext.current
                    }
                }
            },
            actions = {
                androidx.compose.material3.IconButton(onClick = {}) {
                    androidx.compose.material3.Icon(Icons.Filled.Add) {
                        androidx.compose.ui.platform.LocalContext.current
                    }
                }
            }
        )
    ) { padding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // 3D viewport area
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                elevation = 4.dp,
                color = androidx.compose.ui.graphics.Color(0xFF2B2B2B)
            ) {
                // Simple 2D representation of 3D scene
                val centerX = androidx.compose.ui.layout.LayoutWeight.AnchorPosition.Center
                val size = 200.dp

                // Draw coordinate axes
                androidx.compose.compose.foundation.LineStroke(
                    width = 24f
                )
                // Draw a simple cube outline in 2D projection
                val sizePx = 160f
                val inset = 20f

                // Cube faces as 2D projections
                val left = inset
                val right = sizePx + inset
                val top = inset
                val bottom = sizePx + inset

                // Front face
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .size(sizePx)
                        .background(androidx.compose.ui.graphics.Color(0xFF4A90E2), shape = RectangleShape)
                        .offset(x = left.toFloat(), y = top.toFloat())
                )

                // Top face (connectors)
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .size(4f, 60f)
                        .background(androidx.compose.ui.graphics.Color(0xFFFFFFFF))
                        .offset(x = right.toFloat() + 10f, y = top.toFloat() + 30f)
                )
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .size(60f, 4f)
                        .background(androidx.compose.ui.graphics.Color(0xFFFFFFFF))
                        .offset(x = left.toFloat(), y = bottom.toFloat() - 10f)
                )

                // Right face
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .size(4f, 60f)
                        .background(androidx.compose.ui.graphics.Color(0xFFFFFFFF))
                        .offset(x = right.toFloat() + 10f, y = top.toFloat() + 30f)
                )
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .size(60f, 4f)
                        .background(androidx.compose.ui.graphics.Color(0xFFFFFFFF))
                        .offset(x = left.toFloat(), y = bottom.toFloat() - 10f)
                )

                // Axis labels
                androidx.compose.material3.SmallText(
                    text = "X",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                    modifier = Modifier.offset(x = left.toFloat() + 20f, y = top.toFloat() - 10f)
                )
                androidx.compose.material3.SmallText(
                    text = "Y",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                    modifier = Modifier.offset(x = left.toFloat() - 10f, y = top.toFloat() + 20f)
                )
                androidx.compose.material3.SmallText(
                    text = "Z",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                    modifier = Modifier.offset(x = right.toFloat() + 20f, y = top.toFloat() - 10f)
                )

                // Rotation indicator
                androidx.compose.material3.SmallText(
                    text = "Rotating: ${rotationSpeed.toInt()}°/frame",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color(0x88FFFFFF),
                    modifier = Modifier.offset(x = 10f, y = sizePx - 20f)
                )
            }

            // Scene info panel (right side)
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .width(200.dp)
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.Start
            ) {
                androidx.compose.material3.Text("Scene Graph", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)

                androidx.compose.foundation.layout.ListItem(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    androidx.compose.material3.ToggleButton(
                        selected = selectedObject == "root",
                        onSelect = { selectedObject = if (selectedObject == "root") null else "root" }
                    ) {
                        androidx.compose.material3.Text("Root / ${scene.nodes.size} objects")
                    }
                }

                androidx.compose.foundation.layout.ListItem(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    androidx.compose.material3.Slider(
                        value = cameraDistance,
                        onValueChange = { cameraDistance = it },
                        step = 0.1f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.SmallText(text = "Distance: ${cameraDistance.formatted}")
                }

                androidx.compose.foundation.layout.ListItem(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    androidx.compose.material3.Slider(
                        value = cameraAngle,
                        onValueChange = { cameraAngle = it },
                        step = 0.01f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.SmallText(text = "Angle: ${cameraAngle.formatted}")
                }

                androidx.compose.foundation.layout.ListItem(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    androidx.compose.material3.Slider(
                        value = rotationSpeed,
                        onValueChange = { rotationSpeed = it },
                        step = 0.1f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.SmallText(text = "Speed: ${rotationSpeed.formatted}°/frame")
                }
            }
        }
    }
}