package com.yoesuv.tokencalculator.ui.screens.calculator

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.domain.ratePerUSD
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.AboutSheet
import com.yoesuv.tokencalculator.ui.components.ModelCardEnv
import com.yoesuv.tokencalculator.ui.components.comparisonShares
import com.yoesuv.tokencalculator.ui.components.AdaptiveCalculatorTopBar
import com.yoesuv.tokencalculator.ui.components.elevatedCardBorder
import com.yoesuv.tokencalculator.ui.components.elevatedCardColors
import com.yoesuv.tokencalculator.ui.components.sectionCardElevation
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.components.ModelDetailsContent
import com.yoesuv.tokencalculator.ui.theme.ctaBackground
import com.yoesuv.tokencalculator.ui.theme.ctaForeground
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.ui.theme.subtleSurface
import com.yoesuv.tokencalculator.ui.theme.rememberUsageMixColors
import kotlinx.coroutines.flow.first

/**
 * The screen intents a layout host can raise. The real screen passes the
 * ViewModel's methods; previews pass [None], so every layout host (see
 * CalculatorLayouts.kt) renders in @Preview without a ViewModel, a store, or
 * Android runtime state.
 */
internal class CalculatorActions(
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

/** Binds the ViewModel intents the layout hosts use to a [CalculatorActions]. */
private fun CalculatorViewModel.asActions() = CalculatorActions(
    onBalanceChange = ::onBalanceTextChanged,
    onBalanceFocusChanged = ::onBalanceFocusChanged,
    onEditMix = ::onOpenUsageSheet,
    onRetry = ::onRetry,
    onOpenModelDetails = ::onOpenModelDetails,
    onRemoveModel = ::onRemoveModel,
)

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
    // Attach during composition, not in a `LaunchedEffect`: the effect runs
    // after the first frame, which leaves a window where the model cards are
    // already drawn and tappable while the ViewModel's store is still null (a
    // Remove tap there would be dropped by `onRemove`). `remember` runs before
    // any child composes, and the call only assigns a field. `also` hands back
    // the ViewModel so the block is not a Unit-returning `remember`, which
    // lint reports as `RememberReturnType` (the value itself is discarded).
    remember(selectionStore, viewModel) { viewModel.also { it.attachStore(selectionStore) } }
    val selection by selectionStore.selection.collectAsState()
    val priceOverrides by selectionStore.priceOverrides.collectAsState()
    val catalogStatus by selectionStore.statusState.collectAsState()
    val catalogError by selectionStore.errorMessageState.collectAsState()
    val catalogRates by selectionStore.ratesState.collectAsState()
    val catalogRefreshing by selectionStore.refreshing.collectAsState()

    // Part 04: catalog FX land in the calculator too (Vite resolves one fx
    // table for the whole screen). Empty tables never wipe a cached rate.
    LaunchedEffect(catalogRates) { viewModel.onCatalogRatesLoaded(catalogRates) }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    // `getPackageInfo` declares the checked `NameNotFoundException` that Kotlin
    // does not force us to handle, and this runs inside `remember`, i.e. during
    // composition — an uncaught throw here would take the whole screen down
    // instead of just losing the version line in the About sheet.
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }
    }

    // A deep link `token-calculator://models/{id}` lands here with the details
    // sheet open exactly once. The guard remembers WHICH id it applied, not
    // just that it applied one: a bare boolean would swallow a later target
    // that arrives while this screen is already composed, and keying the
    // effect on the id alone would re-open the sheet on every recomposition.
    // Plain remember (not rememberSaveable): a restored id would suppress the
    // deep-linked details sheet after process death, since this screen is
    // recreated from scratch and the launch intent is re-resolved.
    var pendingDetailsAppliedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingDetailsModelId) {
        val modelId = pendingDetailsModelId
        if (modelId != null && modelId != pendingDetailsAppliedId) {
            viewModel.onOpenModelDetails(modelId)
            pendingDetailsAppliedId = modelId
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
            // Box, not Column: the refresh line overlays the bar's bottom edge
            // instead of stacking below it, so the Scaffold's top-bar slot — and
            // therefore the content below — never shifts by its 4 dp when the
            // line appears or disappears.
            Box {
                AdaptiveCalculatorTopBar(
                    windowInfo = windowInfo,
                    currencyCode = state.currency,
                    onCurrencyChanged = viewModel::onCurrencyChanged,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenAbout = viewModel::onOpenAbout,
                )
                CatalogRefreshIndicator(
                    visible = catalogRefreshing,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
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
                // Landscape phone: the sheet is ~360 dp tall, so the blurb is
                // clamped there (prices stay on the first screen). Portrait and
                // tablet sheets keep the full text and scroll.
                compact = windowInfo.isShortWindow,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/**
 * Thin indeterminate progress line pinned to the bottom edge of the app bar
 * (Part 06: a catalog fetch running behind the already-published bundled
 * snapshot is otherwise fully silent — status stays Ready so the cards never
 * blank, which also means nothing on screen ever said "prices are syncing").
 *
 * Indeterminate on purpose: the refresh is a single GET bounded by
 * [com.yoesuv.tokencalculator.domain.CatalogContract.REQUEST_TIMEOUT_MS] —
 * there is no byte-level progress to report. The track is drawn transparent
 * so only the moving primary segment shows, edge to edge, with no gap: 4 dp
 * of motion at the bar's edge reads as system-level activity without
 * occupying any chrome. The app stays fully interactive while it runs — the
 * line is pure indication, never a gate.
 *
 * The semantics node is always in the tree (only its `contentDescription`
 * toggles, and the animated line is drawn conditionally): TalkBack announces
 * live regions most reliably when an *existing* node's content changes —
 * a live region that is inserted along with its text is dropped by some
 * TalkBack versions, which would defeat the announcement entirely.
 */
@Composable
internal fun CatalogRefreshIndicator(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    // Resolved outside the semantics block: stringResource is a composable
    // call, the block is not.
    val description = stringResource(R.string.catalog_refreshing)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (visible) description else ""
            },
    ) {
        if (visible) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
                gapSize = 0.dp,
            )
        }
    }
}

/**
 * Hero (Option A): balance is the largest type on screen, usage mix is a
 * segmented bar with a legend instead of a sentence. The balance keeps the
 * Vite behaviour: currency symbol as a prefix, digits-only field, keyboard
 * matching the currency's fraction digits.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BalanceHeroCard(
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

    // Leaving the field is what restores the display form: the value is
    // reformatted only when [CalculatorUiState.isBalanceFocused] goes false
    // (CalculatorViewModel.kt:243-252). A numeric IME may expose no Done key,
    // and the system back gesture only hides the keyboard — it does not clear
    // focus — so the field would otherwise stay in raw-edit form forever.
    // Both escapes are covered here: the explicit Done action below, and the
    // IME going away without a focus change.
    //
    // `rememberUpdatedState` keeps the latest callback without restarting the
    // effect (the actions object is remembered per ViewModel, but a preview or
    // a recomposed host may still hand over a new lambda).
    val onFocusLeft by rememberUpdatedState(onBalanceFocusChanged)
    val balanceFocused by rememberUpdatedState(state.isBalanceFocused)
    // Same staleness guard as the callbacks above: locals read at first
    // composition would outlive a recomposed host that refreshed them.
    val focusManagerUpdated by rememberUpdatedState(LocalFocusManager.current)
    val keyboardUpdated by rememberUpdatedState(LocalSoftwareKeyboardController.current)
    val imeVisible = WindowInsets.isImeVisible
    // Only a "shown → hidden" transition means the user dismissed the IME. On a
    // hardware keyboard (or an OEM IME that never reports visibility) it stays
    // false the whole time, and firing on that would clear focus mid-edit.
    var imeWasShown by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasShown = true
            return@LaunchedEffect
        }
        // IME hidden by back navigation: give focus back so the formatted value
        // and the cleared caret are what the user returns to. The condition is
        // read through rememberUpdatedState, so the effect keeps keying on the
        // IME alone instead of restarting on every balance keystroke.
        if (imeWasShown && balanceFocused) {
            imeWasShown = false
            focusManagerUpdated.clearFocus(force = true)
            onFocusLeft(false)
        }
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
        Column(
            Modifier
                .padding(if (compact) 14.dp else 20.dp)
                // Tapping empty card space is a third way out of the editor. The
                // field itself consumes its own taps (children see Main-pass
                // events first), so this only fires for taps outside it.
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        keyboardUpdated?.hide()
                        focusManagerUpdated.clearFocus(force = true)
                    })
                },
        ) {
            OutlinedTextField(
                value = state.balanceInputText,
                onValueChange = onBalanceChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onBalanceFocusChanged(it.isFocused) },
                label = { Text(stringResource(R.string.balance_label)) },
                prefix = { Text("${state.balanceSymbol} ", style = heroStyle) },
                textStyle = heroStyle,
                // The focused border is the focus indicator (a second ring on
                // top would cross the floating label, which only the field's own
                // border cuts out). Brand primary marks focus, as in the Vite app.
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (config.isDecimalKeyboard) KeyboardType.Decimal else KeyboardType.Number,
                    // Without an explicit ImeAction a numeric IME on some OEM
                    // keyboards shows no confirm/done key at all.
                    imeAction = ImeAction.Done,
                ),
                // Done commits: hide the IME and drop focus, which turns the
                // raw digits back into the grouped display string. The explicit
                // callback is harmless next to the onFocusChanged one — both
                // write the same `isBalanceFocused = false`.
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardUpdated?.hide()
                        focusManagerUpdated.clearFocus(force = true)
                        onFocusLeft(false)
                    },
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
    // Same cache/input/output colour mapping as the usage composition sheet.
    val mixColors = rememberUsageMixColors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .clearAndSetSemantics {},
    ) {
        listOf(
            mix.cachePercent to mixColors.cache,
            mix.inputPercent to mixColors.input,
            mix.outputPercent to mixColors.output,
        ).forEach { (percent, color) ->
            if (percent > 0) {
                Box(Modifier.weight(percent.toFloat()).fillMaxHeight().background(color))
            }
        }
    }
}

/**
 * Legend under the mix bar. Wraps instead of squeezing: the hero card is also
 * shown in the narrowed controls pane of a landscape phone (~300 dp wide, so
 * ~260 dp of content), where three single-line items do not fit side by side.
 * A `Row` with `SpaceBetween` would give the last item only a few dp and its
 * text would break one glyph per line and run past the card. FlowRow keeps
 * every item on one line and drops whole items to the next line; when all
 * three still fit (portrait phone, wide tablet pane) `SpaceBetween` spreads
 * them across the bar exactly as before.
 */
@Composable
private fun UsageLegend(mix: UsageMix, modifier: Modifier = Modifier) {
    val mixColors = rememberUsageMixColors()
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        UsageLegendItem(mixColors.cache, stringResource(R.string.usage_cache_read), mix.cachePercent)
        UsageLegendItem(mixColors.input, stringResource(R.string.usage_input), mix.inputPercent)
        UsageLegendItem(mixColors.output, stringResource(R.string.usage_output), mix.outputPercent)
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
            // One line per item: an item that cannot fit the whole row is moved
            // to the next line by FlowRow rather than wrapped internally. In an
            // extremely narrow window even a single item cannot fit, and it then
            // ellipsizes instead of breaking one glyph per line.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CompareHeader(selectedCount: Int) {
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
internal fun CatalogStatus(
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
internal fun EmptySelection() {
    Text(
        stringResource(R.string.no_models_selected),
        modifier = Modifier.padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Stacked layout: extended FAB, always reachable, pushed clear by CalculatorLayouts.kt's FabClearance. */
@Composable
internal fun AddModelFab(selectedCount: Int, onClick: () -> Unit) {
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
internal fun AddModelButton(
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
