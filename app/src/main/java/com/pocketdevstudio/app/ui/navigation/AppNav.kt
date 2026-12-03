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
import com.pocketdevstudio.app.ui.ai.CommandCenterScreen
import com.pocketdevstudio.app.ui.dev.ApiRequestScreen
import com.pocketdevstudio.app.ui.dev.DbViewerScreen
import com.pocketdevstudio.app.ui.dev.ServerScreen
import com.pocketdevstudio.app.ui.git.GitCenterScreen
import com.pocketdevstudio.app.ui.runtime.RunCommandScreen
import com.pocketdevstudio.app.ui.screens.DashboardScreen
import com.pocketdevstudio.app.ui.screens.SettingsScreen
import com.pocketdevstudio.app.ui.terminal.TerminalStudioScreen
import com.pocketdevstudio.app.ui.studio.CodeStudioScreen
import com.pocketdevstudio.app.ui.game.studio.GodotStudioScreen
import com.pocketdevstudio.app.ui.studio.ThreeDStudioScreen
import com.pocketdevstudio.app.ui.workstation.WorkstationStudioScreen
import com.pocketdevstudio.app.ui.export.ExportScreen
import kotlinx.coroutines.flow.first

object Routes {
    const val DESIGN = "design/{projectId}?path={path}"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val RUN = "run"
    const val TERMINAL = "terminal"
    const val STUDIO = "studio/{projectId}?path={path}"
    const val GODOT = "godot/{projectId}?path={path}"
    const val THREE_D = "3d/{projectId}"
    const val WORKSTATION = "workstation/{projectId}"
    const val EXPORT = "export/{projectId}"
    const val AI = "ai/{projectId}"
    const val GIT = "git/{projectId}"
    const val API = "api"
    const val DB = "db/{projectId}"
    const val SERVER = "server/{projectId}"

    fun studio(projectId: Long, filePath: String = "") =
        "studio/$projectId?path=${android.net.Uri.encode(filePath)}"
    fun design(projectId: Long, filePath: String = "") =
        "design/$projectId?path=${android.net.Uri.encode(filePath)}"

    fun ai(projectId: Long) = "ai/$projectId"

    fun git(projectId: Long) = "git/$projectId"

    fun db(projectId: Long) = "db/$projectId"

    fun server(projectId: Long) = "server/$projectId"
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
                onOpenProject = { id -> navController.navigate(Routes.studio(id)) },
                onOpenAi = { id -> navController.navigate(Routes.ai(id)) },
                onOpenGit = { id -> navController.navigate(Routes.git(id)) },
                onOpenApi = { navController.navigate(Routes.API) },
                onOpenDb = { id -> navController.navigate(Routes.db(id)) },
                onOpenServer = { id -> navController.navigate(Routes.server(id)) }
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
        composable(Routes.API) {
            ApiRequestScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.STUDIO,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType },
                navArgument("path") { defaultValue = "" }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            val path = entry.arguments?.getString("path") ?: return@composable
            LoadProject(projectId) { project ->
                CodeStudioScreen(
                    project = project,
                    initialPath = path,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.GODOT,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType },
                navArgument("path") { defaultValue = "" }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            val path = entry.arguments?.getString("path") ?: return@composable
            LoadProject(projectId) { project ->
                GodotStudioScreen(
                    project = project,
                    initialPath = path,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.THREE_D,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                ThreeDStudioScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.WORKSTATION,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                WorkstationStudioScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.EXPORT,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                ExportScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.DESIGN,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType },
                navArgument("path") { defaultValue = "" }
            )
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            val path = entry.arguments?.getString("path") ?: return@composable
            LoadProject(projectId) { project ->
                CodeStudioScreen(
                    project = project,
                    initialPath = path,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.AI,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                CommandCenterScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.GIT,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                GitCenterScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.DB,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                DbViewerScreen(
                    project = project,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Routes.SERVER,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { entry ->
            val projectId = entry.arguments?.getLong("projectId") ?: return@composable
            LoadProject(projectId) { project ->
                ServerScreen(
                    project = project,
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
