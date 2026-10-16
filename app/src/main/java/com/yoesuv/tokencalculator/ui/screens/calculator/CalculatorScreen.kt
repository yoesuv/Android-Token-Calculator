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
import com.yoesuv.tokencalculator.data.CurrencyPreferenceStore
import com.yoesuv.tokencalculator.data.ExchangeRateStore
import com.yoesuv.tokencalculator.domain.CURRENCIES
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.ui.components.AboutSheet
import com.yoesuv.tokencalculator.ui.components.AboutTriggerPill
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.solidFocusRing
import com.yoesuv.tokencalculator.ui.components.ThemeTogglePill
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

private const val ADD_MODEL_MAX = 5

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
    pendingDetailsModelId: String?,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAddModels: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = viewModel(factory = calculatorViewModelFactory),
) {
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
        when (windowInfo.mode) {
            AppLayoutMode.TwoPane -> CalculatorTwoPane(
                state = state,
                windowInfo = windowInfo,
                contentPadding = insets,
                viewModel = viewModel,
                onOpenAddModels = onOpenAddModels,
            )
            AppLayoutMode.Tabletop -> CalculatorTabletop(
                state = state,
                windowInfo = windowInfo,
                contentPadding = insets,
                viewModel = viewModel,
                onOpenAddModels = onOpenAddModels,
            )
            AppLayoutMode.Stacked -> CalculatorStacked(
                state = state,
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

    // Part 07: usage composition is a modal sheet, never a route.
    if (state.isUsageSheetOpen) {
        val sheetState = rememberModalBottomSheetState()
        LaunchedEffect(Unit) { sheetState.expand() }
        ModalBottomSheet(
            onDismissRequest = viewModel::onUsageSheetDismissed,
            sheetState = sheetState,
        ) {
            UsageCompositionSheetContent(
                committed = state.usageMix,
                draft = state.draftUsageMix ?: state.usageMix,
                onSliderChanged = viewModel::onUsageSliderChanged,
                onSliderFinished = viewModel::onUsageSliderFinished,
                onReset = viewModel::onResetUsageMix,
                onApply = viewModel::onApplyMix,
            )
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
            ModelDetailsSheetContent(
                modelId = modelId,
                onDismiss = viewModel::onModelDetailsDismissed,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Stacked (portrait / folded / compact)
// ---------------------------------------------------------------------------

@Composable
private fun CalculatorStacked(
    state: CalculatorUiState,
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
        item { CatalogStatus(state = state, onRetry = viewModel::onRetry) }
        if (state.selectedModels.isEmpty() && state.errorMessage == null) {
            item { EmptySelection() }
        }
        listItems(state.selectedModels, key = { it.id }) { model ->
            ModelCard(
                model = model,
                onOpenDetails = { viewModel.onOpenModelDetails(model.id) },
                onRemove = { viewModel.onRemoveModel(model.id) },
            )
        }
        item {
            AddModelButton(
                selectedCount = state.selectedModels.size,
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
                selectedCount = state.selectedModels.size,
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
            if (state.selectedModels.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { EmptySelection() }
                }
            } else {
                items(state.selectedModels, key = { it.id }) { model ->
                    ModelCard(
                        model = model,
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
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listItems(state.selectedModels, key = { it.id }) { model ->
                        ModelCard(
                            model = model,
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
                selectedCount = state.selectedModels.size,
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
private fun CatalogStatus(state: CalculatorUiState, onRetry: () -> Unit) {
    if (state.isLoading) {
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
    } else if (state.errorMessage != null) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                state.errorMessage.orEmpty(),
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
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    ElevatedCard(
        onClick = onOpenDetails,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onRemove,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.remove_model),
                    )
                }
            }
            Text(
                model.provider,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            model.coverageRes?.let { coverage ->
                Text(
                    stringResource(coverage),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = stringResource(R.string.input_price),
                        modifier = Modifier.height(14.dp).width(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${stringResource(R.string.input_price)}: ${stringResource(model.priceInputRes)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = stringResource(R.string.output_price),
                        modifier = Modifier.height(14.dp).width(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${stringResource(R.string.output_price)}: ${stringResource(model.priceOutputRes)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddModelButton(selectedCount: Int, onClick: () -> Unit) {
    CtaButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.add_model_count, selectedCount, ADD_MODEL_MAX))
    }
}

// ---------------------------------------------------------------------------
// Usage composition sheet content (Part 07 skeleton — draft sliders)
// ---------------------------------------------------------------------------

@Composable
private fun UsageCompositionSheetContent(
    committed: UsageMix,
    draft: UsageMix,
    onSliderChanged: (UsageMixEditor.Key, Int) -> Unit,
    onSliderFinished: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            stringResource(R.string.usage_composition_title),
            style = MaterialTheme.typography.titleLarge,
        )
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
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.End,
        )
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        onValueChangeFinished = { onFinished() },
        valueRange = 0f..100f,
    )
}

// ---------------------------------------------------------------------------
// Model details sheet content (Part 06 skeleton)
// ---------------------------------------------------------------------------

@Composable
private fun ModelDetailsSheetContent(modelId: String, onDismiss: () -> Unit) {
    val model = PLACEHOLDER_CATALOG.firstOrNull { it.id == modelId }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(model?.name ?: modelId, style = MaterialTheme.typography.titleLarge)
        model?.let {
            Text(
                it.provider,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                "${stringResource(R.string.input_price)}: " +
                    stringResource(model?.priceInputRes ?: R.string.placeholder_price_unknown),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "${stringResource(R.string.output_price)}: " +
                    stringResource(model?.priceOutputRes ?: R.string.placeholder_price_unknown),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.model_details_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    }
}
