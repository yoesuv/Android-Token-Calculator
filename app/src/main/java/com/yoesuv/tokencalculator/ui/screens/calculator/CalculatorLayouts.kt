package com.yoesuv.tokencalculator.ui.screens.calculator

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.adaptive.AppLayoutMode
import com.yoesuv.tokencalculator.adaptive.AppLayoutResolver
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowMetrics
import com.yoesuv.tokencalculator.adaptive.FoldFeature
import com.yoesuv.tokencalculator.adaptive.PixelBounds
import com.yoesuv.tokencalculator.adaptive.WindowSizeClass
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.domain.ratePerUSD
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.ModelCard
import com.yoesuv.tokencalculator.ui.components.ModelCardEnv
import com.yoesuv.tokencalculator.ui.components.comparisonShares
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme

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

/** Min width of one comparison card in the two-pane grid on non-short windows; more columns appear as the pane widens. */
private val ComparisonCardMinWidth = 260.dp

/**
 * Narrower card minimum for height-Compact windows (phone landscape). A
 * landscape phone only has ~510 dp for the grid once the controls pane is
 * narrowed, so the 260 dp minimum would still yield a single column and break
 * Part 06's "usually two columns on a phone". Both this minimum and
 * [ModelCard]'s `compact = true` metrics come from `windowInfo.isShortWindow`
 * (height class), not a measured card width; a 232 dp card still keeps every
 * price and the remove target.
 */
private val ComparisonCardMinWidthShort = 232.dp

/** Gutter used inside a pane. */
private val PaneGutter = 20.dp

/** Gutter of the comparison grid (the controls pane already supplies its own). */
private val GridStartGutter = 8.dp

/**
 * Gap between the app bar and the first card.
 *
 * Matches the 16 dp horizontal gutter so the hero card sits in an even frame
 * instead of 8 dp above and 16 dp beside; the old 8 dp top read as the card
 * being glued to the bar. Height-Compact windows keep the tighter value: a
 * landscape phone has ~390 dp total and every dp above the hero pushes the
 * usage mix out of the pane.
 */
private val TopGutter = 16.dp
private val TopGutterShort = 8.dp

/** Top gutter for a host: [TopGutter] unless the window is height-Compact. */
private fun topGutter(shortWindow: Boolean): Dp =
    if (shortWindow) TopGutterShort else TopGutter

/** Start/end safe-drawing inset of the window (landscape navigation bar, cutout). */
@Composable
private fun PaddingValues.horizontalInsets(): Pair<Dp, Dp> {
    val layoutDirection = LocalLayoutDirection.current
    return calculateStartPadding(layoutDirection) to calculateEndPadding(layoutDirection)
}

@Composable
internal fun CalculatorStacked(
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
                top = contentPadding.calculateTopPadding() + topGutter(windowInfo.isShortWindow),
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
internal fun CalculatorTwoPane(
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
                    .padding(top = contentPadding.calculateTopPadding() + topGutter(compact)),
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
                top = contentPadding.calculateTopPadding() + topGutter(compact),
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
internal fun CalculatorTabletop(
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
                top = contentPadding.calculateTopPadding() + topGutter(compact),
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
                    // Start below the physical hinge, not at its top edge.
                    top = windowInfo.plan.tableHingeHeightDp.dp + 12.dp,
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
@Preview(
    name = "Calculator — tablet portrait dark",
    widthDp = 840,
    heightDp = 1180,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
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
@Preview(
    name = "Calculator — tabletop dark",
    widthDp = 700,
    heightDp = 900,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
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
