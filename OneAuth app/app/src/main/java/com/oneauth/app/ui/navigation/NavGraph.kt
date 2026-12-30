package com.oneauth.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.oneauth.app.ui.auth.AuthScreen
import com.oneauth.app.ui.passwords.PasswordScreen
import com.oneauth.app.ui.settings.SettingsScreen
import com.oneauth.app.ui.settings.BackupScreen
import com.oneauth.app.ui.settings.RestoreScreen
import com.oneauth.app.ui.auth.ScanQrScreen
import com.oneauth.app.ui.sync.SyncScreen

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Auth.route,
    onTabChange: (Int) -> Unit,
    // Lifted add-trigger state so TopIslandBar can open sheets inside screens
    triggerAdd: Boolean = false,
    onAddHandled: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(200)) }
    ) {
        composable(Screen.Auth.route) {
            onTabChange(0)
            AuthScreen(
                onScanQr = { navController.navigate(Screen.ScanQr.route) },
                triggerAdd = triggerAdd,
                onAddHandled = onAddHandled
            )
        }

        composable(Screen.Passwords.route) {
            onTabChange(1)
            PasswordScreen(
                triggerAdd = triggerAdd,
                onAddHandled = onAddHandled
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateBackup = { navController.navigate(Screen.Backup.route) },
                onNavigateRestore = { navController.navigate(Screen.Restore.route) },
                onNavigateSyncPC = { navController.navigate(Screen.SyncPC.route) }
            )
        }

        composable(Screen.ScanQr.route) {
            ScanQrScreen(
                onQrScanned = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Backup.route) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.Restore.route) {
            RestoreScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.SyncPC.route) {
            SyncScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
