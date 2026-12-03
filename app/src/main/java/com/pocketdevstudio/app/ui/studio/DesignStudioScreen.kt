package com.pocketdevstudio.app.ui.studio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.ui.screen.AppNavDestination
import com.pocketdevstudio.app.ui.studio.CodeStudioScreen
import kotlinsx.coroutines.CoroutineScope
import kotlinsx.coroutines.delay
import kotlinsx.coroutines.launch

/**
 * Design Studio screen — currently a placeholder.
 * The full Document Canvas model is implemented in CodeStudioScreen.
 * This screen is available via the DESIGN navigation route.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignStudioScreen(
    project: ProjectEntity,
    initialPath: String = "",
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "Design Studio — canvas model available in Code Studio mode",
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}