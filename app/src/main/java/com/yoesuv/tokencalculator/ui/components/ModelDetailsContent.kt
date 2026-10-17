package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.yoesuv.tokencalculator.domain.priceInfoDetails
import com.yoesuv.tokencalculator.domain.sanitizeBalanceInput

/**
 * Model details sheet content — shared by the calculator (deep link + slots)
 * and the picker's info action. Reads the *same* catalog the picker filters,
 * so facts always match the cards (Part 04: one catalog, one source of truth).
 *
 * Part 05: the three price rows are editable inline. At most one row is in
 * edit mode at a time ([PriceRow]); Save/Cancel are explicit, dismissing the
 * sheet discards an unsaved edit (the editor state dies with the sheet), and
 * a saved override is applied by the caller through [onSavePrice] — the
 * merged catalog model the caller passes back on the next recomposition
 * shows it immediately, with an **edited** tag on the row.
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
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(model?.displayName ?: "", style = MaterialTheme.typography.titleLarge)
        model?.let { current ->
            Text(
                current.fullName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                current.provider,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            val editedKinds = priceOverrides[current.id]?.kinds ?: emptySet()
            // The cache row renders even when unpublished ("—" + editor with an
            // empty prefill) — the editor must never invent a starting price,
            // but the user may still add one (Vite `MODEL_FACTS.cache`).
            PriceRow(
                model = current,
                kind = PriceKind.INPUT,
                labelRes = R.string.detail_input_price,
                fx = fx,
                edited = PriceKind.INPUT in editedKinds,
                editing = editing == PriceKind.INPUT,
                onStartEdit = { editing = PriceKind.INPUT },
                onStopEdit = { editing = null },
                onSavePrice = onSavePrice,
            )
            PriceRow(
                model = current,
                kind = PriceKind.OUTPUT,
                labelRes = R.string.detail_output_price,
                fx = fx,
                edited = PriceKind.OUTPUT in editedKinds,
                editing = editing == PriceKind.OUTPUT,
                onStartEdit = { editing = PriceKind.OUTPUT },
                onStopEdit = { editing = null },
                onSavePrice = onSavePrice,
            )
            PriceRow(
                model = current,
                kind = PriceKind.CACHE,
                labelRes = R.string.detail_cache_price,
                fx = fx,
                edited = PriceKind.CACHE in editedKinds,
                editing = editing == PriceKind.CACHE,
                onStartEdit = { editing = PriceKind.CACHE },
                onStopEdit = { editing = null },
                onSavePrice = onSavePrice,
            )
            Spacer(Modifier.height(12.dp))
            DetailRow(stringResource(R.string.context_window), formatTokens(current.context))
            current.max?.let { max ->
                DetailRow(stringResource(R.string.max_output), formatTokens(max))
            }
            formatModalities(current.modalities)?.let { modalityText ->
                DetailRow(stringResource(R.string.modalities), modalityText)
            }
            CatalogDateFormat.format(current.released)?.let { released ->
                DetailRow(stringResource(R.string.released), released)
            }
            CatalogDateFormat.format(current.cutoff)?.let { cutoff ->
                DetailRow(stringResource(R.string.knowledge_cutoff), cutoff)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    }
}

/**
 * One editable price row: the formatted value plus a pencil action, or the
 * inline editor while this row is the one being edited. A session override
 * shows an **edited** tag (Vite `PriceRow` + `picker-pop-edited`).
 */
@Composable
private fun PriceRow(
    model: CatalogModel,
    kind: PriceKind,
    labelRes: Int,
    fx: Fx,
    edited: Boolean,
    editing: Boolean,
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
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatPriceInfo(model, kind, fx),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (edited) {
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(
                        stringResource(R.string.edited),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.padding(start = 2.dp))
                IconButton(
                    onClick = onStartEdit,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.price_edit_cd, label, model.displayName),
                    )
                }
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
    var draft by remember { mutableStateOf(editablePriceText(model, kind, fx)) }
    val parsed = parsePriceInput(draft, fx.currency)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun save() {
        val value = parsed ?: return
        focusManager.clearFocus(force = true)
        onSave(centsFromDisplayPrice(value, fx))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { raw -> draft = sanitizeBalanceInput(raw, fx.currency) },
            modifier = Modifier
                .weight(1f)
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
        TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        TextButton(
            onClick = ::save,
            enabled = parsed != null,
        ) { Text(stringResource(R.string.save)) }
    }
}

/** One details fact row — label on the left, value on the right. */
@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Details price row — label resource + converted money value ("—" when unpublished). */
@Composable
fun PriceFactRow(labelRes: Int, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
