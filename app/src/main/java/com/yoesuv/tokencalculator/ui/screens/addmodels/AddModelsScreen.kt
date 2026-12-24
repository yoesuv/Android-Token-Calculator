package com.yoesuv.tokencalculator.ui.screens.addmodels

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppLayoutResolver
import com.yoesuv.tokencalculator.adaptive.AppWindowMetrics
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.FoldFeature
import com.yoesuv.tokencalculator.adaptive.PixelBounds
import com.yoesuv.tokencalculator.adaptive.WindowSizeClass
import com.yoesuv.tokencalculator.data.CurrencyPreferenceStore
import com.yoesuv.tokencalculator.domain.ApiTimestamp
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.Fx
import com.yoesuv.tokencalculator.domain.PriceKind
import com.yoesuv.tokencalculator.domain.PriceOverrideMap
import com.yoesuv.tokencalculator.domain.SelectionState
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill
import com.yoesuv.tokencalculator.ui.screens.calculator.DEFAULT_CURRENCY
import com.yoesuv.tokencalculator.ui.theme.Motion
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme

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
 * Gap between the search field and the selection strip.
 *
 * 14 dp in normal layouts; compressed on short windows, where the search
 * field, the strip, and the app bar together took 148 dp of a 411 dp
 * landscape phone and left the list barely two rows of viewport.
 */
private val HeaderGap = 14.dp
private val HeaderGapShort = 8.dp

/** Gap between the app bar and the search field, compressed on short windows. */
private val CompactSearchTopGap = 8.dp


/** Start/end safe-drawing inset of the window (landscape navigation bar, cutout). */
@Composable
private fun PaddingValues.horizontalInsets(): Pair<Dp, Dp> {
    val layoutDirection = LocalLayoutDirection.current
    return calculateStartPadding(layoutDirection) to calculateEndPadding(layoutDirection)
}

/**
 * Gap between the app bar and the search field.
 *
 * On a 411 dp landscape phone every dp of vertical space is list viewport, so
 * a short window tightens this and collapses the selection strip to one row.
 */
private fun headerTopGap(windowInfo: AppWindowInfo): Dp =
    if (windowInfo.isShortWindow) CompactSearchTopGap else SearchTopGap

/**
 * How many card columns the model list can show at a given width.
 *
 * The rows are cards, not list cells: squeezing three into a pane makes the
 * model name and its full id unreadable. Two columns need
 * `2 * ModelRowMinWidth + PickerGridGutter`, which is why a 914 dp landscape phone's
 * list pane (566 dp) stays at one column while an unfolded tablet's does not.
 *
 * The floor is not a "just fits two words" number: a row spends 189 dp on the
 * accent rail, selection disc, provider mark and the info button before the
 * name gets anything. Below [DenseRowMaxWidthDp] a card therefore switches to
 * the dense row (smaller name/id text, tighter leading gaps), which keeps the
 * two-column grid down to a 600 dp portrait tablet while the name still fits.
 */
private const val ModelRowMinWidthDp = 280

/**
 * Below this card width a row renders dense (see `ModelRow(dense = ...)`):
 * 12 sp name, 10 sp id, and 8 dp instead of 12 dp between the leading marks.
 * A 600 dp portrait tablet gives a 296 dp card, where the 14 sp name of the
 * regular row needs ~128 dp but only ~139 dp is left — the margin is too thin
 * for long names like "Claude Sonnet 4.5 Thinking", so the text steps down
 * instead of ellipsizing.
 */
private const val DenseRowMaxWidthDp = 340

private fun modelListColumns(widthDp: Int): Int =
    ((widthDp + PickerGridGutter.value.toInt()) / (ModelRowMinWidthDp + PickerGridGutter.value.toInt()))
        .coerceIn(1, 2)

/** Card width once the grid's column gaps are taken out of the pane width. */
private fun modelCardWidthDp(widthDp: Int, columns: Int): Int =
    (widthDp - PickerGridGutter.value.toInt() * (columns - 1)) / columns

/**
 * The screen intents a layout host can raise. The real screen passes the
 * ViewModel and store calls; previews pass no-ops, so every layout renders in
 * @Preview without a DataStore-backed ViewModel or the shared selection store.
 */
private class AddModelsActions(
    val onQueryChanged: (String) -> Unit,
    val onSortChanged: (ModelSort) -> Unit,
    val onToggle: (String) -> Unit,
    val onOpenDetails: (String) -> Unit,
    val onRetry: () -> Unit,
    val addFirstAvailable: (visible: List<String>, catalog: List<String>) -> Unit,
    val modelById: (String) -> CatalogModel?,
    val onSavePrice: (String, PriceKind, Double) -> Unit,
) {
    companion object {
        /** Preview seam: no store, no catalog, every action inert. */
        val None = AddModelsActions({}, {}, {}, {}, {}, { _, _ -> }, { null }, { _, _, _ -> })

        /** Preview seam that can still resolve a model for the details pane. */
        fun withCatalog(catalog: List<CatalogModel>) = AddModelsActions(
            onQueryChanged = {},
            onSortChanged = {},
            onToggle = {},
            onOpenDetails = {},
            onRetry = {},
            addFirstAvailable = { _, _ -> },
            modelById = { id -> catalog.firstOrNull { it.id == id } },
            onSavePrice = { _, _, _ -> },
        )
    }
}

/**
 * Binds the ViewModel and the shared store into one [AddModelsActions].
 *
 * [store] is nullable only so the preview seam compiles against the same class;
 * the screen always passes the real store.
 */
private fun addModelsActions(
    viewModel: AddModelsViewModel,
    store: ModelSelectionStore,
) = AddModelsActions(
    onQueryChanged = viewModel::onSearchQueryChanged,
    onSortChanged = viewModel::onSortChanged,
    onToggle = viewModel::onToggleSelect,
    onOpenDetails = viewModel::onOpenDetails,
    onRetry = store::retry,
    addFirstAvailable = store::addFirstAvailable,
    modelById = store::modelById,
    onSavePrice = { id, kind, cents -> store.setPriceOverride(id, kind, cents) },
)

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
    // Attach during composition, not in a `LaunchedEffect`: the effect runs
    // after the first frame, which leaves a window where the screen is already
    // drawn and tappable while the ViewModel's store is still null (a tap there
    // would be dropped by `onToggleSelect`). `remember` runs before any child
    // composes, and the call only assigns a field. `also` hands back the
    // ViewModel so the block is not a Unit-returning `remember`, which lint
    // reports as `RememberReturnType` (the value itself is discarded).
    remember(selectionStore, viewModel) { viewModel.also { it.attachStore(selectionStore) } }

    val state by viewModel.uiState.collectAsState()
    val selection by selectionStore.selection.collectAsState()
    val catalog by selectionStore.catalogState.collectAsState()
    val status by selectionStore.statusState.collectAsState()
    val errorMessage by selectionStore.errorMessageState.collectAsState()
    val catalogRates by selectionStore.ratesState.collectAsState()
    val priceOverrides by selectionStore.priceOverrides.collectAsState()

    // The details surface prices in the active display currency (Vite App
    // passes the same `fx` to the picker as to the balance section). The
    // preference is read from DataStore — the calculator owns changing it;
    // this screen only reads it, so an entry here always matches.
    val context = LocalContext.current
    val storedCurrency by remember(context) { CurrencyPreferenceStore.currency(context) }
        .collectAsState(initial = null)
    val currencyCode = storedCurrency ?: DEFAULT_CURRENCY
    val fx = remember(currencyCode, catalogRates) { makeFx(currencyCode, catalogRates) }

    // Search filters display name, full name, and provider, case-insensitively
    // (Vite: `${displayName} ${fullName} ${provider}`.toLowerCase().includes).
    // The sort mode then orders the filtered result: NAME keeps the catalog
    // order the provider sections need; the date modes flatten the list.
    val filtered = remember(catalog, state.searchQuery, state.sort) {
        val query = state.searchQuery.trim().lowercase()
        val matched = if (query.isBlank()) {
            catalog
        } else {
            catalog.filter { model ->
                model.displayName.lowercase().contains(query) ||
                    model.fullName.lowercase().contains(query) ||
                    model.provider.lowercase().contains(query)
            }
        }
        applyModelSort(matched, state.sort)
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

    val actions = remember(viewModel, selectionStore) {
        addModelsActions(viewModel, selectionStore)
    }
    val pickerData = AddModelsPickerData(
        state = state,
        selection = selection,
        selectedIds = selectedIds,
        selectedModels = selectedModels,
        catalog = catalog,
        filtered = filtered,
        status = status,
        errorMessage = errorMessage,
        anyFree = anyFree,
    )

    // Inline details column needs a pane wide enough to hold a form beside a
    // readable list (Part 08: "open model details as a modal bottom sheet
    // instead of forcing a cramped side pane"). The resolver only hands out a
    // details width it is willing to show; 0 means the sheet is used instead.
    val inlineDetails = windowInfo.isTwoPane && windowInfo.plan.detailsWidthDp > 0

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
                data = pickerData,
                fx = fx,
                priceOverrides = priceOverrides,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                actions = actions,
                inlineDetails = inlineDetails,
                onCloseDetails = viewModel::onDetailsDismissed,
            )
            AppLayoutMode.Tabletop -> AddModelsTabletop(
                data = pickerData,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                actions = actions,
            )
            AppLayoutMode.Stacked -> AddModelsStacked(
                data = pickerData,
                windowInfo = windowInfo,
                contentPadding = insets,
                onDone = onNavigateBack,
                actions = actions,
            )
        }
    }

    // Model details: modal sheet everywhere except inline two-pane, where the
    // details pane sits beside the list.
    state.detailsModelId?.let { modelId ->
        if (!inlineDetails) {
            // skipPartiallyExpanded: open at full height so Close/prices are visible without scrolling.
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = viewModel::onDetailsDismissed,
                sheetState = sheetState,
            ) {
                ModelDetailsContent(
                    model = actions.modelById(modelId),
                    fx = fx,
                    priceOverrides = priceOverrides,
                    onSavePrice = { kind, cents -> actions.onSavePrice(modelId, kind, cents) },
                    onDismiss = viewModel::onDetailsDismissed,
                    compact = windowInfo.isShortWindow,
                )
            }
        }
    }
}

/**
 * Everything the three layout hosts render from, so each host takes one value
 * instead of eleven parameters and the previews can supply it directly.
 */
private data class AddModelsPickerData(
    val state: AddModelsUiState,
    val selection: SelectionState,
    /** Built once per data instance instead of on every read: the list reads
     * this set on every recomposition (and each `toSet()` is a new identity). */
    val selectedIds: Set<String> = selection.ids.toSet(),
    val selectedModels: List<CatalogModel>,
    val catalog: List<CatalogModel>,
    val filtered: List<CatalogModel>,
    val status: SelectionStatus,
    val errorMessage: String,
    val anyFree: Boolean,
) {
    /** Derived from the UI state so the menu and list can never disagree. */
    val sort: ModelSort get() = state.sort
    /** Search-visible ids first, then the whole catalog — the ghost slot's order. */
    val visibleIds: List<String> get() = filtered.map { it.id }
    val catalogIds: List<String> get() = catalog.map { it.id }
}

/**
 * Inline details pane (two-pane): the info action shows the same
 * [ModelDetailsContent] beside the list. It has no header of its own, because
 * the content already shows the model name and a Close button.
 * The content scrolls itself, so this column must not scroll.
 *
 * The pane is always `compact`: the resolver only creates it at a details width
 * of at least `AppLayoutResolver.MIN_DETAILS_WIDTH_DP` dp — a narrow column
 * where a full-length blurb would push Pricing several screens down. Compact
 * only means "start clamped": the header keeps a **Show more** toggle, so the
 * whole description is still reachable inside the pane. The sheet hosts pass
 * their window's own height-Compact flag instead.
 */
@Composable
private fun AddModelsDetailsPane(
    modelId: String,
    fx: Fx,
    priceOverrides: PriceOverrideMap,
    onClose: () -> Unit,
    actions: AddModelsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ModelDetailsContent(
            model = actions.modelById(modelId),
            fx = fx,
            priceOverrides = priceOverrides,
            onSavePrice = { kind, cents -> actions.onSavePrice(modelId, kind, cents) },
            onDismiss = onClose,
            modifier = Modifier.weight(1f),
            compact = true,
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
    data: AddModelsPickerData,
    actions: AddModelsActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ModelSearchField(
                query = data.state.searchQuery,
                onQueryChange = actions.onQueryChanged,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            ModelSortMenu(
                sort = data.sort,
                onSortChanged = actions.onSortChanged,
            )
        }
        // Extra breathing room under the search/sort row so the SELECTED
        // strip does not crowd the new sort button.
        Spacer(Modifier.height((if (compact) HeaderGapShort else HeaderGap) + 4.dp))
        SelectedModelsStrip(
            selectedModels = data.selectedModels,
            maxSelected = CatalogContract.MAX_SELECTED,
            canAdd = data.status == SelectionStatus.Ready && data.anyFree,
            onRemove = actions.onToggle,
            onAddFirstAvailable = { actions.addFirstAvailable(data.visibleIds, data.catalogIds) },
            compact = compact,
        )
    }
}

/** The list, with as many columns as this pane can hold readable cards. */
@Composable
private fun AddModelsList(
    data: AddModelsPickerData,
    actions: AddModelsActions,
    listWidthDp: Int,
    modifier: Modifier = Modifier,
) {
    val columns = modelListColumns(listWidthDp)
    ModelPickerList(
        status = data.status,
        errorMessage = data.errorMessage,
        catalog = data.catalog,
        filtered = data.filtered,
        selectedIds = data.selectedIds,
        onToggle = actions.onToggle,
        onRetry = actions.onRetry,
        onOpenDetails = actions.onOpenDetails,
        onQuery = data.state.searchQuery,
        columns = columns,
        sort = data.sort,
        // Dense rows only make sense in the grid: a single-column row is the
        // full pane width and never needs the smaller text.
        denseRows = columns > 1 && modelCardWidthDp(listWidthDp, columns) < DenseRowMaxWidthDp,
        modifier = modifier,
    )
}

// Stacked: search + strip pinned at the top, list scrolls, Done at the bottom.
@Composable
private fun AddModelsStacked(
    data: AddModelsPickerData,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    onDone: () -> Unit,
    actions: AddModelsActions,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Part 08: when the search keyboard opens, the IME insets shrink
            // the list instead of covering it — query + results stay usable,
            // and the selection lives in the store so nothing is lost.
            .imePadding(),
    ) {
        AddModelsHeader(
            data = data,
            actions = actions,
            compact = windowInfo.isShortWindow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding() + headerTopGap(windowInfo),
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                ),
        )
        // Limit notice: every blocked pick bumps [SelectionState.alerts]; the
        // store dismisses it ~4s later (Part 04). Shown above the list — the
        // AnimatedVisibility wrapper keeps the list from jumping when the
        // notice enters and when it disappears again.
        AnimatedVisibility(
            visible = data.selection.alerts > 0,
            enter = expandVertically(
                animationSpec = Motion.out(Motion.NoticeEnterDuration),
            ) + fadeIn(tween(Motion.NoticeEnterDuration, easing = Motion.EaseOut)),
            exit = shrinkVertically(
                animationSpec = Motion.out(Motion.NoticeExitDuration),
            ) + fadeOut(tween(Motion.PaneExitDuration, easing = Motion.EaseOut)),
        ) {
            LimitNotice(
                modifier = Modifier.padding(
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                    top = 4.dp,
                    bottom = 4.dp,
                ),
            )
        }
        AddModelsList(
            data = data,
            actions = actions,
            // The list is padded by the window insets only, so its width is the
            // window minus both gutters. Passing 0 pinned every window to one
            // column: the comment above promised two columns once the pane is
            // wide enough, but the column count never saw a width.
            listWidthDp = windowInfo.widthDp - (insetStart + insetEnd).value.toInt(),
            modifier = Modifier
                .weight(1f)
                .padding(start = insetStart, end = insetEnd),
        )
        PickerActionBar(
            selectedCount = data.selection.ids.size,
            maxSelected = CatalogContract.MAX_SELECTED,
            onDone = onDone,
            modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
        )
    }
}

/**
 * Two-pane (Part 08 landscape): search and the selection strip span the full
 * width, the model list and an optional details pane sit below them, and Done
 * is pinned across the bottom.
 *
 * The horizontal split is [AppWindowInfo.plan]'s `splitDp`, so when the device
 * is an unfolded foldable with a fully occluding vertical hinge, the pane edge
 * lands on the hinge and nothing interactive straddles it.
 */
@Composable
private fun AddModelsTwoPane(
    data: AddModelsPickerData,
    fx: Fx,
    priceOverrides: PriceOverrideMap,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    onDone: () -> Unit,
    actions: AddModelsActions,
    inlineDetails: Boolean,
    onCloseDetails: () -> Unit,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    // With details open the row is list | details; otherwise the list takes the
    // whole width below the header.
    val detailsId = if (inlineDetails) data.state.detailsModelId else null
    val detailsWidth = windowInfo.plan.detailsWidthDp.dp
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Part 08: on a landscape phone the search keyboard would otherwise
            // cover the list and the Done bar — shrink above it instead.
            .imePadding(),
    ) {
        AddModelsHeader(
            data = data,
            actions = actions,
            compact = windowInfo.isShortWindow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding() + headerTopGap(windowInfo),
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                ),
        )
        AnimatedVisibility(
            visible = data.selection.alerts > 0,
            enter = expandVertically(
                animationSpec = Motion.out(Motion.NoticeEnterDuration),
            ) + fadeIn(tween(Motion.NoticeEnterDuration, easing = Motion.EaseOut)),
            exit = shrinkVertically(
                animationSpec = Motion.out(Motion.NoticeExitDuration),
            ) + fadeOut(tween(Motion.PaneExitDuration, easing = Motion.EaseOut)),
        ) {
            LimitNotice(
                modifier = Modifier.padding(
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                    top = 8.dp,
                ),
            )
        }
        Row(modifier = Modifier.weight(1f)) {
            // The list is laid out with `weight(1f)`, so its width is whatever
            // the details pane does not take — splitDp is NOT part of this sum
            // (it only decides where an open details pane starts, which the
            // resolver already folds into detailsWidthDp). Counting splitDp
            // here made a 1280 dp window believe it had 280 dp of list when it
            // really had 920, and the column count came out one column short.
            val detailsDp = if (detailsId != null) windowInfo.plan.detailsWidthDp else 0
            // With the details pane open the end inset lives inside that pane
            // (`padding(end = insetEnd)` on the pane, `end = 0.dp` on the list),
            // so subtracting it here again under-counted the list's real width
            // by `insetEnd` and could report one column where two fit.
            val horizontalInsetDp = if (detailsId != null) {
                insetStart.value.toInt()
            } else {
                (insetStart + insetEnd).value.toInt()
            }
            val listWidthDp = windowInfo.widthDp - detailsDp - horizontalInsetDp
            AddModelsList(
                data = data,
                actions = actions,
                listWidthDp = listWidthDp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = insetStart, end = if (detailsId != null) 0.dp else insetEnd),
            )
            // Keep the last shown id so the pane can play its exit animation
            // after `detailsId` has already gone null — without it the pane
            // would vanish in one frame and the exit spec would never run.
            var lastDetailsId by remember { mutableStateOf<String?>(detailsId) }
            SideEffect { if (detailsId != null) lastDetailsId = detailsId }
            val shownDetailsId = detailsId ?: lastDetailsId
            AnimatedVisibility(
                visible = detailsId != null,
                enter = fadeIn(
                    tween(Motion.PaneEnterDuration, easing = Motion.EaseOut),
                ) + slideInHorizontally(
                    animationSpec = tween(Motion.PaneEnterDuration, easing = Motion.EaseDrawer),
                    initialOffsetX = { it / 6 },
                ),
                exit = fadeOut(
                    tween(Motion.PaneExitDuration, easing = Motion.EaseOut),
                ),
            ) {
                shownDetailsId?.let { modelId ->
                    AddModelsDetailsPane(
                        modelId = modelId,
                        fx = fx,
                        priceOverrides = priceOverrides,
                        onClose = onCloseDetails,
                        actions = actions,
                        modifier = Modifier
                            .width(detailsWidth)
                            .fillMaxHeight()
                            .padding(end = insetEnd),
                    )
                }
            }
        }
        PickerActionBar(
            selectedCount = data.selection.ids.size,
            maxSelected = CatalogContract.MAX_SELECTED,
            onDone = onDone,
            compact = windowInfo.isShortWindow,
            modifier = Modifier.padding(
                start = insetStart,
                end = insetEnd,
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
    }
}

/**
 * Tabletop: list in the upper panel, selection + Done in the lower panel
 * (Part 08). The lower panel scrolls, because a half-opened foldable can leave
 * less height than the chip panel needs — clipping the Done button across a
 * hinge is worse than a short scroll.
 */
@Composable
private fun AddModelsTabletop(
    data: AddModelsPickerData,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    onDone: () -> Unit,
    actions: AddModelsActions,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Part 08: keep the list and Done usable when the search keyboard
            // opens on the lower panel.
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(windowInfo.plan.tableSplitDp.dp),
        ) {
            AddModelsHeader(
                data = data,
                actions = actions,
                compact = windowInfo.isShortWindow,
                modifier = Modifier.padding(
                    top = contentPadding.calculateTopPadding() + headerTopGap(windowInfo),
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                ),
            )
            AnimatedVisibility(
                visible = data.selection.alerts > 0,
                enter = expandVertically(
                    animationSpec = Motion.out(Motion.NoticeEnterDuration),
                ) + fadeIn(tween(Motion.NoticeEnterDuration, easing = Motion.EaseOut)),
                exit = shrinkVertically(
                    animationSpec = Motion.out(Motion.NoticeExitDuration),
                ) + fadeOut(tween(Motion.PaneExitDuration, easing = Motion.EaseOut)),
            ) {
                LimitNotice(
                    modifier = Modifier.padding(
                        start = insetStart + 20.dp,
                        end = insetEnd + 20.dp,
                        top = 4.dp,
                        bottom = 4.dp,
                    ),
                )
            }
            AddModelsList(
                data = data,
                actions = actions,
                // The upper panel uses the window width minus the insets it is
                // padded by — the same rule as the other two layouts, so all
                // three agree on how many columns fit.
                listWidthDp = windowInfo.widthDp - (insetStart + insetEnd).value.toInt(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = insetStart, end = insetEnd),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = insetStart + 20.dp,
                    end = insetEnd + 20.dp,
                    // The upper panel ends at the hinge's top edge; clear its
                    // full height before placing the lower panel's content.
                    top = windowInfo.plan.tableHingeHeightDp.dp + 12.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            SelectedModelsPanel(
                selectedModels = data.selectedModels,
                maxSelected = CatalogContract.MAX_SELECTED,
                canAdd = data.status == SelectionStatus.Ready && data.anyFree,
                onRemove = actions.onToggle,
                onAddFirstAvailable = {
                    actions.addFirstAvailable(data.visibleIds, data.catalogIds)
                },
            )
            Spacer(Modifier.height(12.dp))
            PickerActionBar(
                selectedCount = data.selection.ids.size,
                maxSelected = CatalogContract.MAX_SELECTED,
                onDone = onDone,
                compact = windowInfo.isShortWindow,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
//
// The screen itself needs a DataStore-backed ViewModel and the shared store, so
// each preview renders one layout host directly through the same `AddModelsActions`
// seam the real screen uses. Window info comes from the real resolver, so a
// preview cannot drift from what the device produces.
// ---------------------------------------------------------------------------

private fun previewCatalogModel(
    id: String,
    displayName: String,
    provider: String,
    inputCents: Double,
    outputCents: Double,
    cacheCents: Double?,
) = CatalogModel(
    id = id,
    name = id,
    input = inputCents,
    output = outputCents,
    cache = cacheCents,
    context = 200_000.0,
    max = 64_000.0,
    modalities = listOf("text", "image"),
    cutoff = null,
    released = null,
    displayName = displayName,
    fullName = "$provider/$id",
    provider = provider,
)

private val previewCatalog = listOf(
    previewCatalogModel("claude-sonnet-4-5", "Claude Sonnet 4.5", "anthropic", 300.0, 1_500.0, 30.0),
    previewCatalogModel("gpt-5", "GPT-5", "openai", 125.0, 1_000.0, 12.5),
    previewCatalogModel("gemini-2-5-pro", "Gemini 2.5 Pro", "google", 125.0, 1_000.0, 31.0),
    previewCatalogModel("kimi-k3", "Kimi K3", "moonshotai", 60.0, 240.0, null),
)

/** Preview window info: density 1f so pixel bounds read straight through as dp. */
private fun previewWindowInfo(
    widthDp: Int,
    heightDp: Int,
    fold: FoldFeature? = null,
): AppWindowInfo {
    val density = 1f
    val metrics = AppWindowMetrics(
        boundsPx = PixelBounds(0, 0, widthDp, heightDp),
        density = density,
    )
    return AppWindowInfo(
        sizeClass = WindowSizeClass.fromDp(widthDp, heightDp),
        metrics = metrics,
        fold = fold,
        plan = AppLayoutResolver.resolve(widthDp, heightDp, widthDp, heightDp, density, fold),
    )
}

private val previewPickerData = AddModelsPickerData(
    state = AddModelsUiState(),
    selection = SelectionState(ids = listOf("claude-sonnet-4-5")),
    selectedModels = previewCatalog.take(1),
    catalog = previewCatalog,
    filtered = previewCatalog,
    status = SelectionStatus.Ready,
    errorMessage = "",
    anyFree = true,
)

private val previewFx = makeFx("USD")

/** Phone portrait: search + strip on top, list scrolls, Done at the bottom. */
@Preview(name = "Add models — phone portrait", widthDp = 411, heightDp = 842, showBackground = true)
@Preview(
    name = "Add models — phone portrait dark",
    widthDp = 411,
    heightDp = 842,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddModelsStackedPreview() {
    TokenCalculatorTheme {
        AddModelsStacked(
            data = previewPickerData,
            windowInfo = previewWindowInfo(411, 842),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
        )
    }
}

/** Portrait tablet at the two-column floor: 600 dp → 296 dp cards → dense rows. */
@Preview(name = "Add models — tablet portrait", widthDp = 600, heightDp = 960, showBackground = true)
@Preview(
    name = "Add models — tablet portrait dark",
    widthDp = 600,
    heightDp = 960,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddModelsTabletPortraitPreview() {
    val windowInfo = previewWindowInfo(600, 960)
    // 600 dp is the narrowest two-pane window; it cannot host a details pane,
    // so the list takes the full width and the grid decides the columns.
    check(windowInfo.plan.detailsWidthDp == 0) {
        "a 600x960 tablet must not carry a details pane, got ${windowInfo.plan.detailsWidthDp}"
    }
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewPickerData,
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
            inlineDetails = false,
            onCloseDetails = {},
        )
    }
}

/** Phone landscape: the short-window header collapse and the full-width Done. */
@Preview(name = "Add models — phone landscape", widthDp = 914, heightDp = 411, showBackground = true)
@Preview(
    name = "Add models — phone landscape dark",
    widthDp = 914,
    heightDp = 411,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddModelsTwoPaneLandscapePreview() {
    val windowInfo = previewWindowInfo(914, 411)
    // A landscape phone cannot host a details pane (too short), so the screen
    // must fall back to the modal sheet rather than squeezing one in.
    check(windowInfo.plan.detailsWidthDp == 0) {
        "a 914x411 landscape phone must not carry a details pane, got ${windowInfo.plan.detailsWidthDp}"
    }
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewPickerData,
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
            inlineDetails = false,
            onCloseDetails = {},
        )
    }
}

/** Unfolded tablet / desktop: list beside an inline details pane. */
@Preview(name = "Add models — expanded with details", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun AddModelsTwoPaneDetailsPreview() {
    val windowInfo = previewWindowInfo(1280, 800)
    check(windowInfo.plan.detailsWidthDp > 0) {
        "a 1280x800 window must carry a details pane, got ${windowInfo.plan.detailsWidthDp}"
    }
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewPickerData.copy(
                state = AddModelsUiState(detailsModelId = "claude-sonnet-4-5"),
            ),
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.withCatalog(previewCatalog),
            inlineDetails = true,
            onCloseDetails = {},
        )
    }
}

/** Half-opened foldable: list above the hinge, selection + Done below it. */
@Preview(name = "Add models — tabletop", widthDp = 700, heightDp = 900, showBackground = true)
@Composable
private fun AddModelsTabletopPreview() {
    val hinge = FoldFeature(
        bounds = PixelBounds(0, 430, 700, 460),
        isSeparating = true,
        orientation = FoldFeature.Orientation.HORIZONTAL,
        state = FoldFeature.State.HALF_OPENED,
        occlusionType = FoldFeature.OcclusionType.FULL,
    )
    val windowInfo = previewWindowInfo(700, 900, fold = hinge)
    check(windowInfo.mode == AppLayoutMode.Tabletop) {
        "a half-opened horizontal fold must resolve to Tabletop, got ${windowInfo.mode}"
    }
    TokenCalculatorTheme {
        AddModelsTabletop(
            data = previewPickerData,
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
        )
    }
}

/** First load: the status surface instead of rows. */
@Preview(name = "Add models — loading", widthDp = 411, heightDp = 842, showBackground = true)
@Composable
private fun AddModelsStackedLoadingPreview() {
    TokenCalculatorTheme {
        AddModelsStacked(
            data = previewPickerData.copy(
                status = SelectionStatus.Loading,
                catalog = emptyList(),
                filtered = emptyList(),
                selectedModels = emptyList(),
                selection = SelectionState(),
            ),
            windowInfo = previewWindowInfo(411, 842),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
        )
    }
}

// ---------------------------------------------------------------------------
// Newest-sort previews: flat rows (no provider headers, 12 dp lead-in) at
// tablet and foldable sizes, portrait and landscape.
// ---------------------------------------------------------------------------

/** Dated fixture for the flat sort previews; Kimi stays undated → bottom. */
private val previewNewestData: AddModelsPickerData = run {
    val catalog = listOf(
        previewCatalogModel("claude-sonnet-4-5", "Claude Sonnet 4.5", "anthropic", 300.0, 1_500.0, 30.0)
            .copy(released = ApiTimestamp(1_760_000_000.0, 0.0)),
        previewCatalogModel("gpt-5", "GPT-5", "openai", 125.0, 1_000.0, 12.5)
            .copy(released = ApiTimestamp(1_755_000_000.0, 0.0)),
        previewCatalogModel("gemini-2-5-pro", "Gemini 2.5 Pro", "google", 125.0, 1_000.0, 31.0)
            .copy(released = ApiTimestamp(1_750_000_000.0, 0.0)),
        previewCatalogModel("kimi-k3", "Kimi K3", "moonshotai", 60.0, 240.0, null),
    )
    previewPickerData.copy(
        state = AddModelsUiState(sort = ModelSort.NEWEST),
        catalog = catalog,
        filtered = applyModelSort(catalog, ModelSort.NEWEST),
        selectedModels = catalog.take(1),
    )
}

/** Tablet portrait (600 dp, two-column grid), Newest sort. */
@Preview(name = "Add models — tablet portrait newest", widthDp = 600, heightDp = 960, showBackground = true)
@Composable
private fun AddModelsTabletPortraitNewestPreview() {
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewNewestData,
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = previewWindowInfo(600, 960),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
            inlineDetails = false,
            onCloseDetails = {},
        )
    }
}

/** Tablet / expanded landscape, Newest sort beside the inline details pane. */
@Preview(name = "Add models — tablet landscape newest", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun AddModelsTabletLandscapeNewestPreview() {
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewNewestData.copy(
                state = previewNewestData.state.copy(detailsModelId = "claude-sonnet-4-5"),
            ),
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = previewWindowInfo(1280, 800),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.withCatalog(previewNewestData.catalog),
            inlineDetails = true,
            onCloseDetails = {},
        )
    }
}

/** Foldable unfolded portrait (673×841), Newest sort. */
@Preview(name = "Add models — foldable portrait newest", widthDp = 673, heightDp = 841, showBackground = true)
@Composable
private fun AddModelsFoldablePortraitNewestPreview() {
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewNewestData,
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = previewWindowInfo(673, 841),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
            inlineDetails = false,
            onCloseDetails = {},
        )
    }
}

/** Foldable unfolded landscape (841×673), Newest sort. */
@Preview(name = "Add models — foldable landscape newest", widthDp = 841, heightDp = 673, showBackground = true)
@Composable
private fun AddModelsFoldableLandscapeNewestPreview() {
    TokenCalculatorTheme {
        AddModelsTwoPane(
            data = previewNewestData,
            fx = previewFx,
            priceOverrides = emptyMap(),
            windowInfo = previewWindowInfo(841, 673),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
            inlineDetails = false,
            onCloseDetails = {},
        )
    }
}

/** Half-opened foldable, Newest sort: flat rows in the short top pane. */
@Preview(name = "Add models — tabletop newest", widthDp = 700, heightDp = 900, showBackground = true)
@Composable
private fun AddModelsTabletopNewestPreview() {
    val hinge = FoldFeature(
        bounds = PixelBounds(0, 430, 700, 460),
        isSeparating = true,
        orientation = FoldFeature.Orientation.HORIZONTAL,
        state = FoldFeature.State.HALF_OPENED,
        occlusionType = FoldFeature.OcclusionType.FULL,
    )
    TokenCalculatorTheme {
        AddModelsTabletop(
            data = previewNewestData,
            windowInfo = previewWindowInfo(700, 900, fold = hinge),
            contentPadding = PaddingValues(),
            onDone = {},
            actions = AddModelsActions.None,
        )
    }
}
