package com.rork.scribblescan.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rork.scribblescan.ui.ScanViewModel
import com.rork.scribblescan.ui.screens.HomeScreen
import com.rork.scribblescan.ui.screens.ResultScreen

private const val HOME = "home"
private const val RESULT = "result/{scanId}"

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val viewModel: ScanViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // When a scan finishes, jump straight to its result.
    LaunchedEffect(state.activeResultId) {
        val id = state.activeResultId
        if (id != null) {
            viewModel.consumeActiveResult()
            navController.navigate("result/$id")
        }
    }

    NavHost(
        navController = navController,
        startDestination = HOME,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) },
    ) {
        composable(HOME) {
            HomeScreen(
                viewModel = viewModel,
                onOpenResult = { id -> navController.navigate("result/$id") },
            )
        }
        composable(RESULT) { backStackEntry ->
            val scanId = backStackEntry.arguments?.getString("scanId")
            ResultScreen(
                scan = viewModel.resultById(scanId),
                onBack = { navController.popBackStack() },
                onDelete = { id -> viewModel.deleteScan(id) },
            )
        }
    }
}
