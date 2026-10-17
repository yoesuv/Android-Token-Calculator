package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.yoesuv.tokencalculator.domain.CURRENCIES
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.SelectionState
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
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
import com.yoesuv.tokencalculator.ui.components.AboutTriggerPill
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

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
            TopAppBar(
                title = { Text(stringResource(R.string.calculator)) },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        CURRENCIES.forEach { currency ->
                            FilterChip(
                                selected = state.currency == currency.code,
                                onClick = { viewModel.onCurrencyChanged(currency.code) },
                                label = { Text(currency.code) },
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ThemeTogglePill(
                            darkTheme = darkTheme,
                            onToggle = onToggleTheme,
                        )
                        AboutTriggerPill(onClick = viewModel::onOpenAbout)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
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
        val usage = @Composable { modifier: Modifier ->
            UsageCompositionContent(
                committed = state.usageMix,
                draft = state.draftUsageMix ?: state.usageMix,
                onSliderChanged = viewModel::onUsageSliderChanged,
                onSliderFinished = viewModel::onUsageSliderFinished,
                onReset = viewModel::onResetUsageMix,
                onApply = viewModel::onApplyMix,
                onDismiss = viewModel::onUsageSheetDismissed,
                modifier = modifier,
            )
        }
        val useDialog = windowInfo.sizeClass.widthSizeClass == WidthSizeClass.Expanded ||
            (
                windowInfo.mode == AppLayoutMode.Stacked &&
                    windowInfo.sizeClass.heightSizeClass == HeightSizeClass.Compact &&
                    windowInfo.widthDp >= 480
                )
        if (useDialog) {
            UsageCompositionDialogHost(onDismiss = viewModel::onUsageSheetDismissed) {
                usage(Modifier.widthIn(max = 560.dp))
            }
        } else {
            val sheetState = rememberModalBottomSheetState()
            LaunchedEffect(Unit) { sheetState.expand() }
            ModalBottomSheet(
                onDismissRequest = viewModel::onUsageSheetDismissed,
                sheetState = sheetState,
            ) {
                usage(Modifier)
            }
        }
    }

    // Part 06/08: model details is a modal sheet, never a route.
    state.detailsModelId?.let { modelId ->
        val sheetState = rememberModalBottomSheetState()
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
    ) {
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
        modifier = Modifier.padding(top = 4.dp),
    )
    if (state.isBalanceOutOfRange) {
        Text(
            stringResource(R.string.balance_out_of_range, config.displayName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun UsageMixCard(mix: UsageMix, onEdit: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .sectionShadow(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.usage_mix_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    stringResource(
                        R.string.usage_mix_summary,
                        mix.cachePercent,
                        mix.inputPercent,
                        mix.outputPercent,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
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
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onRemove,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = removeLabel,
                    )
                }
            }
            Text(
                model.provider,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            CoverageText(
                label = stringResource(R.string.estimated_coverage),
                coverage = Pricing.coverageFor(env.balanceUsd, model, env.usageMix),
            )
            Spacer(Modifier.height(8.dp))
            PriceRow(R.string.input_price, formatPriceInfo(model, PriceKind.INPUT, env.fx))
            PriceRow(R.string.output_price, formatPriceInfo(model, PriceKind.OUTPUT, env.fx))
        }
    }
}

/**
 * Coverage line: "Estimated coverage" caption + the estimate. Paid coverage
 * is tiered tokens (value + unit split across two nodes); Unlimited and
 * Unavailable render their own words (never a zero sentinel — Part 02).
 */
@Composable
private fun CoverageText(
    label: String,
    coverage: CoverageResult,
) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
private fun AddModelButton(selectedCount: Int, onClick: () -> Unit) {
    val atLimit = selectedCount >= CatalogContract.MAX_SELECTED
    Column {
        CtaButton(
            onClick = onClick,
            enabled = !atLimit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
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

// ---------------------------------------------------------------------------
// Usage composition content (Part 07 — shared by the portrait sheet and the
// landscape/Expanded centered dialog; draft sliders)
// ---------------------------------------------------------------------------

/**
 * The usage editor body: three draft sliders (label + live percent on the
 * label row), the total/redistribution notes, and the Reset/Apply pair.
 * Apply is disabled until the draft differs from the committed mix; both
 * hosts discard the draft on dismiss (the editor lives in the ViewModel and
 * is dropped by onUsageSheetDismissed).
 */
@Composable
private fun UsageCompositionContent(
    committed: UsageMix,
    draft: UsageMix,
    onSliderChanged: (UsageMixEditor.Key, Int) -> Unit,
    onSliderFinished: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.usage_composition_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    stringResource(R.string.usage_composition_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        MixSliderRow(
            label = stringResource(R.string.usage_cache_read),
            value = draft.cachePercent,
            onChange = { onSliderChanged(UsageMixEditor.Key.CACHE, it) },
            onFinished = onSliderFinished,
        )
        MixSliderRow(
            label = stringResource(R.string.usage_input),
            value = draft.inputPercent,
            onChange = { onSliderChanged(UsageMixEditor.Key.INPUT, it) },
            onFinished = onSliderFinished,
        )
        MixSliderRow(
            label = stringResource(R.string.usage_output),
            value = draft.outputPercent,
            onChange = { onSliderChanged(UsageMixEditor.Key.OUTPUT, it) },
            onFinished = onSliderFinished,
        )

        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(
                R.string.usage_total_percent,
                draft.cachePercent + draft.inputPercent + draft.outputPercent,
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            stringResource(R.string.usage_redistribution_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(
                R.string.usage_default_note,
                UsageMix.DEFAULT.cachePercent,
                UsageMix.DEFAULT.inputPercent,
                UsageMix.DEFAULT.outputPercent,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onReset) { Text(stringResource(R.string.reset)) }
            Spacer(Modifier.width(8.dp))
            CtaButton(onClick = onApply, enabled = draft != committed) {
                Text(stringResource(R.string.apply))
            }
        }
    }
}

/**
 * Centered dialog host for the usage editor (landscape height-limited and
 * Expanded width). `Dialog(properties = usePlatformDefaultWidth = false)`
 * so the 560 dp cap from the caller governs, and system Back dismisses
 * (onDismissRequest = discard draft, never navigate away from the screen).
 */
@Composable
private fun UsageCompositionDialogHost(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.padding(24.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) { content() }
        }
    }
}

@Composable
private fun MixSliderRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    onFinished: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.usage_percent, value),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .width(56.dp)
                // Announce value changes without re-reading the whole row
                // (Part 09: announce slider values and changes accessibly).
                .semantics { liveRegion = LiveRegionMode.Polite },
            textAlign = TextAlign.End,
        )
    }
    val percentText = stringResource(R.string.usage_percent, value)
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        onValueChangeFinished = { onFinished() },
        valueRange = 0f..100f,
        modifier = Modifier.semantics {
            contentDescription = label
            stateDescription = percentText
        },
    )
}
