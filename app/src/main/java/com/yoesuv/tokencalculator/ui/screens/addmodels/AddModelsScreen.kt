package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddModelsScreen(
    windowInfo: AppWindowInfo,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddModelsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val filtered = viewModel.catalog.filter { model ->
        state.searchQuery.isBlank() ||
            model.name.contains(state.searchQuery, ignoreCase = true) ||
            model.provider.contains(state.searchQuery, ignoreCase = true)
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_models)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.navigate_up),
                        )
                    }
                },
                actions = {
                    ThemeTogglePill(
                        darkTheme = darkTheme,
                        onToggle = onToggleTheme,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { insets ->
        when (windowInfo.mode) {
            AppLayoutMode.TwoPane -> AddModelsTwoPane(
                state = state,
                filtered = filtered,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                viewModel = viewModel,
            )
            AppLayoutMode.Tabletop -> AddModelsTabletop(
                state = state,
                filtered = filtered,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                viewModel = viewModel,
            )
            AppLayoutMode.Stacked -> AddModelsStacked(
                state = state,
                filtered = filtered,
                contentPadding = insets,
                onDone = onNavigateBack,
                viewModel = viewModel,
            )
        }
    }

    // Model details: modal sheet (Part 08).
    state.detailsModelId?.let { modelId ->
        val sheetState = rememberModalBottomSheetState()
        LaunchedEffect(Unit) { sheetState.expand() }
        ModalBottomSheet(
            onDismissRequest = viewModel::onDetailsDismissed,
            sheetState = sheetState,
        ) {
            ModelDetailsContent(
                model = viewModel.catalog.firstOrNull { it.id == modelId },
                onDismiss = viewModel::onDetailsDismissed,
            )
        }
    }
}

@Composable
private fun AddModelsHeader(
    state: AddModelsUiState,
    selectedModels: List<CatalogModel>,
    onQueryChanged: (String) -> Unit,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChanged,
            modifier = Modifier
                .fillMaxWidth()
                .solidFocusRing(),
            label = { Text(stringResource(R.string.search_models)) },
            singleLine = true,
        )
        if (selectedModels.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                selectedModels.forEach { model ->
                    FilterChip(
                        selected = true,
                        onClick = { onChipClick(model.id) },
                        label = { Text(model.name) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.remove_model),
                                modifier = Modifier.height(16.dp).width(16.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelRow(
    model: CatalogModel,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                Text(model.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    model.provider,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onOpenDetails,
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = stringResource(R.string.model_details),
                )
            }
        }
    }
}

@Composable
private fun DoneButton(
    selectedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CtaButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.done_count, selectedCount, AddModelsViewModel.MAX_SELECTED))
    }
}

// Stacked: search + chips pinned at the top, list scrolls, Done at the bottom.
@Composable
private fun AddModelsStacked(
    state: AddModelsUiState,
    filtered: List<CatalogModel>,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    viewModel: AddModelsViewModel,
) {
    val selectedModels = viewModel.catalog.filter { it.id in state.selectedModelIds }
    Column(modifier = Modifier.fillMaxSize()) {
        AddModelsHeader(
            state = state,
            selectedModels = selectedModels,
            onQueryChanged = viewModel::onSearchQueryChanged,
            onChipClick = viewModel::onToggleSelect,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    start = 20.dp,
                    end = 20.dp,
                ),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp),
        ) {
            items(filtered, key = { it.id }) { model ->
                ModelRow(
                    model = model,
                    selected = model.id in state.selectedModelIds,
                    onToggle = { viewModel.onToggleSelect(model.id) },
                    onOpenDetails = { viewModel.onOpenDetails(model.id) },
                )
            }
            item { Spacer(Modifier.height(contentPadding.calculateBottomPadding())) }
        }
        DoneButton(
            selectedCount = state.selectedModelIds.size,
            onClick = onDone,
        )
    }
}

// Two-pane: search + list on the left, selected chips + Done on the right.
@Composable
private fun AddModelsTwoPane(
    state: AddModelsUiState,
    filtered: List<CatalogModel>,
    windowInfo: AppWindowInfo,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    viewModel: AddModelsViewModel,
) {
    val selectedModels = viewModel.catalog.filter { it.id in state.selectedModelIds }
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                    start = 20.dp,
                ),
        ) {
            AddModelsHeader(
                state = state,
                selectedModels = emptyList(),
                onQueryChanged = viewModel::onSearchQueryChanged,
                onChipClick = viewModel::onToggleSelect,
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp),
            ) {
                items(filtered, key = { it.id }) { model ->
                    ModelRow(
                        model = model,
                        selected = model.id in state.selectedModelIds,
                        onToggle = { viewModel.onToggleSelect(model.id) },
                        onOpenDetails = { viewModel.onOpenDetails(model.id) },
                    )
                }
                item { Spacer(Modifier.height(contentPadding.calculateBottomPadding())) }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.38f)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                    end = 20.dp,
                ),
        ) {
            selectedModels.forEach { model ->
                FilterChip(
                    selected = true,
                    onClick = { viewModel.onToggleSelect(model.id) },
                    label = { Text(model.name) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.model_selected),
                            modifier = Modifier.height(16.dp).width(16.dp),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            DoneButton(selectedCount = state.selectedModelIds.size, onClick = onDone)
        }
    }
}

// Tabletop: list in the upper panel, Done + count in the lower panel (Part 08).
@Composable
private fun AddModelsTabletop(
    state: AddModelsUiState,
    filtered: List<CatalogModel>,
    windowInfo: AppWindowInfo,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    viewModel: AddModelsViewModel,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(windowInfo.plan.tableSplitDp.dp),
        ) {
            AddModelsHeader(
                state = state,
                selectedModels = emptyList(),
                onQueryChanged = viewModel::onSearchQueryChanged,
                onChipClick = viewModel::onToggleSelect,
                modifier = Modifier.padding(top = contentPadding.calculateTopPadding(), start = 20.dp, end = 20.dp),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp),
            ) {
                items(filtered, key = { it.id }) { model ->
                    ModelRow(
                        model = model,
                        selected = model.id in state.selectedModelIds,
                        onToggle = { viewModel.onToggleSelect(model.id) },
                        onOpenDetails = { viewModel.onOpenDetails(model.id) },
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.done_count, state.selectedModelIds.size, AddModelsViewModel.MAX_SELECTED),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(start = 20.dp),
            )
            DoneButton(selectedCount = state.selectedModelIds.size, onClick = onDone)
        }
    }
}

@Composable
private fun ModelDetailsContent(model: CatalogModel?, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(model?.name ?: "", style = MaterialTheme.typography.titleLarge)
        model?.let {
            Text(
                it.provider,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "${stringResource(R.string.input_price)}: " +
                        stringResource(model.priceInputRes),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "${stringResource(R.string.output_price)}: " +
                        stringResource(model.priceOutputRes),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.model_details_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    }
}
