package com.yoesuv.tokencalculator.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yoesuv.tokencalculator.ui.screens.AddModelsScreen
import com.yoesuv.tokencalculator.ui.screens.CalculatorScreen
import com.yoesuv.tokencalculator.ui.screens.ModelDetailsScreen
import com.yoesuv.tokencalculator.ui.screens.NotFoundScreen

@Composable
fun AppNavHost(
    initialRoute: String,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    var initialTargetApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialRoute) {
        if (!initialTargetApplied) {
            initialTargetApplied = true
            if (initialRoute != AppDestination.Calculator.route) {
                navController.navigate(initialRoute) { launchSingleTop = true }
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
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onOpenAddModels = {
                    navController.navigate(AppDestination.AddModels.route) { launchSingleTop = true }
                },
                onOpenModelDetails = {
                    navController.navigate(AppDestination.modelDetailsRoute("example-model")) { launchSingleTop = true }
                },
            )
        }
        composable(AppDestination.AddModels.route) {
            AddModelsScreen(
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onNavigateBack = { navController.navigateUp() },
                onOpenModelDetails = {
                    navController.navigate(AppDestination.modelDetailsRoute("example-model")) { launchSingleTop = true }
                },
            )
        }
        composable(
            route = AppDestination.ModelDetails.route,
            arguments = listOf(navArgument(AppDestination.MODEL_ID_ARGUMENT) { type = NavType.StringType }),
        ) { entry ->
            val modelId = entry.arguments?.getString(AppDestination.MODEL_ID_ARGUMENT)
            if (AppDestination.isValidModelId(modelId)) {
                ModelDetailsScreen(
                    modelId = modelId.orEmpty(),
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onNavigateBack = { navController.navigateUp() },
                    onReturnHome = { navigateHome(navController) },
                )
            } else {
                NotFoundScreen(darkTheme = darkTheme, onToggleTheme = onToggleTheme) { navigateHome(navController) }
            }
        }
        composable(AppDestination.NotFound.route) {
            NotFoundScreen(darkTheme = darkTheme, onToggleTheme = onToggleTheme) { navigateHome(navController) }
        }
    }
}

private fun navigateHome(navController: androidx.navigation.NavController) {
    navController.navigate(AppDestination.Calculator.route) {
        popUpTo(navController.graph.startDestinationId) { inclusive = true }
        launchSingleTop = true
    }
}
