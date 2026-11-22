package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.domain.CatalogDateFormat
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.Fx
import com.yoesuv.tokencalculator.domain.PriceKind
import com.yoesuv.tokencalculator.domain.PriceOverrideMap
import com.yoesuv.tokencalculator.domain.centsFromDisplayPrice
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.domain.editablePriceText
import com.yoesuv.tokencalculator.domain.formatPriceInfo
import com.yoesuv.tokencalculator.domain.formatModalities
import com.yoesuv.tokencalculator.domain.formatTokens
import com.yoesuv.tokencalculator.domain.parsePriceInput
import com.yoesuv.tokencalculator.domain.sanitizeBalanceInput
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.MonoSmall

/**
 * Content width at which pricing and specs sit side by side. Below it (phone
 * sheets, the narrow details pane) they stack. Measured from the content's own
 * constraints, so the same composable adapts wherever it is hosted.
 */
private val WIDE_LAYOUT_MIN_WIDTH = 600.dp

/** Tablet sheets stop growing here instead of stretching edge to edge. */
private val CONTENT_MAX_WIDTH = 640.dp

private val CardShape = RoundedCornerShape(16.dp)

/**
 * Model details sheet content — shared by the calculator (deep link + slots)
 * and the picker's info action. Reads the *same* catalog the picker filters,
 * so facts always match the cards (Part 04: one catalog, one source of truth).
 *
 * Part 05: the three price rows are editable inline. At most one row is in
 * edit mode at a time ([PriceRow]); the other rows' edit actions stay disabled
 * until Save/Cancel closes it, so a typed draft cannot be replaced by accident.
 * Dismissing the sheet discards an unsaved edit (the editor state dies with it), and
 * a saved override is applied by the caller through [onSavePrice] — the
 * merged catalog model the caller passes back on the next recomposition
 * shows it immediately, with an **edited** tag on the row.
 *
 * Layout: a tonal header, then a pricing card and a specifications card.
 * Adaptive by content width — stacked below [WIDE_LAYOUT_MIN_WIDTH], side by
 * side at or above it.
 */
@Composable
fun ModelDetailsContent(
    model: CatalogModel?,
    fx: Fx,
    priceOverrides: PriceOverrideMap,
    onSavePrice: (kind: PriceKind, centsPerMillion: Double) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<PriceKind?>(null) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Scroll only as a fallback when the space is too short (small or landscape screens).
            .verticalScroll(rememberScrollState()),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val wide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                model?.let { current ->
                    val editedKinds = priceOverrides[current.id]?.kinds ?: emptySet()
                    val specs = buildList {
                        add(stringResource(R.string.context_window) to formatTokens(current.context))
                        current.max?.let { add(stringResource(R.string.max_output) to formatTokens(it)) }
                        formatModalities(current.modalities)?.let {
                            add(stringResource(R.string.modalities) to it)
                        }
                        CatalogDateFormat.format(current.released)?.let {
                            add(stringResource(R.string.released) to it)
                        }
                        CatalogDateFormat.format(current.cutoff)?.let {
                            add(stringResource(R.string.knowledge_cutoff) to it)
                        }
                    }

                    ModelHeader(current)
                    Spacer(Modifier.height(12.dp))

                    // The cache row renders even when unpublished ("—" + editor with an
                    // empty prefill) — the editor must never invent a starting price,
                    // but the user may still add one (Vite `MODEL_FACTS.cache`).
                    val pricing: @Composable (Modifier) -> Unit = { cardModifier ->
                        DetailsCard(
                            title = stringResource(R.string.pricing_section),
                            modifier = cardModifier,
                        ) {
                            PriceRow(
                                model = current,
                                kind = PriceKind.INPUT,
                                labelRes = R.string.detail_input_price,
                                fx = fx,
                                edited = PriceKind.INPUT in editedKinds,
                                editing = editing == PriceKind.INPUT,
                                canStartEdit = editing == null,
                                onStartEdit = { editing = PriceKind.INPUT },
                                onStopEdit = { editing = null },
                                onSavePrice = onSavePrice,
                            )
                            HorizontalDivider(color = dividerColor())
                            PriceRow(
                                model = current,
                                kind = PriceKind.OUTPUT,
                                labelRes = R.string.detail_output_price,
                                fx = fx,
                                edited = PriceKind.OUTPUT in editedKinds,
                                editing = editing == PriceKind.OUTPUT,
                                canStartEdit = editing == null,
                                onStartEdit = { editing = PriceKind.OUTPUT },
                                onStopEdit = { editing = null },
                                onSavePrice = onSavePrice,
                            )
                            HorizontalDivider(color = dividerColor())
                            PriceRow(
                                model = current,
                                kind = PriceKind.CACHE,
                                labelRes = R.string.detail_cache_price,
                                fx = fx,
                                edited = PriceKind.CACHE in editedKinds,
                                editing = editing == PriceKind.CACHE,
                                canStartEdit = editing == null,
                                onStartEdit = { editing = PriceKind.CACHE },
                                onStopEdit = { editing = null },
                                onSavePrice = onSavePrice,
                            )
                        }
                    }
                    val specsCard: @Composable (Modifier) -> Unit = { cardModifier ->
                        DetailsCard(
                            title = stringResource(R.string.specs_section),
                            modifier = cardModifier,
                        ) {
                            specs.forEachIndexed { index, (label, value) ->
                                if (index > 0) HorizontalDivider(color = dividerColor())
                                DetailRow(label, value)
                            }
                        }
                    }

                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            pricing(Modifier.weight(1f))
                            specsCard(Modifier.weight(1f))
                        }
                    } else {
                        pricing(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        specsCard(Modifier.fillMaxWidth())
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    FilledTonalButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
                }
            }
        }
    }
}

/** Tonal header: provider mark, display name, full model ID, and provider. */
@Composable
private fun ModelHeader(model: CatalogModel) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderMark(model.provider)
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    model.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    model.fullName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    model.provider,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** A titled section card on the shared section-card styling. */
@Composable
private fun DetailsCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        modifier = modifier
            .sectionShadow(shape = CardShape)
            .elevatedCardBorder(shape = CardShape),
        shape = CardShape,
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                title,
                style = MonoSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun dividerColor() = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

/**
 * One editable price row: the formatted value plus a 48dp edit action, or the
 * inline editor while this row is the one being edited. A session override
 * shows an **edited** tag under the label (Vite `PriceRow` + `picker-pop-edited`).
 * [canStartEdit] is false while another row owns the editor, so its unsaved
 * draft cannot be silently discarded.
 */
@Composable
private fun PriceRow(
    model: CatalogModel,
    kind: PriceKind,
    labelRes: Int,
    fx: Fx,
    edited: Boolean,
    editing: Boolean,
    canStartEdit: Boolean,
    onStartEdit: () -> Unit,
    onStopEdit: () -> Unit,
    onSavePrice: (PriceKind, Double) -> Unit,
) {
    val label = stringResource(labelRes)
    if (editing) {
        PriceEditor(
            model = model,
            kind = kind,
            label = label,
            fx = fx,
            onSave = { cents ->
                onSavePrice(kind, cents)
                onStopEdit()
            },
            onCancel = onStopEdit,
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MonoLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (edited) {
                    Surface(
                        modifier = Modifier.padding(top = 4.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            stringResource(R.string.edited),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                formatPriceInfo(model, kind, fx),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.size(4.dp))
            FilledTonalIconButton(
                onClick = onStartEdit,
                enabled = canStartEdit,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(
                        R.string.price_edit_cd,
                        label,
                        model.displayName
                    ),
                )
            }
        }
    }
}

/**
 * Inline editor for one price (Vite `PriceEditor`): prefilled with the
 * current per-1M price in the active currency without grouping; Save is
 * enabled only while the draft parses to a non-negative amount. Enter (the
 * IME Done action) saves; the text is sanitized with the same rules as the
 * balance field, so locale separators and negatives behave identically.
 * The field spans the full card width and the actions sit beneath it, so the
 * editor fits the narrow details pane.
 */
@Composable
private fun PriceEditor(
    model: CatalogModel,
    kind: PriceKind,
    label: String,
    fx: Fx,
    onSave: (cents: Double) -> Unit,
    onCancel: () -> Unit,
) {
    // Keyed so a different model, price slot or currency re-prefills the field:
    // without the keys the editor would keep showing the previous price (and
    // Save would write it to the newly opened slot). rememberSaveable, not
    // remember, so rotating while editing keeps the user's typed draft.
    var draft by rememberSaveable(model.id, kind, fx.currency) {
        mutableStateOf(editablePriceText(model, kind, fx))
    }
    val parsed = parsePriceInput(draft, fx.currency)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun save() {
        val value = parsed ?: return
        // Null = the amount is too large to store as cents (see
        // centsFromDisplayPrice); leave the editor open rather than save a
        // silently wrong price.
        val cents = centsFromDisplayPrice(value, fx) ?: return
        focusManager.clearFocus(force = true)
        onSave(cents)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { raw -> draft = sanitizeBalanceInput(raw, fx.currency) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            label = { Text(label) },
            prefix = { Text("${currencyConfig(fx.currency).symbol} ") },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (currencyConfig(fx.currency).isDecimalKeyboard) {
                    KeyboardType.Decimal
                } else {
                    KeyboardType.Number
                },
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
            singleLine = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Spacer(Modifier.size(8.dp))
            Button(
                onClick = ::save,
                enabled = parsed != null,
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

/** One spec fact row — label on the left, value on the right (wraps if long). */
@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MonoLabel,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            value,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}
