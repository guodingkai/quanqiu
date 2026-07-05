package com.aicompanion.app.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aicompanion.app.data.repo.AppRepository
import com.aicompanion.app.ui.chat.ChatScreen
import com.aicompanion.app.ui.chat.ChatViewModel
import com.aicompanion.app.ui.settings.SettingsScreen
import com.aicompanion.app.ui.toolbox.ToolboxScreen

object Routes {
    const val CHAT = "chat"
    const val SETTINGS = "settings"
    const val TOOLBOX = "toolbox"
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repo = remember { AppRepository.get(context) }

    NavHost(navController = navController, startDestination = Routes.CHAT) {
        composable(Routes.CHAT) {
            ChatScreen(
                repo = repo,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenToolbox = { navController.navigate(Routes.TOOLBOX) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(repo = repo, onBack = { navController.popBackStack() })
        }
        composable(Routes.TOOLBOX) {
            ToolboxScreen(repo = repo, onBack = { navController.popBackStack() })
        }
    }
}
