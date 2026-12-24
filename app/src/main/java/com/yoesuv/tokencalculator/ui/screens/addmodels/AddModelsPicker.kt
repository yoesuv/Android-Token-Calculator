package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.CatalogDateFormat
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.ui.SelectionStatus
import com.yoesuv.tokencalculator.ui.components.CtaButton
import com.yoesuv.tokencalculator.ui.components.ProviderMark
import com.yoesuv.tokencalculator.ui.components.providerDisplayName
import com.yoesuv.tokencalculator.ui.theme.MonoSmall
import com.yoesuv.tokencalculator.ui.theme.Motion
import com.yoesuv.tokencalculator.ui.theme.focusIndicator
import com.yoesuv.tokencalculator.ui.theme.inputBackground
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.ui.theme.subtleSurface

/**
 * The Add-models picker surfaces (Part 04 + Part 08), polished as one
 * "editorial" system: a custom search field, a selection strip, provider
 * sections with sticky headers, and a bottom action bar.
 *
 * The rules the stock implementation broke, and that these components honour:
 *
 * - **Selection is never colour alone** (Part 09): a selected row gains a
 *   crimson accent rail, a filled check disc instead of an empty ring, a
 *   tinted card, and a heavier border — four independent signals.
 * - **The five-model limit stays visible** (Part 08): the strip shows one slot
 *   per free model as a dashed ghost chip, and the top bar carries a dot
 *   meter of the same count.
 * - **Nothing is clipped at large font sizes** (Part 09): rows size to their
 *   content, names and API ids ellipsize, no height is hard-coded.
 */

// --- shared shapes ---------------------------------------------------------

/** Row card radius. */
private val RowShape = RoundedCornerShape(18.dp)

/** Selection chip radius. */
private val ChipShape = RoundedCornerShape(12.dp)

/** Search field radius. */
private val FieldShape = RoundedCornerShape(14.dp)

/** Sort button matches the search field's 52 dp min height. */
private val SortButtonSize = 52.dp

/** Item reorder motion shared by model rows and section headers. */
private val ItemFadeInSpec: FiniteAnimationSpec<Float> = tween(durationMillis = 180)
private val ItemFadeOutSpec: FiniteAnimationSpec<Float> = tween(durationMillis = 120)
private val ItemPlacementSpec: FiniteAnimationSpec<IntOffset> = spring(stiffness = 380f)

/** Beyond this many items from the top a sort-change reset snaps instead of
 *  gliding — sweeping over a long list reads as a jump anyway. */
private const val MaxGlideResetItems = 30

/** Horizontal gutter shared by every picker surface. */
private val Gutter = 20.dp

/**
 * Column gap of the picker's LazyVerticalGrid — the one spacing the column
 * and card-width maths in AddModelsScreen depends on, so it is shared (not
 * duplicated there): the dense-row threshold is only the real cell width
 * while both sides read this constant.
 */
internal val PickerGridGutter = 8.dp

/**
 * Horizontal inset of a dense (two-column, narrow card) row. Half the regular
 * `Gutter - 4.dp`, so two cards side by side read as one grid instead of two
 * columns floating apart: the visible gap between them was 8 dp + 16 dp + 16 dp
 * and is now 8 dp + 8 dp + 8 dp.
 */
private val DenseRowInset = 8.dp

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

/**
 * The picker search field.
 *
 * Replaces the stock outlined text field: a filled input surface with a
 * leading search glyph, a clear action that exists only while there is a
 * query, and a SOLID focus border (the palette's focus-indicator token)
 * instead of the default hairline — the app's rule is that focus must never
 * be signalled by an alpha-thinned ring (Part 09).
 */
@Composable
fun ModelSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .onFocusChanged { focused = it.hasFocus }
            .clip(FieldShape)
            .background(MaterialTheme.colorScheme.inputBackground, FieldShape)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) {
                    MaterialTheme.colorScheme.focusIndicator
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = FieldShape,
            ),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = if (focused) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_models),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}

/** Menu labels for [ModelSort]. */
private val ModelSort.labelRes: Int
    get() = when (this) {
        ModelSort.NEWEST -> R.string.sort_newest
        ModelSort.OLDEST -> R.string.sort_oldest
        ModelSort.NAME -> R.string.sort_name
    }

/**
 * The sort menu: a plain icon button beside the search field that opens a
 * dropdown with the three orderings. The active mode carries a check mark,
 * mirroring the picker's "never colour alone" rule; the button itself is
 * labelled for TalkBack ("Sort models") so the control is discoverable.
 */
@Composable
fun ModelSortMenu(
    sort: ModelSort,
    onSortChanged: (ModelSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        // Styled as a 52 dp square mirroring the search field's height and
        // surface, so the two controls read as one row and the sort button
        // keeps the field's vertical bounds instead of floating short above
        // the SELECTED strip.
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier
                .size(SortButtonSize)
                .clip(FieldShape)
                .background(MaterialTheme.colorScheme.inputBackground, FieldShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, FieldShape),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Sort,
                contentDescription = stringResource(R.string.sort_models),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            ModelSort.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.labelRes)) },
                    // Non-visual twin of the check icon: TalkBack announces the
                    // active ordering instead of three identical items.
                    modifier = if (mode == sort) {
                        Modifier.semantics { selected = true }
                    } else {
                        Modifier
                    },
                    leadingIcon = {
                        if (mode == sort) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                // Decorative: `selected` above already carries
                                // the meaning — announcing both is noise.
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSortChanged(mode)
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Selection strip
// ---------------------------------------------------------------------------

/**
 * The selected-models strip: a mono "SELECTED" eyebrow with the running
 * count, then one chip per selected model followed by one dashed ghost slot
 * per free slot, so the five-model ceiling is visible at all times (Part 08).
 *
 * The chips scroll horizontally, so a long model name never pushes the free
 * slots off screen.
 */
@Composable
fun SelectedModelsStrip(
    selectedModels: List<CatalogModel>,
    maxSelected: Int,
    canAdd: Boolean,
    onRemove: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(modifier = modifier) {
        if (compact) {
            // Short windows: the eyebrow, the progress dots, and the chips
            // share one row. A 411 dp landscape phone cannot spare a whole
            // text line for the "SELECTED" label, and the chips already read
            // as the selection.
            SelectedModelsCompactRow(
                selectedModels = selectedModels,
                maxSelected = maxSelected,
                canAdd = canAdd,
                onRemove = onRemove,
                onAddFirstAvailable = onAddFirstAvailable,
            )
            return@Column
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.selected_section).uppercase(),
                style = MonoSmall,
                color = MaterialTheme.colorScheme.mutedForeground,
                modifier = Modifier.weight(1f),
            )
            SelectionProgress(
                selectedCount = selectedModels.size,
                maxSelected = maxSelected,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selectedModels.forEach { model ->
                SelectedModelChip(
                    model = model,
                    onRemove = { onRemove(model.id) },
                )
            }
            repeat((maxSelected - selectedModels.size).coerceAtLeast(0)) {
                EmptySlotChip(
                    enabled = canAdd,
                    onClick = onAddFirstAvailable,
                )
            }
        }
    }
}

/**
 * The row of model chips shared by [SelectedModelChip] and [EmptySlotChip],
 * used by the strip and the compact header.
 */
@Composable
private fun SelectionChipRow(
    selectedModels: List<CatalogModel>,
    maxSelected: Int,
    canAdd: Boolean,
    onRemove: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        selectedModels.forEach { model ->
            SelectedModelChip(
                model = model,
                onRemove = { onRemove(model.id) },
            )
        }
        repeat((maxSelected - selectedModels.size).coerceAtLeast(0)) {
            EmptySlotChip(
                enabled = canAdd,
                onClick = onAddFirstAvailable,
            )
        }
    }
}

/**
 * Short-window variant of [SelectedModelsStrip]: one row, no "SELECTED"
 * eyebrow above the chips.
 *
 * The selected count still has to stay visible (Part 08), so the progress
 * dots ride along at the end of the row instead of on a line of their own.
 */
@Composable
private fun SelectedModelsCompactRow(
    selectedModels: List<CatalogModel>,
    maxSelected: Int,
    canAdd: Boolean,
    onRemove: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SelectionChipRow(
            selectedModels = selectedModels,
            maxSelected = maxSelected,
            canAdd = canAdd,
            onRemove = onRemove,
            onAddFirstAvailable = onAddFirstAvailable,
            modifier = Modifier.weight(1f, fill = false),
        )
        SelectionProgress(
            selectedCount = selectedModels.size,
            maxSelected = maxSelected,
        )
    }
}

/**
 * The same selection surface as [SelectedModelsStrip], but as a raised card
 * that wraps its chips — used by the two-pane layout, where the chips live in
 * their own column instead of one scrolling row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectedModelsPanel(
    selectedModels: List<CatalogModel>,
    maxSelected: Int,
    canAdd: Boolean,
    onRemove: (String) -> Unit,
    onAddFirstAvailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RowShape,
        color = MaterialTheme.colorScheme.subtleSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.subtleBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.selected_section).uppercase(),
                    style = MonoSmall,
                    color = MaterialTheme.colorScheme.mutedForeground,
                    modifier = Modifier.weight(1f),
                )
                SelectionProgress(
                    selectedCount = selectedModels.size,
                    maxSelected = maxSelected,
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selectedModels.forEach { model ->
                    SelectedModelChip(
                        model = model,
                        onRemove = { onRemove(model.id) },
                    )
                }
                repeat((maxSelected - selectedModels.size).coerceAtLeast(0)) {
                    EmptySlotChip(
                        enabled = canAdd,
                        onClick = onAddFirstAvailable,
                    )
                }
            }
        }
    }
}

/**
 * One selected model as a chip: provider mark, name, remove action.
 *
 * The chip body is the palette's warm tonal container and the *mark* carries
 * the brand accent, so "selected" is one visual language across the strip,
 * the rows, and the top-bar meter.
 */
@Composable
fun SelectedModelChip(
    model: CatalogModel,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = ChipShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderMark(provider = model.provider, size = 22.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = model.displayName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(
                        R.string.remove_model_name,
                        model.displayName,
                    ),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * A free slot, drawn as a dashed ghost chip. Tapping it selects the first
 * available model (the visible results first, then the whole catalog) — the
 * same action the old "+ Add" chip offered, but the dashed outline makes it
 * read as an empty slot rather than a sixth model.
 */
@Composable
private fun EmptySlotChip(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outline = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    Box(
        modifier = modifier
            .clip(ChipShape)
            .background(MaterialTheme.colorScheme.surface, ChipShape)
            .drawBehind {
                val radius = 12.dp.toPx()
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                        ),
                    ),
                )
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.add_model_slot),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.subtleForeground
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Top-bar progress meter
// ---------------------------------------------------------------------------

/**
 * The selection meter: one dot per slot — filled up to the selection count —
 * plus the running "2 of 5 selected" in mono.
 *
 * It makes the limit and the current count readable without scrolling
 * (Part 08), and it is the one place the count is shown in words rather
 * than only as chips.
 */
@Composable
fun SelectionProgress(
    selectedCount: Int,
    maxSelected: Int,
    modifier: Modifier = Modifier,
) {
    // Clamped: a selection restored from an older build (or a preview/test that
    // hand-builds the state) can carry more ids than today's cap, and a raw
    // count would fill no dot past the last slot while reading "6 of 5".
    val visibleCount = selectedCount.coerceAtMost(maxSelected).coerceAtLeast(0)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(maxSelected) { index ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            color = if (index < visibleCount) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
        Text(
            text = stringResource(R.string.selected_counter, visibleCount, maxSelected),
            style = MonoSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------------
// List
// ---------------------------------------------------------------------------

/** One provider's models, in catalog order. */
private data class ProviderGroup(
    val provider: String,
    val models: List<CatalogModel>,
)

/**
 * Groups the filtered catalog by provider and orders the sections alphabetically
 * by display name. First-appearance order alone would depend on upstream
 * ordering (and on which rows land in the synthetic "other" bucket), so the
 * table of contents stays stable regardless of catalog order.
 */
private fun groupByProvider(models: List<CatalogModel>): List<ProviderGroup> {
    val grouped = LinkedHashMap<String, MutableList<CatalogModel>>()
    models.forEach { model ->
        grouped.getOrPut(model.provider) { mutableListOf() }.add(model)
    }
    return grouped.entries
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { providerDisplayName(it.key) })
        .map { (provider, list) -> ProviderGroup(provider, list) }
}

/**
 * The picker list: provider sections with sticky headers, and distinct
 * loading / error / no-match / empty-catalog states (Part 04).
 *
 * @param columns how many card columns the rows are laid out in. A single
 *   column keeps the provider sections as sticky headers (LazyColumn); more
 *   than one switches to a grid, where each provider header spans a full row.
 *   Sticky headers are not supported by LazyVerticalGrid, so wide layouts trade
 *   the pinned header for a second column.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModelPickerList(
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
    columns: Int = 1,
    denseRows: Boolean = false,
    sort: ModelSort = ModelSort.NAME,
) {
    // Filter/sort changes reorder or shrink the list. With keyed rows Compose
    // anchors the scroll to the first visible item's key, which lands mid-
    // list (or jumps when the key vanishes). Reset both list states to the
    // top so a new result set always starts at its first row.
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    // Query changes snap — animating on every keystroke feels laggy. Sort
    // switches glide to the top so the reorder plays out underneath the
    // motion, unless the anchor already threw the viewport deep into the
    // list — those snap, a long glide reads as a jump anyway.
    var previousSort by remember { mutableStateOf(sort) }
    var previousQuery by remember { mutableStateOf(onQuery) }
    LaunchedEffect(onQuery, sort) {
        val sortChanged = previousSort != sort
        val queryChanged = previousQuery != onQuery
        previousSort = sort
        previousQuery = onQuery
        // First composition after a recreation (rotation, fold posture,
        // process death): nothing changed, but this effect still runs and the
        // plain-remember flags read false — bailing out preserves the scroll
        // position the list/grid states just restored via rememberSaveable.
        if (!sortChanged && !queryChanged) return@LaunchedEffect
        val glide = sortChanged && !queryChanged &&
            listState.firstVisibleItemIndex < MaxGlideResetItems &&
            gridState.firstVisibleItemIndex < MaxGlideResetItems
        if (glide) {
            listState.animateScrollToItem(0)
            gridState.animateScrollToItem(0)
        } else {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
        }
    }
    // Flat (date-sorted) mode has no provider header at the top — the first
    // row would sit ~3 dp under the SELECTED strip. Give the list the same
    // 12 dp lead-in the header rows carry in NAME mode.
    val listTopPadding = if (sort == ModelSort.NAME) 0.dp else 12.dp
    // Loading → list is a one-time swap per screen open: a 200 ms crossfade
    // bridges it instead of the skeleton vanishing in a frame. Error/empty
    // states stay instant — they replace data the user is reading, where a
    // fade reads as hesitation.
    Crossfade(
        targetState = status == SelectionStatus.Loading,
        animationSpec = tween(Motion.CrossfadeDuration, easing = Motion.EaseOut),
        label = "picker-loading-crossfade",
        modifier = modifier,
    ) { loading ->
        if (loading) {
            PickerLoading(modifier = Modifier)
        } else {
            when {
                status == SelectionStatus.Error -> PickerMessage(
                    icon = Icons.Outlined.Warning,
                    title = stringResource(R.string.catalog_error),
                    body = errorMessage,
                    modifier = Modifier,
                    action = {
                        Text(
                            text = stringResource(R.string.retry),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onRetry),
                        )
                    },
                )
                filtered.isEmpty() && catalog.isNotEmpty() -> PickerMessage(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.no_match_title),
                    body = stringResource(R.string.no_models_match, onQuery),
                    modifier = Modifier,
                )
                catalog.isEmpty() -> PickerMessage(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.catalog_empty),
                    modifier = Modifier,
                )
                else -> {
                    // NAME keeps the provider-grouped layout; the date modes flatten
                    // the list — the screen has already ordered `filtered`, so the
                    // rows below render straight through with no section headers,
                    // each row carrying its provider and release date (flat = true).
                    val groups = remember(filtered, sort) {
                        if (sort == ModelSort.NAME) groupByProvider(filtered) else emptyList()
                    }
                    if (columns <= 1) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState,
                            contentPadding = PaddingValues(top = listTopPadding, bottom = 12.dp),
                        ) {
                            groups.forEach { group ->
                                stickyHeader(key = "header-${group.provider}") {
                                    ProviderSectionHeader(
                                        provider = group.provider,
                                        count = group.models.size,
                                        // Fades sections in/out across mode switches. No
                                        // placement spec — the sticky pin must never
                                        // fight a spring while scrolling.
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                    )
                                }
                                items(group.models, key = { it.id }) { model ->
                                    ModelRow(
                                        model = model,
                                        selected = model.id in selectedIds,
                                        onToggle = { onToggle(model.id) },
                                        onOpenDetails = { onOpenDetails(model.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            placementSpec = ItemPlacementSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                        dense = denseRows,
                                    )
                                }
                            }
                            if (sort != ModelSort.NAME) {
                                items(filtered, key = { it.id }) { model ->
                                    ModelRow(
                                        model = model,
                                        selected = model.id in selectedIds,
                                        onToggle = { onToggle(model.id) },
                                        onOpenDetails = { onOpenDetails(model.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            placementSpec = ItemPlacementSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                        dense = denseRows,
                                        flat = true,
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.fillMaxSize(),
                            state = gridState,
                            contentPadding = PaddingValues(top = listTopPadding, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(PickerGridGutter),
                        ) {
                            groups.forEach { group ->
                                item(
                                    key = "header-${group.provider}",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    ProviderSectionHeader(
                                        provider = group.provider,
                                        count = group.models.size,
                                        // Grid section headers are ordinary items, so
                                        // they take the placement spring as well.
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            placementSpec = ItemPlacementSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                    )
                                }
                                items(group.models, key = { it.id }) { model ->
                                    ModelRow(
                                        model = model,
                                        selected = model.id in selectedIds,
                                        onToggle = { onToggle(model.id) },
                                        onOpenDetails = { onOpenDetails(model.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            placementSpec = ItemPlacementSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                        dense = denseRows,
                                    )
                                }
                            }
                            if (sort != ModelSort.NAME) {
                                items(filtered, key = { it.id }) { model ->
                                    ModelRow(
                                        model = model,
                                        selected = model.id in selectedIds,
                                        onToggle = { onToggle(model.id) },
                                        onOpenDetails = { onOpenDetails(model.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ItemFadeInSpec,
                                            placementSpec = ItemPlacementSpec,
                                            fadeOutSpec = ItemFadeOutSpec,
                                        ),
                                        dense = denseRows,
                                        flat = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sticky provider header: the brand name in mono, the model count on the
 * right, and a hairline that separates the section from the next one.
 *
 * It paints the page canvas behind itself so rows scrolling underneath are
 * masked instead of bleeding through the sticky header.
 */
@Composable
private fun ProviderSectionHeader(
    provider: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Gutter, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = providerDisplayName(provider).uppercase(),
                style = MonoSmall,
                color = MaterialTheme.colorScheme.mutedForeground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = count.toString(),
                style = MonoSmall,
                color = MaterialTheme.colorScheme.subtleForeground,
            )
        }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.subtleBorder)
    }
}

/**
 * One catalog row.
 *
 * The card is the control: tapping it toggles the model, and the row carries
 * a checkbox role so TalkBack announces "checked" / "not checked" (Part 09).
 * The trailing info button is a sibling action and never toggles the model.
 *
 * A selected row is marked four ways, so the state never depends on colour
 * alone: a crimson accent rail, a filled check disc instead of an empty ring,
 * a tinted card, and a heavier crimson border.
 *
 * @param dense two-column grid card narrower than the dense threshold: the
 *   name and id step down (12 sp / 10 sp) and the leading gaps tighten from
 *   12 dp to 8 dp, so a full model name still fits a 296 dp card instead of
 *   ellipsizing to "Claude Sonn…". The disc and info button keep their sizes —
 *   the info button in particular must keep its 48 dp touch target (Part 09).
 * @param flat date-sorted (flat) list mode: no provider section headers carry
 *   the provider, so a third line states it plus the release date the sort is
 *   keyed on. Undated rows show the provider alone — never an implied date.
 */
@Composable
private fun ModelRow(
    model: CatalogModel,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    dense: Boolean = false,
    flat: Boolean = false,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "model-row-container",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.subtleBorder
        },
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "model-row-border",
    )
    val nameColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "model-row-name",
    )
    val idColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "model-row-id",
    )
    val railColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "model-row-rail",
    )
    // Dense-row type: the theme roles stepped down two sp, derived here (not
    // hardcoded file-level copies) so a future Typography/MonoSmall change
    // cannot silently diverge from its dense variant.
    val denseNameStyle = MaterialTheme.typography.titleSmall.copy(
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    val denseIdStyle = MonoSmall.copy(
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (dense) DenseRowInset else Gutter - 4.dp, vertical = 3.dp)
            .clip(RowShape)
            .background(containerColor, RowShape)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RowShape,
            )
            .toggleable(
                value = selected,
                onValueChange = { onToggle() },
                role = Role.Checkbox,
            ),
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (dense) 8.dp else 10.dp,
                end = 4.dp,
                top = if (dense) 8.dp else 10.dp,
                bottom = if (dense) 8.dp else 10.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Accent rail: the editorial marker for a selected row.
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(railColor),
            )
            Spacer(Modifier.width(if (dense) 8.dp else 12.dp))
            SelectionDisc(selected = selected)
            Spacer(Modifier.width(if (dense) 8.dp else 12.dp))
            ProviderMark(provider = model.provider, size = if (dense) 28.dp else 34.dp)
            Spacer(Modifier.width(if (dense) 8.dp else 12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.displayName,
                    style = if (dense) denseNameStyle else MaterialTheme.typography.titleSmall,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = model.fullName,
                    style = if (dense) denseIdStyle else MonoSmall,
                    color = idColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (flat) {
                    val date = CatalogDateFormat.format(model.released)
                    Text(
                        text = if (date != null) {
                            "${providerDisplayName(model.provider)} · $date"
                        } else {
                            providerDisplayName(model.provider)
                        },
                        style = if (dense) denseIdStyle else MonoSmall,
                        color = idColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onOpenDetails) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(
                        R.string.model_details_name,
                        model.displayName,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * The selection disc: a filled crimson disc with a check when the model is
 * selected, an empty ring when it is not.
 *
 * Decorative — the row itself is the control, and the row's checkbox role
 * carries the state to accessibility services.
 */
@Composable
private fun SelectionDisc(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val size = 22.dp
    // Crossfade instead of a hard swap: the disc morphs from the outlined
    // empty slot to the filled check in 140 ms, so a toggle reads as feedback
    // rather than a teleport. Subtle enough for a tens-per-day action.
    Crossfade(
        targetState = selected,
        animationSpec = Motion.out(Motion.FeedbackDuration),
        label = "selection-disc",
        modifier = modifier.size(size),
    ) { isSelected ->
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Notices and empty states
// ---------------------------------------------------------------------------

/**
 * The blocked-pick notice ("5 models selected. Remove one to compare
 * another."). Marked as a polite live region so its appearance is announced;
 * repeated blocked attempts are re-announced from the screen through
 * `announceForAccessibility` on each alerts bump (Part 04).
 */
@Composable
fun LimitNotice(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(
                    R.string.model_limit_reached,
                    CatalogContract.MAX_SELECTED,
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/**
 * A centred message for the list's non-list states: an icon in a muted disc,
 * a title, an optional body, an optional action.
 */
@Composable
private fun PickerMessage(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.subtleSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.subtleForeground,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}

/**
 * Loading placeholder: skeleton rows that breathe while the catalog loads.
 * No shimmer — a slow alpha pulse on flat surfaces, which stays legible in
 * both themes and costs one animation.
 */
@Composable
private fun PickerLoading(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "picker-loading")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "picker-loading-alpha",
    )
    val loadingText = stringResource(R.string.catalog_loading)
    Column(
        modifier = modifier
            .padding(horizontal = Gutter - 4.dp)
            .semantics { contentDescription = loadingText },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(7) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RowShape)
                    .background(MaterialTheme.colorScheme.subtleSurface.copy(alpha = alpha)),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Action bar
// ---------------------------------------------------------------------------

/** Bar padding: the block bar breathes; the compact bar gives height back to the list. */
private val BarVertical = 12.dp
private val CompactBarVertical = 6.dp

/**
 * The bottom action bar: a hairline, then the solid Done button that reports
 * the running count.
 *
 * @param compact lays the button out as a content-width pill pinned to the
 *   trailing edge instead of a full-width block. A short landscape window has
 *   width to spare but no height, so stretching the CTA edge to edge only made
 *   it read as a page footer. Centring the pill was worse: on a 914 dp landscape
 *   phone the 148 dp-wide button left ~75% of the band empty and parked the
 *   primary action in the one spot a landscape thumb reaches last — the middle
 *   of the bottom edge, over the list it is meant to dismiss. Trailing puts it
 *   under the right thumb and matches the landscape mock in Part 08, and the
 *   tighter vertical padding returns 12 dp of height to the rows.
 */
@Composable
fun PickerActionBar(
    selectedCount: Int,
    maxSelected: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.subtleBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = Gutter,
                        vertical = if (compact) CompactBarVertical else BarVertical,
                    ),
                contentAlignment = if (compact) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                CtaButton(
                    onClick = onDone,
                    modifier = if (compact) Modifier else Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            R.string.done_count,
                            selectedCount,
                            maxSelected,
                        ),
                    )
                }
            }
        }
    }
}
