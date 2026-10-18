package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.HeightSizeClass
import com.yoesuv.tokencalculator.adaptive.WidthSizeClass
import com.yoesuv.tokencalculator.data.CurrencyPreferenceStore
import com.yoesuv.tokencalculator.data.ExchangeRateStore
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.SelectionState
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.CoverageResult
import com.yoesuv.tokencalculator.domain.PriceKind
import com.yoesuv.tokencalculator.domain.TokenFormat
import com.yoesuv.tokencalculator.domain.formatPriceInfo
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.domain.Pricing
import com.yoesuv.tokencalculator.domain.formatMoney
import com.yoesuv.tokencalculator.domain.formatTokens
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.domain.ratePerUSD
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.AboutSheet
import com.yoesuv.tokencalculator.ui.components.ProviderMark
import com.yoesuv.tokencalculator.ui.components.AdaptiveCalculatorTopBar
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.theme.cardBorder
import com.yoesuv.tokencalculator.ui.theme.cardSurface
import com.yoesuv.tokencalculator.ui.theme.coverageBorder
import com.yoesuv.tokencalculator.ui.theme.coverageSurface
import com.yoesuv.tokencalculator.ui.theme.isDarkScheme
import com.yoesuv.tokencalculator.ui.theme.onCoverageSurface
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
    ) { insets ->
        // Part 04: cards render from the shared store. The slot list is the
        // selection-order models; coverage converts the display balance to
        // USD once per composition (Vite `coverageTokens`' balance/rate).
        val selectedModels = selectionStore.selectedModels(selection)
        val slotFx = makeFx(state.currency, catalogRates)
        val balanceUsd = state.balanceNumber / ratePerUSD(slotFx)
        val cardEnv = ModelCardEnv(
            fx = slotFx,
            balanceUsd = balanceUsd,
            usageMix = state.usageMix,
        )
        when (windowInfo.mode) {
            AppLayoutMode.TwoPane -> CalculatorTwoPane(
                state = state,
                selectedModels = selectedModels,
                cardEnv = cardEnv,
                catalogStatus = catalogStatus,
                catalogError = catalogError,
                windowInfo = windowInfo,
                contentPadding = insets,
                viewModel = viewModel,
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
                viewModel = viewModel,
                onOpenAddModels = onOpenAddModels,
            )
            AppLayoutMode.Stacked -> CalculatorStacked(
                state = state,
                selectedModels = selectedModels,
                cardEnv = cardEnv,
                catalogStatus = catalogStatus,
                catalogError = catalogError,
                contentPadding = insets,
                viewModel = viewModel,
                onOpenAddModels = onOpenAddModels,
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
    // centered dialog; portrait/folded/compact keep the bottom sheet.
    if (state.isUsageSheetOpen) {
        val useDialog = windowInfo.sizeClass.widthSizeClass == WidthSizeClass.Expanded ||
            (
                windowInfo.mode == AppLayoutMode.Stacked &&
                    windowInfo.sizeClass.heightSizeClass == HeightSizeClass.Compact &&
                    windowInfo.widthDp >= 480
                )
        if (useDialog) {
            UsageCompositionDialogHost(onDismiss = viewModel::onUsageSheetDismissed) {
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
            ) {
                UsageCompositionContent(
                    committed = state.usageMix,
                    draft = state.draftUsageMix ?: state.usageMix,
                    onSliderChanged = viewModel::onUsageSliderChanged,
                    onSliderFinished = viewModel::onUsageSliderFinished,
                    onReset = viewModel::onResetUsageMix,
                    onApply = viewModel::onApplyMix,
                    onDismiss = viewModel::onUsageSheetDismissed,
                    modifier = Modifier.navigationBarsPadding(),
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
// Stacked (portrait / folded / compact)
// ---------------------------------------------------------------------------

/** Per-composition card environment: FX table + USD balance + committed mix. */
private data class ModelCardEnv(
    val fx: com.yoesuv.tokencalculator.domain.Fx,
    val balanceUsd: Double,
    val usageMix: UsageMix,
)

@Composable
private fun CalculatorStacked(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    contentPadding: PaddingValues,
    viewModel: CalculatorViewModel,
    onOpenAddModels: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            BalanceCard(
                state = state,
                onBalanceChange = viewModel::onBalanceTextChanged,
                onBalanceFocusChanged = viewModel::onBalanceFocusChanged,
            )
        }
        item {
            UsageMixCard(
                mix = state.usageMix,
                onEdit = viewModel::onOpenUsageSheet,
            )
        }
        item { CatalogStatus(catalogStatus, catalogError, onRetry = viewModel::onRetry) }
        if (selectedModels.isEmpty() && catalogStatus != SelectionStatus.Loading) {
            item { EmptySelection() }
        }
        listItems(selectedModels, key = { it.id }) { model ->
            ModelCard(
                model = model,
                env = cardEnv,
                onOpenDetails = { viewModel.onOpenModelDetails(model.id) },
                onRemove = { viewModel.onRemoveModel(model.id) },
            )
        }
        item {
            AddModelButton(
                selectedCount = selectedModels.size,
                onClick = onOpenAddModels,
            )
            Spacer(Modifier.height(contentPadding.calculateBottomPadding()))
        }
    }
}

// ---------------------------------------------------------------------------
// Two-pane (unfolded medium / expanded width)
// ---------------------------------------------------------------------------

@Composable
private fun CalculatorTwoPane(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    viewModel: CalculatorViewModel,
    onOpenAddModels: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(windowInfo.plan.splitDp.dp)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BalanceCard(state = state, onBalanceChange = viewModel::onBalanceTextChanged, onBalanceFocusChanged = viewModel::onBalanceFocusChanged)
            UsageMixCard(mix = state.usageMix, onEdit = viewModel::onOpenUsageSheet)
            AddModelButton(
                selectedCount = selectedModels.size,
                onClick = onOpenAddModels,
            )
            Spacer(Modifier.weight(1f))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
            contentPadding = PaddingValues(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (selectedModels.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { EmptySelection() }
                }
            } else {
                items(selectedModels, key = { it.id }) { model ->
                    ModelCard(
                        model = model,
                        env = cardEnv,
                        onOpenDetails = { viewModel.onOpenModelDetails(model.id) },
                        onRemove = { viewModel.onRemoveModel(model.id) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Tabletop (foldable, horizontal hinge half-opened):
// comparison cards in the upper panel, controls in the lower panel,
// nothing focusable across the hinge.
// ---------------------------------------------------------------------------

@Composable
private fun CalculatorTabletop(
    state: CalculatorUiState,
    selectedModels: List<CatalogModel>,
    cardEnv: ModelCardEnv,
    catalogStatus: SelectionStatus,
    catalogError: String,
    windowInfo: AppWindowInfo,
    contentPadding: PaddingValues,
    viewModel: CalculatorViewModel,
    onOpenAddModels: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(windowInfo.plan.tableSplitDp.dp),
        ) {
            if (catalogStatus == SelectionStatus.Loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listItems(selectedModels, key = { it.id }) { model ->
                        ModelCard(
                            model = model,
                            env = cardEnv,
                            onOpenDetails = { viewModel.onOpenModelDetails(model.id) },
                            onRemove = { viewModel.onRemoveModel(model.id) },
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BalanceCard(state = state, onBalanceChange = viewModel::onBalanceTextChanged, onBalanceFocusChanged = viewModel::onBalanceFocusChanged)
            UsageMixCard(mix = state.usageMix, onEdit = viewModel::onOpenUsageSheet)
            Spacer(Modifier.weight(1f))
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
 * Section-card colors.
 *
 * The bug this replaces: the card container was resolved from
 * `isSystemInDarkTheme()`, which follows the OS, while the app has its own
 * persisted toggle. In dark-app/light-OS the branch fell through to
 * `surfaceContainerLow` — the page canvas — so every card rendered with the
 * exact background color behind it and the whole screen went flat.
 *
 * Now the container is an explicit token (`cardSurface`) that is one step
 * lighter than the app bar in dark and byte-identical to the old canvas value
 * in light, and the light shadow is skipped in dark (a 6.5%-alpha warm shadow
 * cannot darken a #191816 canvas) in favour of a hairline border.
 */
@Composable
private fun elevatedCardColors(): androidx.compose.material3.CardColors =
    CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.cardSurface,
    )

/**
 * Hairline that is skipped entirely when its token is transparent, so light
 * mode keeps exactly the rendering it had before these dark-mode tokens existed.
 */
@Composable
private fun Modifier.insetBorder(color: Color, shape: Shape): Modifier =
    if (color.alpha > 0f) this.border(width = 1.dp, color = color, shape = shape) else this

/** Dark sections get a 1dp hairline; light relies on the section shadow alone. */
@Composable
private fun Modifier.elevatedCardBorder(shape: Shape): Modifier =
    insetBorder(color = MaterialTheme.colorScheme.cardBorder, shape = shape)

/**
 * Dark sections must not paint a shadow: the palette's dark shadow
 * (`#00000059`, 35% black) is correct in CSS but Compose's `dropShadow` has no
 * light source to fall off against a near-black canvas, so it only muddies the
 * card edge. The hairline border carries the separation instead.
 */
@Composable
private fun sectionCardElevation(): CardElevation =
    CardDefaults.elevatedCardElevation(
        defaultElevation = if (MaterialTheme.colorScheme.isDarkScheme) 0.dp else 1.dp,
    )


/**
 * Balance section (Vite `ModelBalanceSection`): the currency symbol renders
 * as a separate visual prefix; the field itself carries only the digits —
 * raw while focused (cursor behaves), locale-grouped when not. The keyboard
 * matches the currency's fraction digits (IDR digits only, USD decimal).
 */
@Composable
private fun BalanceCard(
    state: CalculatorUiState,
    onBalanceChange: (String) -> Unit,
    onBalanceFocusChanged: (Boolean) -> Unit,
) {
    val config = currencyConfig(state.currency)
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .sectionShadow()
            .elevatedCardBorder(shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Column(Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = state.balanceInputText,
                onValueChange = onBalanceChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .solidFocusRing()
                    .onFocusChanged { onBalanceFocusChanged(it.isFocused) },
                label = { Text(stringResource(R.string.balance_label)) },
                prefix = { Text("${state.balanceSymbol} ") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (config.isDecimalKeyboard) KeyboardType.Decimal else KeyboardType.Number,
                ),
                singleLine = true,
            )
            Text(
                stringResource(R.string.balance_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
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
        }
    }
}

@Composable
private fun UsageMixCard(mix: UsageMix, onEdit: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .sectionShadow()
            .elevatedCardBorder(shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    stringResource(R.string.usage_mix_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(
                        R.string.usage_mix_summary,
                        mix.cachePercent,
                        mix.inputPercent,
                        mix.outputPercent,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
        }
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
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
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
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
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
        modifier = Modifier.padding(20.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ModelCard(
    model: CatalogModel,
    env: ModelCardEnv,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    // Accessible per-model label per Part 06 ("such as Remove Model A").
    val removeLabel = stringResource(R.string.remove_model_name, model.displayName)
    ElevatedCard(
        onClick = onOpenDetails,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .sectionShadow()
            .elevatedCardBorder(shape = RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderMark(provider = model.provider)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        model.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        model.provider,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRemove,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = removeLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            CoverageBlock(
                label = stringResource(R.string.estimated_coverage),
                coverage = Pricing.coverageFor(env.balanceUsd, model, env.usageMix),
            )
            Spacer(Modifier.height(12.dp))
            PriceRowCompact(R.string.input_price, formatPriceInfo(model, PriceKind.INPUT, env.fx))
            PriceRowCompact(R.string.output_price, formatPriceInfo(model, PriceKind.OUTPUT, env.fx))
        }
    }
}

/**
 * Coverage line: "Estimated coverage" caption + the estimate. Paid coverage
 * is tiered tokens (value + unit split across two nodes); Unlimited and
 * Unavailable render their own words (never a zero sentinel — Part 02).
 */
@Composable
private fun CoverageBlock(
    label: String,
    coverage: CoverageResult,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                // Explicit token instead of M3's `primaryContainer`, whose
                // baseline dark value (#4F378B indigo) is not part of this
                // palette and rendered as a saturated slab under the cards.
                color = MaterialTheme.colorScheme.coverageSurface,
                shape = RoundedCornerShape(12.dp),
            )
            .insetBorder(
                color = MaterialTheme.colorScheme.coverageBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onCoverageSurface,
        )
        CoverageValue(coverage)
    }
}

@Composable
private fun CoverageValue(coverage: CoverageResult) {
    when (coverage) {
        is CoverageResult.Paid -> {
            val tokens = TokenFormat.formatTokenCount(coverage.tokens)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    tokens.value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (tokens.unit.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        tokens.unit,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
        }
        CoverageResult.Unlimited -> Text(
            stringResource(R.string.coverage_unlimited),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        CoverageResult.Unavailable -> Text(
            stringResource(R.string.coverage_unavailable),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Card price row: "Input: Rp 30.000 / 1M" (Part 06 spec sample). */
@Composable
private fun PriceRow(labelRes: Int, price: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            // Decorative: the adjacent text carries the label (Part 09 — no
            // duplicate announcement for TalkBack).
            contentDescription = null,
            modifier = Modifier.height(14.dp).width(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(R.string.price_per_1m, stringResource(labelRes) + ": " + price),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PriceRowCompact(labelRes: Int, price: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.price_per_1m, price),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AddModelButton(selectedCount: Int, onClick: () -> Unit) {
    val atLimit = selectedCount >= CatalogContract.MAX_SELECTED
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = !atLimit,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(stringResource(R.string.add_model_count, selectedCount, CatalogContract.MAX_SELECTED))
        }
        if (atLimit) {
            Text(
                stringResource(R.string.model_limit_reached, CatalogContract.MAX_SELECTED),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
