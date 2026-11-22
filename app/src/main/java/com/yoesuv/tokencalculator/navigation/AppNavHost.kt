package com.yoesuv.tokencalculator.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.screens.addmodels.AddModelsScreen
import com.yoesuv.tokencalculator.ui.screens.calculator.CalculatorScreen
import com.yoesuv.tokencalculator.ui.screens.notfound.NotFoundScreen

@Composable
fun AppNavHost(
    initialTarget: InitialTarget,
    windowInfo: AppWindowInfo,
    selectionStore: ModelSelectionStore,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // One-shot per composition, not per saved state: a saved `true` would skip
    // a deep link after process death even though MainActivity re-resolves the
    // launch intent and the NavController starts at Calculator again.
    var initialTargetApplied by remember { mutableStateOf(false) }
    LaunchedEffect(initialTarget) {
        if (!initialTargetApplied) {
            initialTargetApplied = true
            if (initialTarget.route != AppDestination.Calculator.route) {
                navController.navigate(initialTarget.route) { launchSingleTop = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestination.Calculator.route,
        modifier = modifier,
    ) {
        composable(AppDestination.Calculator.route) {
            CalculatorScreen(
                windowInfo = windowInfo,
                selectionStore = selectionStore,
                pendingDetailsModelId = initialTarget.detailsModelId,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onOpenAddModels = {
                    navController.navigate(AppDestination.AddModels.route) { launchSingleTop = true }
                },
            )
        }
        composable(AppDestination.AddModels.route) {
            AddModelsScreen(
                windowInfo = windowInfo,
                selectionStore = selectionStore,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onNavigateBack = { navController.navigateUp() },
            )
        }
        composable(AppDestination.NotFound.route) {
            NotFoundScreen(onReturnHome = { navigateHome(navController) })
        }
    }
}

private fun navigateHome(navController: androidx.navigation.NavController) {
    navController.navigate(AppDestination.Calculator.route) {
        popUpTo(navController.graph.startDestinationId) { inclusive = true }
        launchSingleTop = true
    }
}
