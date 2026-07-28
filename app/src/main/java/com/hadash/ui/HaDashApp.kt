package com.hadash.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hadash.ui.components.AppBackground
import com.hadash.ui.screens.AddCardDialog
import com.hadash.ui.screens.AppearanceScreen
import com.hadash.ui.screens.CardEditorScreen
import com.hadash.ui.screens.DashboardScreen
import com.hadash.ui.screens.NEW_CARD_PREFIX
import com.hadash.ui.screens.SettingsScreen
import com.hadash.ui.screens.SetupScreen
import com.hadash.ui.theme.HaDashTheme

private object Routes {
    const val SETUP = "setup"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val EDITOR = "editor/{pageId}/{cardId}"

    fun editor(pageId: String, cardId: String) = "editor/$pageId/$cardId"
}

@Composable
fun HaDashApp() {
    val viewModel: AppViewModel = viewModel()
    val config by viewModel.config.collectAsState()
    val connection by viewModel.connection.collectAsState()
    val loaded by viewModel.configLoaded.collectAsState()

    HaDashTheme(theme = config.theme) {
        if (!loaded) {
            AppBackground {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            return@HaDashTheme
        }

        PauseLiveUpdatesWhenInBackground(viewModel)

        val navController = rememberNavController()
        var addCardForPage by remember { mutableStateOf<String?>(null) }

        NavHost(
            navController = navController,
            startDestination = if (connection.isConfigured) Routes.DASHBOARD else Routes.SETUP,
        ) {
            composable(Routes.SETUP) {
                SetupScreen(
                    viewModel = viewModel,
                    onConnected = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                        }
                    },
                )
            }

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    viewModel = viewModel,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onEditCard = { pageId, cardId ->
                        navController.navigate(Routes.editor(pageId, cardId))
                    },
                    onAddCard = { pageId -> addCardForPage = pageId },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                    onOpenConnection = { navController.navigate(Routes.SETUP) },
                    onDisconnected = {
                        navController.navigate(Routes.SETUP) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }

            composable(Routes.APPEARANCE) {
                AppearanceScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = Routes.EDITOR,
                arguments = listOf(
                    navArgument("pageId") { type = NavType.StringType },
                    navArgument("cardId") { type = NavType.StringType },
                ),
            ) { entry ->
                CardEditorScreen(
                    viewModel = viewModel,
                    pageId = entry.arguments?.getString("pageId").orEmpty(),
                    cardId = entry.arguments?.getString("cardId").orEmpty(),
                    onDone = { navController.popBackStack() },
                )
            }
        }

        addCardForPage?.let { pageId ->
            AddCardDialog(
                onDismiss = { addCardForPage = null },
                onPick = { type ->
                    addCardForPage = null
                    navController.navigate(Routes.editor(pageId, NEW_CARD_PREFIX + type.name))
                },
            )
        }
    }
}

/** Drops the WebSocket while the app is backgrounded and reconnects on return. */
@Composable
private fun PauseLiveUpdatesWhenInBackground(viewModel: AppViewModel) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.resumeLiveUpdates()
                Lifecycle.Event.ON_STOP -> viewModel.pauseLiveUpdates()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
