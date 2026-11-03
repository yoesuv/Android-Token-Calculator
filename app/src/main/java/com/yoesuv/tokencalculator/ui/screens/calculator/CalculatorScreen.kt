package com.yoesuv.tokencalculator.ui.screens.calculator

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppLayoutResolver
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowMetrics
import com.yoesuv.tokencalculator.adaptive.FoldFeature
import com.yoesuv.tokencalculator.adaptive.PixelBounds
import com.yoesuv.tokencalculator.adaptive.WindowSizeClass
import com.yoesuv.tokencalculator.data.CurrencyPreferenceStore
import com.yoesuv.tokencalculator.data.ExchangeRateStore
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.domain.ratePerUSD
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.AboutSheet
import com.yoesuv.tokencalculator.ui.components.AdaptiveCalculatorTopBar
import com.yoesuv.tokencalculator.ui.components.ModelCard
import com.yoesuv.tokencalculator.ui.components.ModelCardEnv
import com.yoesuv.tokencalculator.ui.components.comparisonShares
import com.yoesuv.tokencalculator.ui.components.elevatedCardBorder
import com.yoesuv.tokencalculator.ui.components.elevatedCardColors
import com.yoesuv.tokencalculator.ui.components.sectionCardElevation
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.theme.ctaBackground
import com.yoesuv.tokencalculator.ui.theme.ctaForeground
import com.yoesuv.tokencalculator.ui.theme.coolFg
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.ui.theme.subtleSurface
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import kotlinx.coroutines.flow.first

/**
 * Part 03 — the screen supplies the real DataStore-backed persistence
 * seams to the ViewModel (currency + cached FX table); the ViewModel's
 * no-op defaults keep unit tests Application-free.
 */
private val calculatorViewModelFactory = viewModelFactory {
    initializer {
        val context = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
            ?: error("Application context is required for CalculatorViewModel")
        CalculatorViewModel(
            readPersistedRates = { ExchangeRateStore.readPersistedRates(context) },
            persistRates = { rates -> ExchangeRateStore.persistRates(context, rates) },
            readCurrency = { CurrencyPreferenceStore.currency(context).first() },
            setCurrency = { code -> CurrencyPreferenceStore.setCurrency(context, code) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    windowInfo: AppWindowInfo,
    selectionStore: ModelSelectionStore,
    pendingDetailsModelId: String?,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAddModels: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = viewModel(factory = calculatorViewModelFactory),
) {
    LaunchedEffect(selectionStore) { viewModel.attachStore(selectionStore) }
    val selection by selectionStore.selection.collectAsState()
    val priceOverrides by selectionStore.priceOverrides.collectAsState()
    val catalogModels by selectionStore.catalogState.collectAsState()
    val catalogStatus by selectionStore.statusState.collectAsState()
    val catalogError by selectionStore.errorMessageState.collectAsState()
    val catalogRates by selectionStore.ratesState.collectAsState()

    // Part 04: catalog FX land in the calculator too (Vite resolves one fx
    // table for the whole screen). Empty tables never wipe a cached rate.
    LaunchedEffect(catalogRates) { viewModel.onCatalogRatesLoaded(catalogRates) }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val versionName = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" }

    // A deep link `token-calculator://models/{id}` lands here with the details
    // sheet open exactly once.
    var pendingDetailsApplied by rememberSaveable { mutableStateOf(pendingDetailsModelId == null) }
    LaunchedEffect(Unit) {
        if (!pendingDetailsApplied) {
            pendingDetailsModelId?.let(viewModel::onOpenModelDetails)
            pendingDetailsApplied = true
        }
    }

    val selectedModels = selectionStore.selectedModels(selection)
    val slotFx = makeFx(state.currency, catalogRates)
    val balanceUsd = state.balanceNumber / ratePerUSD(slotFx)
    // Comparison shares are computed once per composition: each card's bar
    // length and "Best" badge depend on every other selected model.
    val cardEnv = ModelCardEnv(
        fx = slotFx,
        balanceUsd = balanceUsd,
        usageMix = state.usageMix,
        coverageShares = comparisonShares(selectedModels, balanceUsd, state.usageMix),
    )

    // Layout hosts take no ViewModel so they can be rendered in @Preview.
    val layoutActions = remember(viewModel) { viewModel.asActions() }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AdaptiveCalculatorTopBar(
                windowInfo = windowInfo,
                currencyCode = state.currency,
                onCurrencyChanged = viewModel::onCurrencyChanged,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onOpenAbout = viewModel::onOpenAbout,
            )
        },
        // Extended FAB only in the single-column layout. Two-pane and tabletop
        // keep Add model inside their controls panel, so nothing floats over a list.
        floatingActionButton = {
            if (windowInfo.mode == AppLayoutMode.Stacked) {
                AddModelFab(selectedCount = selectedModels.size, onClick = onOpenAddModels)
            }
        },
    ) { insets ->
        when (windowInfo.mode) {
            AppLayoutMode.TwoPane -> CalculatorTwoPane(
                state = state,
                selectedModels = selectedModels,
                cardEnv = cardEnv,
                catalogStatus = catalogStatus,
                catalogError = catalogError,
                windowInfo = windowInfo,
                contentPadding = insets,
                actions = layoutActions,
                onOpenAddModels = onOpenAddModels,
            )
            AppLayoutMode.Tabletop -> CalculatorTabletop(
                state = state,
                selectedModels = selectedModels,
                cardEnv = cardEnv,
                catalogStatus = catalogStatus,
                catalogError = catalogError,
                windowInfo = windowInfo,
                contentPadding = insets,
                actions = layoutActions,
                onOpenAddModels = onOpenAddModels,
            )
            AppLayoutMode.Stacked -> CalculatorStacked(
                state = state,
                selectedModels = selectedModels,
                cardEnv = cardEnv,
                catalogStatus = catalogStatus,
                catalogError = catalogError,
                windowInfo = windowInfo,
                contentPadding = insets,
                actions = layoutActions,
            )
        }
    }

    // Part 01: About surface is a modal sheet, never a route.
    if (state.isAboutSheetOpen) {
        AboutSheet(
            versionName = versionName,
            onDismiss = viewModel::onAboutDismissed,
        )
    }

    // Part 07: usage composition is a modal sheet or dialog, never a route.
    // Landscape (height-limited, width sufficient) and Expanded width use a
    // centered dialog; portrait/folded/compact keep the bottom sheet. The
    // editor itself is inset-aware, so each host only supplies its chrome.
    if (state.isUsageSheetOpen) {
        if (usageCompositionUsesDialog(windowInfo)) {
            UsageCompositionDialogHost(
                band = usageCompositionDialogBand(windowInfo),
                onDismiss = viewModel::onUsageSheetDismissed,
            ) {
                UsageCompositionContent(
                    committed = state.usageMix,
                    draft = state.draftUsageMix ?: state.usageMix,
                    onSliderChanged = viewModel::onUsageSliderChanged,
                    onSliderFinished = viewModel::onUsageSliderFinished,
                    onReset = viewModel::onResetUsageMix,
                    onApply = viewModel::onApplyMix,
                    onDismiss = viewModel::onUsageSheetDismissed,
                )
            }
        } else {
            // skipPartiallyExpanded: open at full height so Reset/Apply are visible without scrolling.
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            LaunchedEffect(Unit) { sheetState.expand() }
            ModalBottomSheet(
                onDismissRequest = viewModel::onUsageSheetDismissed,
                sheetState = sheetState,
                // Pinned to the same container the landscape/Expanded dialog
                // paints (see usageEditorContainerColor), so the editor keeps
                // one background colour in both orientations instead of the
                // dialog's tinted `surface` drifting from the sheet's
                // `surfaceContainerLow`.
                containerColor = usageEditorContainerColor(),
            ) {
                UsageCompositionContent(
                    committed = state.usageMix,
                    draft = state.draftUsageMix ?: state.usageMix,
                    onSliderChanged = viewModel::onUsageSliderChanged,
                    onSliderFinished = viewModel::onUsageSliderFinished,
                    onReset = viewModel::onResetUsageMix,
                    onApply = viewModel::onApplyMix,
                    onDismiss = viewModel::onUsageSheetDismissed,
                )
            }
        }
    }

    // Part 06/08: model details is a modal sheet, never a route.
    state.detailsModelId?.let { modelId ->
        // skipPartiallyExpanded: open at full height so Close/prices are visible without scrolling.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        LaunchedEffect(Unit) { sheetState.expand() }
        ModalBottomSheet(
            onDismissRequest = viewModel::onModelDetailsDismissed,
            sheetState = sheetState,
        ) {
            ModelDetailsContent(
                model = selectionStore.modelById(modelId),
                fx = state.fx,
                priceOverrides = priceOverrides,
                onSavePrice = { kind, cents ->
                    selectionStore.setPriceOverride(modelId, kind, cents)
                },
                onDismiss = viewModel::onModelDetailsDismissed,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Responsive layouts (Option A "Dashboard Hero", Part 06)
//
// One set of pieces, three arrangements:
//  - Stacked  (phone portrait / folded cover): hero, compare list, extended FAB.
//  - TwoPane  (landscape / unfolded Medium+Expanded): hero + Add in the left
//             pane, comparison grid on the right with adaptive columns.
//  - Tabletop (half-opened horizontal hinge): comparison list above the hinge,
//             hero + Add below it (the lower panel scrolls on short screens).
//
// Every mode applies the horizontal safe-drawing insets itself: in landscape
// the navigation bar sits on a *side* edge, so a layout that only reads the
// vertical insets draws its last column (and the card's remove button) under it.
// ---------------------------------------------------------------------------

/** Readable max width of the single column on wide windows that are not two-pane. */
private val SingleColumnMaxWidth = 640.dp

/** Bottom clearance so the last row is not hidden behind the extended FAB. */
private val FabClearance = 96.dp

/** Min width of one comparison card in the two-pane grid; more columns appear as the pane widens. */
private val ComparisonCardMinWidth = 260.dp

/**
 * Narrower card minimum for height-Compact windows (phone landscape). A
 * landscape phone only has ~510 dp for the grid once the controls pane is
 * narrowed, so the 260 dp minimum would still yield a single column and break
 * Part 06's "usually two columns on a phone". [ModelCard] switches to its own
 * compact metrics below [ComparisonCardMinWidth], so a 240 dp card still keeps
 * every price and the remove target.
 */
private val ComparisonCardMinWidthShort = 232.dp

/** Gutter used inside a pane. */
private val PaneGutter = 20.dp

/** Gutter of the comparison grid (the controls pane already supplies its own). */
private val GridStartGutter = 8.dp

/** Start/end safe-drawing inset of the window (landscape navigation bar, cutout). */
@Composable
private fun PaddingValues.horizontalInsets(): Pair<Dp, Dp> {
    val layoutDirection = LocalLayoutDirection.current
    return calculateStartPadding(layoutDirection) to calculateEndPadding(layoutDirection)
}

/**
 * The screen intents a layout host can raise. The real screen passes the
 * ViewModel's methods ([CalculatorViewModelActions]); previews pass no-ops, so
 * every layout renders in @Preview without a ViewModel, a store, or Android
 * runtime state.
 */
private class CalculatorActions(
    val onBalanceChange: (String) -> Unit,
    val onBalanceFocusChanged: (Boolean) -> Unit,
    val onEditMix: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenModelDetails: (String) -> Unit,
    val onRemoveModel: (String) -> Unit,
) {
    companion object {
        /** Preview seam: every action does nothing. */
        val None = CalculatorActions({}, {}, {}, {}, {}, {})
    }
}

/** Binds the ViewModel intents used by the layouts to a [CalculatorActions]. */
private fun CalculatorViewModel.asActions() = CalculatorActions(
    onBalanceChange = ::onBalanceTextChanged,
    onBalanceFocusChanged = ::onBalanceFocusChanged,
    onEditMix = ::onOpenUsageSheet,
    onRetry = ::onRetry,
    onOpenModelDetails = ::onOpenModelDetails,
    onRemoveModel = ::onRemoveModel,
)

@Composable
private fun CalculatorStacked(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    actions: CalculatorActions,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = SingleColumnMaxWidth),
            contentPadding = PaddingValues(
                start = insetStart + 16.dp,
                end = insetEnd + 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BalanceHeroCard(
                    state = state,
                    onBalanceChange = actions.onBalanceChange,
                    onBalanceFocusChanged = actions.onBalanceFocusChanged,
                    onEditMix = actions.onEditMix,
                    compact = windowInfo.isShortWindow,
                )
            }
            item { CompareHeader(selectedCount = selectedModels.size) }
            item { CatalogStatus(catalogStatus, catalogError, onRetry = actions.onRetry) }
            if (selectedModels.isEmpty() && catalogStatus != SelectionStatus.Loading) {
                item { EmptySelection() }
            }
            listItems(selectedModels, key = { it.id }) { model ->
                ModelCard(
                    model = model,
                    env = cardEnv,
                    onOpenDetails = { actions.onOpenModelDetails(model.id) },
                    onRemove = { actions.onRemoveModel(model.id) },
                    compact = windowInfo.isShortWindow,
                )
            }
            item { Spacer(Modifier.height(FabClearance)) }
        }
    }
}

@Composable
private fun CalculatorTwoPane(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    actions: CalculatorActions,
    onOpenAddModels: () -> Unit,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    val compact = windowInfo.isShortWindow
    Row(modifier = Modifier.fillMaxSize()) {
        // Controls pane: the hero scrolls (a landscape phone is only ~360 dp
        // tall, far less than the hero card), but Add model stays pinned to the
        // bottom of the pane so it is never below the fold and never covered.
        Column(
            modifier = Modifier
                .width(windowInfo.plan.splitDp.dp)
                .fillMaxHeight()
                .padding(start = insetStart + PaneGutter, end = PaneGutter),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = contentPadding.calculateTopPadding() + 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BalanceHeroCard(
                    state = state,
                    onBalanceChange = actions.onBalanceChange,
                    onBalanceFocusChanged = actions.onBalanceFocusChanged,
                    onEditMix = actions.onEditMix,
                    compact = compact,
                )
            }
            AddModelButton(
                selectedCount = selectedModels.size,
                onClick = onOpenAddModels,
                modifier = Modifier.padding(
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 12.dp,
                ),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(
                minSize = if (compact) ComparisonCardMinWidthShort else ComparisonCardMinWidth,
            ),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(
                start = GridStartGutter,
                end = insetEnd + PaneGutter,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CompareHeader(selectedCount = selectedModels.size)
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                CatalogStatus(catalogStatus, catalogError, onRetry = actions.onRetry)
            }
            if (selectedModels.isEmpty() && catalogStatus != SelectionStatus.Loading) {
                item(span = { GridItemSpan(maxLineSpan) }) { EmptySelection() }
            }
            items(selectedModels, key = { it.id }) { model ->
                ModelCard(
                    model = model,
                    env = cardEnv,
                    onOpenDetails = { actions.onOpenModelDetails(model.id) },
                    onRemove = { actions.onRemoveModel(model.id) },
                    compact = compact,
                )
            }
        }
    }
}

@Composable
private fun CalculatorTabletop(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    actions: CalculatorActions,
    onOpenAddModels: () -> Unit,
) {
    val (insetStart, insetEnd) = contentPadding.horizontalInsets()
    val compact = windowInfo.isShortWindow
    Column(modifier = Modifier.fillMaxSize()) {
        // Upper panel (above the hinge): comparison only, nothing focusable across the hinge.
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(windowInfo.plan.tableSplitDp.dp),
            contentPadding = PaddingValues(
                start = insetStart + 16.dp,
                end = insetEnd + 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { CompareHeader(selectedCount = selectedModels.size) }
            item { CatalogStatus(catalogStatus, catalogError, onRetry = actions.onRetry) }
            if (selectedModels.isEmpty() && catalogStatus != SelectionStatus.Loading) {
                item { EmptySelection() }
            }
            listItems(selectedModels, key = { it.id }) { model ->
                ModelCard(
                    model = model,
                    env = cardEnv,
                    onOpenDetails = { actions.onOpenModelDetails(model.id) },
                    onRemove = { actions.onRemoveModel(model.id) },
                    compact = compact,
                )
            }
        }
        // Lower panel (below the hinge): controls. Scrolls so short panels stay usable.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = insetStart + 16.dp,
                    end = insetEnd + 16.dp,
                    top = 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BalanceHeroCard(
                state = state,
                onBalanceChange = actions.onBalanceChange,
                onBalanceFocusChanged = actions.onBalanceFocusChanged,
                onEditMix = actions.onEditMix,
                compact = compact,
            )
            AddModelButton(
                selectedCount = selectedModels.size,
                onClick = onOpenAddModels,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/**
 * Hero (Option A): balance is the largest type on screen, usage mix is a
 * segmented bar with a legend instead of a sentence. The balance keeps the
 * Vite behaviour: currency symbol as a prefix, digits-only field, keyboard
 * matching the currency's fraction digits.
 */
@Composable
private fun BalanceHeroCard(
    state: CalculatorUiState,
    onBalanceChange: (String) -> Unit,
    onBalanceFocusChanged: (Boolean) -> Unit,
    onEditMix: () -> Unit,
    compact: Boolean = false,
) {
    val config = currencyConfig(state.currency)
    // A height-Compact window has ~390 dp in total; keeping the 28 sp balance
    // field plus 20 dp insets would push the usage mix out of the pane.
    val heroStyle = if (compact) {
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
    } else {
        MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
    }
    val shape = RoundedCornerShape(20.dp)
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .sectionShadow(shape)
            .elevatedCardBorder(shape = shape),
        shape = shape,
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Column(Modifier.padding(if (compact) 14.dp else 20.dp)) {
            OutlinedTextField(
                value = state.balanceInputText,
                onValueChange = onBalanceChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .solidFocusRing()
                    .onFocusChanged { onBalanceFocusChanged(it.isFocused) },
                label = { Text(stringResource(R.string.balance_label)) },
                prefix = { Text("${state.balanceSymbol} ", style = heroStyle) },
                textStyle = heroStyle,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (config.isDecimalKeyboard) KeyboardType.Decimal else KeyboardType.Number,
                ),
                singleLine = true,
            )
            Text(
                stringResource(R.string.balance_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = if (compact) 4.dp else 8.dp),
            )
            if (state.isBalanceOutOfRange) {
                Text(
                    stringResource(R.string.balance_out_of_range, config.displayName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = if (compact) 10.dp else 16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.usage_mix_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onEditMix) { Text(stringResource(R.string.edit)) }
            }
            UsageMixBar(mix = state.usageMix, modifier = Modifier.padding(top = 4.dp))
            UsageLegend(mix = state.usageMix, modifier = Modifier.padding(top = if (compact) 6.dp else 10.dp))
        }
    }
}

/** Segmented usage bar. Decorative: the legend below carries the numbers. */
@Composable
private fun UsageMixBar(mix: UsageMix, modifier: Modifier = Modifier) {
    if (!mix.isValid) return
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .clearAndSetSemantics {},
    ) {
        // Same cache/input/output colour mapping as the usage composition sheet.
        listOf(
            mix.cachePercent to scheme.primary,
            mix.inputPercent to scheme.secondary,
            mix.outputPercent to scheme.coolFg,
        ).forEach { (percent, color) ->
            if (percent > 0) {
                Box(Modifier.weight(percent.toFloat()).fillMaxHeight().background(color))
            }
        }
    }
}

@Composable
private fun UsageLegend(mix: UsageMix, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        UsageLegendItem(scheme.primary, stringResource(R.string.usage_cache_read), mix.cachePercent)
        UsageLegendItem(scheme.secondary, stringResource(R.string.usage_input), mix.inputPercent)
        UsageLegendItem(scheme.coolFg, stringResource(R.string.usage_output), mix.outputPercent)
    }
}

@Composable
private fun UsageLegendItem(color: Color, label: String, percent: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(
            "$label ${stringResource(R.string.usage_percent, percent)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompareHeader(selectedCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.compare_models),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Text(
            stringResource(R.string.selected_counter, selectedCount, CatalogContract.MAX_SELECTED),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CatalogStatus(
    status: SelectionStatus,
    errorMessage: String,
    onRetry: () -> Unit,
) {
    if (status == SelectionStatus.Loading) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.height(20.dp).width(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.catalog_loading),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else if (status == SelectionStatus.Error) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun EmptySelection() {
    Text(
        stringResource(R.string.no_models_selected),
        modifier = Modifier.padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Stacked layout: extended FAB, always reachable, hidden content-wise by [FabClearance]. */
@Composable
private fun AddModelFab(selectedCount: Int, onClick: () -> Unit) {
    val atLimit = selectedCount >= CatalogContract.MAX_SELECTED
    val scheme = MaterialTheme.colorScheme
    ExtendedFloatingActionButton(
        onClick = { if (!atLimit) onClick() },
        modifier = Modifier.semantics { if (atLimit) disabled() },
        containerColor = if (atLimit) scheme.subtleSurface else scheme.ctaBackground,
        contentColor = if (atLimit) scheme.subtleForeground else scheme.ctaForeground,
    ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.add_model_label, selectedCount, CatalogContract.MAX_SELECTED))
    }
}

/** Two-pane and tabletop: inline Add model in the controls panel. */
@Composable
private fun AddModelButton(
    selectedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val atLimit = selectedCount >= CatalogContract.MAX_SELECTED
    Column(modifier = modifier) {
        OutlinedButton(
            onClick = onClick,
            enabled = !atLimit,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_model_label, selectedCount, CatalogContract.MAX_SELECTED))
        }
        if (atLimit) {
            Text(
                stringResource(R.string.model_limit_reached, CatalogContract.MAX_SELECTED),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews — one per form factor and layout mode
//
// Previews render the layout host directly (not CalculatorScreen) because the
// screen needs a DataStore-backed ViewModel and the shared selection store.
// The hosts take [CalculatorActions], so each one composes with the same
// state/shape the device passes, at the same width the resolver would see.
// ---------------------------------------------------------------------------

/** Preview-only catalog row: $3.00 in / $15.00 out / $0.30 cache per 1M tokens. */
private fun previewModel(
    id: String,
    displayName: String,
    provider: String,
    inputCents: Double,
    outputCents: Double,
    cacheCents: Double?,
): CatalogModel = CatalogModel(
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

private val previewModels = listOf(
    previewModel("claude-sonnet-4-5", "Claude Sonnet 4.5", "anthropic", 300.0, 1_500.0, 30.0),
    previewModel("gpt-5", "GPT-5", "openai", 125.0, 1_000.0, 12.5),
    previewModel("gemini-2-5-pro", "Gemini 2.5 Pro", "google", 125.0, 1_000.0, 31.0),
)

private val previewState = CalculatorUiState(currency = "USD", balanceInput = "25.00")

/** Window info for a preview: same resolver the device runs, so the plan matches. */
private fun previewWindowInfo(
    widthDp: Int,
    heightDp: Int,
    fold: FoldFeature? = null,
): AppWindowInfo {
    // Density 1f: fold bounds and window bounds are expressed in the same unit,
    // so a preview's pixel bounds read straight through as dp.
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

private fun previewCardEnv(models: List<CatalogModel>): ModelCardEnv {
    val fx = makeFx(previewState.currency)
    val balanceUsd = previewState.balanceNumber / ratePerUSD(fx)
    return ModelCardEnv(
        fx = fx,
        balanceUsd = balanceUsd,
        usageMix = previewState.usageMix,
        coverageShares = comparisonShares(models, balanceUsd, previewState.usageMix),
    )
}

/** Phone portrait at the emulator's own size: the Stacked layout with its FAB. */
@Preview(name = "Calculator — phone portrait", widthDp = 411, heightDp = 842, showBackground = true)
@Preview(
    name = "Calculator — phone portrait dark",
    widthDp = 411,
    heightDp = 842,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CalculatorStackedPreview() {
    val models = previewModels
    val cardEnv = previewCardEnv(models)
    TokenCalculatorTheme {
        Box {
            CalculatorStacked(
                state = previewState,
                selectedModels = models,
                cardEnv = cardEnv,
                catalogStatus = SelectionStatus.Ready,
                catalogError = "",
                windowInfo = previewWindowInfo(411, 842),
                contentPadding = PaddingValues(),
                actions = CalculatorActions.None,
            )
            AddModelFab(selectedCount = models.size, onClick = {})
        }
    }
}

/** Phone landscape: the case this layout work exists for — two card columns, Add model pinned. */
@Preview(name = "Calculator — phone landscape", widthDp = 842, heightDp = 393, showBackground = true)
@Preview(
    name = "Calculator — phone landscape dark",
    widthDp = 842,
    heightDp = 393,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CalculatorTwoPaneLandscapePreview() {
    val models = previewModels.take(2)
    val cardEnv = previewCardEnv(models)
    val windowInfo = previewWindowInfo(842, 393)
    // The landscape fix is the whole point of this preview: if the resolver
    // ever stops choosing TwoPane here, the preview must say so instead of
    // quietly rendering an empty right-hand pane.
    check(windowInfo.mode == AppLayoutMode.TwoPane) {
        "landscape phone must resolve to TwoPane, got ${windowInfo.mode}"
    }
    TokenCalculatorTheme {
        CalculatorTwoPane(
            state = previewState,
            selectedModels = models,
            cardEnv = cardEnv,
            catalogStatus = SelectionStatus.Ready,
            catalogError = "",
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            actions = CalculatorActions.None,
            onOpenAddModels = {},
        )
    }
}

/** Unfolded / tablet in portrait: same two panes, taller, so the controls pane is wider. */
@Preview(name = "Calculator — tablet portrait", widthDp = 840, heightDp = 1180, showBackground = true)
@Composable
private fun CalculatorTwoPanePortraitPreview() {
    val models = previewModels
    val cardEnv = previewCardEnv(models)
    TokenCalculatorTheme {
        CalculatorTwoPane(
            state = previewState,
            selectedModels = models,
            cardEnv = cardEnv,
            catalogStatus = SelectionStatus.Ready,
            catalogError = "",
            windowInfo = previewWindowInfo(840, 1180),
            contentPadding = PaddingValues(),
            actions = CalculatorActions.None,
            onOpenAddModels = {},
        )
    }
}

/** Half-opened foldable in tabletop: comparison above the hinge, controls below it. */
@Preview(name = "Calculator — tabletop", widthDp = 700, heightDp = 900, showBackground = true)
@Composable
private fun CalculatorTabletopPreview() {
    val models = previewModels.take(2)
    val cardEnv = previewCardEnv(models)
    // A separating, half-opened horizontal fold is exactly what the resolver
    // turns into a Tabletop plan, so the preview exercises that path.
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
        CalculatorTabletop(
            state = previewState,
            selectedModels = models,
            cardEnv = cardEnv,
            catalogStatus = SelectionStatus.Ready,
            catalogError = "",
            windowInfo = windowInfo,
            contentPadding = PaddingValues(),
            actions = CalculatorActions.None,
            onOpenAddModels = {},
        )
    }
}

/** Empty selection, still loading: the status row instead of cards. */
@Preview(name = "Calculator — loading, no selection", widthDp = 411, heightDp = 842, showBackground = true)
@Composable
private fun CalculatorStackedLoadingPreview() {
    TokenCalculatorTheme {
        Box {
            CalculatorStacked(
                state = CalculatorUiState(),
                selectedModels = emptyList(),
                cardEnv = previewCardEnv(emptyList()),
                catalogStatus = SelectionStatus.Loading,
                catalogError = "",
                windowInfo = previewWindowInfo(411, 842),
                contentPadding = PaddingValues(),
                actions = CalculatorActions.None,
            )
            AddModelFab(selectedCount = 0, onClick = {})
        }
    }
}
