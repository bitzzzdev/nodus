package com.nodus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nodus.app.ui.settings.SettingsScreen
import com.nodus.app.ui.theme.NodusTheme
import com.nodus.app.ui.home.HomeScreen
import com.nodus.app.ui.home.FolderScreen
import com.nodus.app.ui.canvas.CanvasScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val application = application as NodusApplication
        setContent {
            NodusTheme(settingsRepository = application.container.settingsRepository) {
                NodusApp(application = application)
            }
        }
    }
}

private const val ROUTE_HOME = "home"
private const val ROUTE_CANVAS = "canvas/{boardId}"
private const val ROUTE_FOLDER = "folder/{folderId}"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun NodusApp(
    application: NodusApplication,
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = ROUTE_HOME) {
        composable(ROUTE_HOME) {
            HomeScreen(
                container = application.container,
                onOpenBoard = { boardId ->
                    navController.navigate("canvas/$boardId")
                },
                onOpenFolder = { folderId ->
                    navController.navigate("folder/$folderId")
                },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
            )
        }
        composable(ROUTE_FOLDER) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getString("folderId") ?: return@composable
            FolderScreen(
                folderId = folderId,
                container = application.container,
                onOpenBoard = { boardId ->
                    navController.navigate("canvas/$boardId")
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_CANVAS) { backStackEntry ->
            val boardId = backStackEntry.arguments?.getString("boardId") ?: return@composable
            CanvasScreen(
                boardId = boardId,
                container = application.container,
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settingsRepository = application.container.settingsRepository,
                onBack = { navController.popBackStack() },
            )
        }
    }
}