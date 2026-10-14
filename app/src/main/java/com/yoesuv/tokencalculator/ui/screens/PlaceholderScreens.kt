package com.yoesuv.tokencalculator.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.components.PlaceholderAction
import com.yoesuv.tokencalculator.ui.components.PlaceholderScaffold

@Composable
fun CalculatorScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAddModels: () -> Unit,
    onOpenModelDetails: () -> Unit,
) {
    PlaceholderScaffold(
        title = stringResource(R.string.calculator),
        description = stringResource(R.string.navigation_placeholder),
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlaceholderAction(stringResource(R.string.add_models), onOpenAddModels)
            PlaceholderAction(stringResource(R.string.open_example_model), onOpenModelDetails, outlined = true)
        }
    }
}

@Composable
fun AddModelsScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateBack: () -> Unit,
    onOpenModelDetails: () -> Unit,
) {
    PlaceholderScaffold(
        title = stringResource(R.string.add_models),
        description = stringResource(R.string.add_models_placeholder),
        onNavigateBack = onNavigateBack,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
    ) {
        PlaceholderAction(stringResource(R.string.open_example_model), onOpenModelDetails)
    }
}

@Composable
fun ModelDetailsScreen(
    modelId: String,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateBack: () -> Unit,
    onReturnHome: () -> Unit,
) {
    PlaceholderScaffold(
        title = stringResource(R.string.model_details),
        description = stringResource(R.string.model_details_placeholder),
        onNavigateBack = onNavigateBack,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.model_id_label, modelId))
            PlaceholderAction(stringResource(R.string.return_to_calculator), onReturnHome, outlined = true)
        }
    }
}

@Composable
fun NotFoundScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onReturnHome: () -> Unit,
) {
    PlaceholderScaffold(
        title = stringResource(R.string.page_not_found),
        description = stringResource(R.string.page_not_found_description),
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
    ) {
        PlaceholderAction(stringResource(R.string.return_to_calculator), onReturnHome)
    }
}
