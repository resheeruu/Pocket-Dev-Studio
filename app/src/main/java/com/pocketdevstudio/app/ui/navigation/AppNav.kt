package com.pocketdevstudio.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pocketdevstudio.app.PocketApp
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.ui.runtime.RunCommandScreen
import com.pocketdevstudio.app.ui.screens.DashboardScreen
import com.pocketdevstudio.app.ui.screens.SettingsScreen
import com.pocketdevstudio.app.ui.terminal.TerminalStudioScreen
import com.pocketdevstudio.app.ui.workspace.EditorScreen
import com.pocketdevstudio.app.ui.workspace.WorkspaceBrowserScreen
import kotlinx.coroutines.flow.first

object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val RUN = "run"
    const val TERMINAL = "terminal"
    const val BROWSER = "browser/{projectId}"
    const val EDITOR = "editor/{projectId}?path={path}"

    fun browser(projectId: Long) = "browser/$projectId"
    fun editor(projectId: Long, filePath: String) =
        "editor/$projectId?path=${android.net.Uri.encode(filePath)}"
}

@Composable
fun AppNav() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenRun = { navController.navigate(Routes.RUN) },
                onOpenTerminal = { navController.navigate(Routes.TERMINAL) },
                onOpenProject = { id -> navController.navigate(Routes.browser(id)) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.RUN) {
            RunCommandScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.TERMINAL) {
            TerminalStudioScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.BROWSER,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                WorkspaceBrowserScreen(
                    project = project,
                    onOpenFile = { path ->
                        navController.navigate(Routes.editor(projectId, path))
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType },
                navArgument("path") { defaultValue = "" }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            val path = entry.arguments?.getString("path") ?: return@composable
            LoadProject(projectId) { project ->
                EditorScreen(
                    project = project,
                    filePath = path,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun LoadProject(projectId: Long, content: @Composable (ProjectEntity) -> Unit) {
    val app = LocalContext.current.applicationContext as PocketApp
    val project by produceState<ProjectEntity?>(initialValue = null, projectId) {
        value = app.projectRepository.getProject(projectId).first()
    }
    val loaded = project ?: return
    content(loaded)
}
