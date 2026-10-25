package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.WidthSizeClass
import com.yoesuv.tokencalculator.data.CurrencyPreferenceStore
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.Fx
import com.yoesuv.tokencalculator.domain.PriceOverrideMap
import com.yoesuv.tokencalculator.domain.SelectionState
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.components.ProviderMark
import com.yoesuv.tokencalculator.ui.components.elevatedCardBorder
import com.yoesuv.tokencalculator.ui.components.elevatedCardColors
import com.yoesuv.tokencalculator.ui.components.sectionCardElevation
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill
import com.yoesuv.tokencalculator.ui.screens.calculator.DEFAULT_CURRENCY

/**
 * Add models — the picker surface (Part 04 + Part 08). Reads the shared
 * [ModelSelectionStore]: one catalog for the calculator and this screen, one
 * selection, one limit notice. Store access mirrors the Vite
 * `useModelSelection()` hook destructuring; the search query is screen-local
 * (Vite keeps `query` in `ModelPickerSection` too).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddModelsScreen(
    windowInfo: AppWindowInfo,
    selectionStore: ModelSelectionStore,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddModelsViewModel = viewModel(),
) {
    // One-time store attachment (the Vite hook is ambient; here it is a param).
    LaunchedEffect(selectionStore) { viewModel.attachStore(selectionStore) }

    val state by viewModel.uiState.collectAsState()
    val selection by selectionStore.selection.collectAsState()
    val catalog by selectionStore.catalogState.collectAsState()
    val status by selectionStore.statusState.collectAsState()
    val errorMessage by selectionStore.errorMessageState.collectAsState()
    val catalogRates by selectionStore.ratesState.collectAsState()
    val priceOverrides by selectionStore.priceOverrides.collectAsState()

    // The details sheet prices in the active display currency (Vite App passes
    // the same `fx` to the picker as to the balance section). The preference is
    // read from DataStore — the calculator owns changing it; this screen only
    // reads it, so an entry here always matches the calculator's rates.
    val context = LocalContext.current
    val storedCurrency by remember(context) { CurrencyPreferenceStore.currency(context) }
        .collectAsState(initial = null)
    val currencyCode = storedCurrency ?: DEFAULT_CURRENCY
    val fx = remember(currencyCode, catalogRates) { makeFx(currencyCode, catalogRates) }

    // Search filters display name, full name, and provider, case-insensitively
    // (Vite: `${displayName} ${fullName} ${provider}`.toLowerCase().includes).
    val filtered = catalog.filter { model ->
        val query = state.searchQuery.trim().lowercase()
        query.isBlank() ||
            model.displayName.lowercase().contains(query) ||
            model.fullName.lowercase().contains(query) ||
            model.provider.lowercase().contains(query)
    }
    val selectedIds = selection.ids.toSet()

    // Part 04: every blocked pick must be announced, even when the visible
    // notice is already up (Vite re-keys a hidden live region per attempt).
    // announceForAccessibility fires on each alerts bump — the visible text
    // alone would only announce once.
    val view = LocalView.current
    val limitNoticeText = stringResource(R.string.model_limit_reached, CatalogContract.MAX_SELECTED)
    LaunchedEffect(selection.alerts) {
        if (selection.alerts > 0) view.announceForAccessibility(limitNoticeText)
    }

    // Inline details column only at Expanded width. Medium two-pane keeps the
    // list and chips at usable widths and uses the sheet (Part 08).
    val inlineDetails = windowInfo.mode == AppLayoutMode.TwoPane &&
        windowInfo.sizeClass.widthSizeClass == WidthSizeClass.Expanded

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_models)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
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
                fx = fx,
                priceOverrides = priceOverrides,
                inlineDetails = inlineDetails,
                onCloseDetails = viewModel::onDetailsDismissed,
                selection = selection,
                catalog = catalog,
                filtered = filtered,
                status = status,
                errorMessage = errorMessage,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                store = selectionStore,
                viewModel = viewModel,
            )
            AppLayoutMode.Tabletop -> AddModelsTabletop(
                state = state,
                selection = selection,
                catalog = catalog,
                filtered = filtered,
                status = status,
                errorMessage = errorMessage,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                store = selectionStore,
                viewModel = viewModel,
            )
            AppLayoutMode.Stacked -> AddModelsStacked(
                state = state,
                selection = selection,
                catalog = catalog,
                filtered = filtered,
                status = status,
                errorMessage = errorMessage,
                contentPadding = insets,
                onDone = onNavigateBack,
                store = selectionStore,
                viewModel = viewModel,
            )
        }
    }

    // Model details: modal sheet everywhere except inline Expanded two-pane,
    // where the details column sits inside the TwoPane row.
    state.detailsModelId?.let { modelId ->
        if (!inlineDetails) {
            // skipPartiallyExpanded: open at full height so Close/prices are visible without scrolling.
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            LaunchedEffect(Unit) { sheetState.expand() }
            ModalBottomSheet(
                onDismissRequest = viewModel::onDetailsDismissed,
                sheetState = sheetState,
            ) {
                ModelDetailsContent(
                    model = selectionStore.modelById(modelId),
                    fx = fx,
                    priceOverrides = priceOverrides,
                    onSavePrice = { kind, cents ->
                        selectionStore.setPriceOverride(modelId, kind, cents)
                    },
                    onDismiss = viewModel::onDetailsDismissed,
                )
            }
        }
    }
}

/**
 * Inline details column (Expanded TwoPane): the info action shows the same
 * [ModelDetailsContent] between the list and the chips column. It has no header
 * of its own, because the content already shows the model name and a Close button.
 * Its width is a weight, so it follows the window instead of a fixed 340dp.
 * The content scrolls itself, so this column must not scroll.
 */
@Composable
private fun AddModelsDetailsPane(
    modelId: String,
    fx: Fx,
    priceOverrides: PriceOverrideMap,
    onClose: () -> Unit,
    store: ModelSelectionStore,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ModelDetailsContent(
            model = store.modelById(modelId),
            fx = fx,
            priceOverrides = priceOverrides,
            onSavePrice = { kind, cents -> store.setPriceOverride(modelId, kind, cents) },
            onDismiss = onClose,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Search field + the 5-slot selection strip (Part 04, Vite `ModelSlot`):
 * filled slots are removable chips in slot order; empty slots offer an add
 * action that selects the first unselected model (visible results first,
 * then the whole catalog), disabled while the catalog loads or when all
 * models are selected.
 */
@Composable
private fun AddModelsHeader(
    state: AddModelsUiState,
    selectedModels: List<CatalogModel>,
    status: SelectionStatus,
    anyFree: Boolean,
    onQueryChanged: (String) -> Unit,
    onChipClick: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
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
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.clear_search),
                        )
                    }
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            repeat(CatalogContract.MAX_SELECTED) { slot ->
                val model = selectedModels.getOrNull(slot)
                if (model != null) {
                    FilterChip(
                        selected = true,
                        onClick = { onChipClick(model.id) },
                        label = { Text(model.displayName) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.remove_model_name, model.displayName),
                                modifier = Modifier.height(16.dp).width(16.dp),
                            )
                        },
                    )
                } else {
                    FilterChip(
                        selected = false,
                        enabled = status == SelectionStatus.Ready && anyFree,
                        onClick = onAddFirstAvailable,
                        label = { Text(stringResource(R.string.add_model_slot)) },
                    )
                }
            }
        }
    }
}

/**
 * One catalog row (Vite `ModelCard`): checkbox + names + info action. The
 * whole card also toggles like the web tile, while the info button is a
 * non-toggling sibling action.
 */
@Composable
private fun ModelRow(
    model: CatalogModel,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    ElevatedCard(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .sectionShadow(shape = RoundedCornerShape(20.dp))
            .elevatedCardBorder(shape = RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
            )
            ProviderMark(model.provider)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp, horizontal = 8.dp),
            ) {
                Text(model.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    model.fullName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onOpenDetails,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.model_details_name, model.displayName),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
        Text(stringResource(R.string.done_count, selectedCount, CatalogContract.MAX_SELECTED))
    }
}

// Stacked: search + chips pinned at the top, list scrolls, Done at the bottom.
@Composable
private fun AddModelsStacked(
    state: AddModelsUiState,
    selection: SelectionState,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    status: SelectionStatus,
    errorMessage: String,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    store: ModelSelectionStore,
    viewModel: AddModelsViewModel,
) {
    val selectedModels = store.selectedModels(selection)
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Part 08: when the search keyboard opens, the IME insets shrink
            // the list instead of covering it — query + results stay usable,
            // and the selection lives in the store so nothing is lost.
            .imePadding(),
    ) {
        AddModelsHeader(
            state = state,
            selectedModels = selectedModels,
            status = status,
            anyFree = catalog.any { it.id !in selection.ids.toSet() },
            onQueryChanged = viewModel::onSearchQueryChanged,
            onChipClick = viewModel::onToggleSelect,
            onAddFirstAvailable = {
                store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    start = 20.dp,
                    end = 20.dp,
                ),
        )
        // Limit notice: every blocked pick bumps [SelectionState.alerts]; the
        // store dismisses it ~4s later (Part 04). Shown above the list.
        if (selection.alerts > 0) {
            LimitNotice(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        ModelPickerList(
            status = status,
            errorMessage = errorMessage,
            catalog = catalog,
            filtered = filtered,
            selectedIds = selection.ids.toSet(),
            onToggle = viewModel::onToggleSelect,
            onRetry = store::retry,
            onOpenDetails = viewModel::onOpenDetails,
            onQuery = state.searchQuery,
            modifier = Modifier.weight(1f),
        )
        DoneButton(
            selectedCount = selection.ids.size,
            onClick = onDone,
            modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
        )
    }
}

// Two-pane: search + list on the left, selected chips + Done on the right.
@Composable
private fun AddModelsTwoPane(
    state: AddModelsUiState,
    selection: SelectionState,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    status: SelectionStatus,
    errorMessage: String,
    windowInfo: AppWindowInfo,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    store: ModelSelectionStore,
    viewModel: AddModelsViewModel,
    fx: Fx,
    priceOverrides: PriceOverrideMap,
    inlineDetails: Boolean,
    onCloseDetails: () -> Unit,
) {
    val selectedModels = store.selectedModels(selection)
    // With details open the row is list | details | chips; otherwise list | chips.
    val detailsId = if (inlineDetails) state.detailsModelId else null
    val listWeight = if (detailsId != null) 0.40f else 0.62f
    val sideWeight = if (detailsId != null) 0.24f else 0.38f
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(listWeight)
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
                status = status,
                anyFree = catalog.any { it.id !in selection.ids.toSet() },
                onQueryChanged = viewModel::onSearchQueryChanged,
                onChipClick = viewModel::onToggleSelect,
                onAddFirstAvailable = {
                    store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
                },
            )
            ModelPickerList(
                status = status,
                errorMessage = errorMessage,
                catalog = catalog,
                filtered = filtered,
                selectedIds = selection.ids.toSet(),
                onToggle = viewModel::onToggleSelect,
                onRetry = store::retry,
                onOpenDetails = viewModel::onOpenDetails,
                onQuery = state.searchQuery,
                modifier = Modifier.weight(1f),
            )
        }
        detailsId?.let { modelId ->
            AddModelsDetailsPane(
                modelId = modelId,
                fx = fx,
                priceOverrides = priceOverrides,
                onClose = onCloseDetails,
                store = store,
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .weight(sideWeight)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                    end = 20.dp,
                ),
        ) {
            if (selection.alerts > 0) {
                LimitNotice(modifier = Modifier.padding(top = 8.dp))
            }
            selectedModels.forEach { model ->
                FilterChip(
                    selected = true,
                    onClick = { viewModel.onToggleSelect(model.id) },
                    label = { Text(model.displayName) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.remove_model_name, model.displayName),
                            modifier = Modifier.height(16.dp).width(16.dp),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            DoneButton(selectedCount = selection.ids.size, onClick = onDone)
        }
    }
}

// Tabletop: list in the upper panel, Done + count in the lower panel (Part 08).
@Composable
private fun AddModelsTabletop(
    state: AddModelsUiState,
    selection: SelectionState,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    status: SelectionStatus,
    errorMessage: String,
    windowInfo: AppWindowInfo,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    onDone: () -> Unit,
    store: ModelSelectionStore,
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
                status = status,
                anyFree = catalog.any { it.id !in selection.ids.toSet() },
                onQueryChanged = viewModel::onSearchQueryChanged,
                onChipClick = viewModel::onToggleSelect,
                onAddFirstAvailable = {
                    store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
                },
                modifier = Modifier.padding(top = contentPadding.calculateTopPadding(), start = 20.dp, end = 20.dp),
            )
            if (selection.alerts > 0) {
                LimitNotice(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            }
            ModelPickerList(
                status = status,
                errorMessage = errorMessage,
                catalog = catalog,
                filtered = filtered,
                selectedIds = selection.ids.toSet(),
                onToggle = viewModel::onToggleSelect,
                onRetry = store::retry,
                onOpenDetails = viewModel::onOpenDetails,
                onQuery = state.searchQuery,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.done_count, selection.ids.size, CatalogContract.MAX_SELECTED),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(start = 20.dp),
            )
            DoneButton(selectedCount = selection.ids.size, onClick = onDone)
        }
    }
}

/**
 * The picker list itself (Vite grid `role="list"`): distinct loading /
 * error / no-match / empty-catalog states (Part 04).
 */
@Composable
private fun ModelPickerList(
    status: SelectionStatus,
    errorMessage: String,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onQuery: String,
    modifier: Modifier = Modifier,
) {
    when {
        status == SelectionStatus.Loading -> {
            Column(
                modifier = modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(8) {
                    PlaceholderRow()
                }
            }
        }
        status == SelectionStatus.Error -> {
            Column(
                modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
        }
        filtered.isEmpty() && catalog.isNotEmpty() -> {
            Text(
                stringResource(R.string.no_models_match, onQuery),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
        catalog.isEmpty() -> {
            Text(
                stringResource(R.string.catalog_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
        else -> {
            LazyColumn(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(filtered, key = { it.id }) { model ->
                    ModelRow(
                        model = model,
                        selected = model.id in selectedIds,
                        onToggle = { onToggle(model.id) },
                        onOpenDetails = { onOpenDetails(model.id) },
                    )
                }
            }
        }
    }
}

/** Shimmer-less loading placeholder row (Part 04: loading placeholders). */
@Composable
private fun PlaceholderRow() {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(40.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "···",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}

/**
 * Accessible limit notice — "%d models selected. Remove one to compare
 * another." (Vite LIMIT_NOTICE). Marked as a polite live region so its
 * appearance is announced; repeated blocked attempts are re-announced via
 * `announceForAccessibility` on each alerts bump.
 */
@Composable
private fun LimitNotice(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.model_limit_reached, CatalogContract.MAX_SELECTED),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
