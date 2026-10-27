package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill
import com.yoesuv.tokencalculator.ui.screens.calculator.DEFAULT_CURRENCY

/**
 * Breathing room between the top app bar and the search field.
 *
 * The Scaffold's top inset only clears the app bar itself, so the search
 * field sat flush against it and the whole header read as one crowded band.
 * A fixed gap keeps the field visually separated from the bar on every
 * layout (stacked, two-pane, tabletop) without disturbing the bar's own
 * insets.
 */
private val SearchTopGap = 14.dp

/**
 * Add models — the picker surface (Part 04 + Part 08). Reads the shared
 * [ModelSelectionStore]: one catalog for the calculator and this screen, one
 * selection, one limit notice. Store access mirrors the Vite
 * `useModelSelection()` hook destructuring; the search query is screen-local
 * (Vite keeps `query` in `ModelPickerSection` too).
 *
 * The screen composes the polished picker surfaces from
 * [AddModelsPicker.kt]: a custom search field, the selection strip with its
 * dashed free slots, the provider-grouped list with sticky headers, and the
 * bottom action bar.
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
    val selectedModels = selectionStore.selectedModels(selection)
    val anyFree = catalog.any { it.id !in selectedIds }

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
                title = {
                    Text(
                        text = stringResource(R.string.add_models),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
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
 * The picker header: the custom search field plus the selection strip.
 *
 * The strip shows one chip per selected model and one dashed ghost slot per
 * free slot, so the five-model ceiling is visible at all times (Part 08).
 * The ghost slot selects the first available model — the visible results
 * first, then the whole catalog.
 */
@Composable
private fun AddModelsHeader(
    state: AddModelsUiState,
    selectedModels: List<CatalogModel>,
    status: SelectionStatus,
    anyFree: Boolean,
    onQueryChanged: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ModelSearchField(
            query = state.searchQuery,
            onQueryChange = onQueryChanged,
        )
        Spacer(Modifier.height(14.dp))
        SelectedModelsStrip(
            selectedModels = selectedModels,
            maxSelected = CatalogContract.MAX_SELECTED,
            canAdd = status == SelectionStatus.Ready && anyFree,
            onRemove = onRemove,
            onAddFirstAvailable = onAddFirstAvailable,
        )
    }
}

// Stacked: search + strip pinned at the top, list scrolls, Done at the bottom.
@Composable
private fun AddModelsStacked(
    state: AddModelsUiState,
    selection: SelectionState,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    status: SelectionStatus,
    errorMessage: String,
    contentPadding: PaddingValues,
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
            onRemove = viewModel::onToggleSelect,
            onAddFirstAvailable = {
                store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding() + SearchTopGap,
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
        PickerActionBar(
            selectedCount = selection.ids.size,
            maxSelected = CatalogContract.MAX_SELECTED,
            onDone = onDone,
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
    contentPadding: PaddingValues,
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
                    top = contentPadding.calculateTopPadding() + SearchTopGap,
                    bottom = contentPadding.calculateBottomPadding(),
                    start = 20.dp,
                ),
        ) {
            ModelSearchField(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
            )
            Spacer(Modifier.height(14.dp))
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
            SelectedModelsPanel(
                selectedModels = selectedModels,
                maxSelected = CatalogContract.MAX_SELECTED,
                canAdd = status == SelectionStatus.Ready &&
                    catalog.any { it.id !in selection.ids.toSet() },
                onRemove = viewModel::onToggleSelect,
                onAddFirstAvailable = {
                    store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
                },
            )
            Spacer(Modifier.weight(1f))
            PickerActionBar(
                selectedCount = selection.ids.size,
                maxSelected = CatalogContract.MAX_SELECTED,
                onDone = onDone,
            )
        }
    }
}

// Tabletop: list in the upper panel, selection + Done in the lower panel (Part 08).
@Composable
private fun AddModelsTabletop(
    state: AddModelsUiState,
    selection: SelectionState,
    catalog: List<CatalogModel>,
    filtered: List<CatalogModel>,
    status: SelectionStatus,
    errorMessage: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    onDone: () -> Unit,
    store: ModelSelectionStore,
    viewModel: AddModelsViewModel,
) {
    val selectedModels = store.selectedModels(selection)
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(windowInfo.plan.tableSplitDp.dp),
        ) {
            AddModelsHeader(
                state = state,
                selectedModels = selectedModels,
                status = status,
                anyFree = catalog.any { it.id !in selection.ids.toSet() },
                onQueryChanged = viewModel::onSearchQueryChanged,
                onRemove = viewModel::onToggleSelect,
                onAddFirstAvailable = {
                    store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
                },
                modifier = Modifier.padding(
                    top = contentPadding.calculateTopPadding() + SearchTopGap,
                    start = 20.dp,
                    end = 20.dp,
                ),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            SelectedModelsPanel(
                selectedModels = selectedModels,
                maxSelected = CatalogContract.MAX_SELECTED,
                canAdd = status == SelectionStatus.Ready &&
                    catalog.any { it.id !in selection.ids.toSet() },
                onRemove = viewModel::onToggleSelect,
                onAddFirstAvailable = {
                    store.addFirstAvailable(filtered.map { it.id }, catalog.map { it.id })
                },
            )
            Spacer(Modifier.weight(1f))
            PickerActionBar(
                selectedCount = selection.ids.size,
                maxSelected = CatalogContract.MAX_SELECTED,
                onDone = onDone,
            )
        }
    }
}
