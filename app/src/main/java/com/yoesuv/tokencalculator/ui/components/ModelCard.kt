package com.yoesuv.tokencalculator.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.CoverageResult
import com.yoesuv.tokencalculator.domain.Fx
import com.yoesuv.tokencalculator.domain.PriceKind
import com.yoesuv.tokencalculator.domain.Pricing
import com.yoesuv.tokencalculator.domain.TokenFormat
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.formatPriceInfo
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme

/**
 * Per-composition card environment: FX table + USD balance + committed mix,
 * plus the cross-model comparison ([coverageShares], keyed by model id).
 */
data class ModelCardEnv(
    val fx: Fx,
    val balanceUsd: Double,
    val usageMix: UsageMix,
    val coverageShares: Map<String, CoverageShare> = emptyMap(),
)

/**
 * Where one model's coverage sits inside the selected comparison set.
 *
 * Carries both halves of the answer: [result] is what the card prints and
 * [fraction] (0..1) is what its bar draws. They come from the same
 * `Pricing.coverageFor` call, so the number and the bar can never disagree.
 */
data class CoverageShare(val result: CoverageResult, val fraction: Float)

/**
 * Compares estimated coverage across the selected models (Option A "compare" list).
 *
 * - [CoverageResult.Unlimited] is the largest possible value: full bar.
 * - Paid bars scale against the largest finite token count in the set.
 * - [CoverageResult.Unavailable] gets no share, so it is never ranked or drawn as 0.
 */
fun comparisonShares(
    models: List<CatalogModel>,
    balanceUsd: Double,
    mix: UsageMix,
): Map<String, CoverageShare> {
    val results = models.associate { it.id to Pricing.coverageFor(balanceUsd, it, mix) }
    val finiteMax = results.values
        .filterIsInstance<CoverageResult.Paid>()
        .maxOfOrNull { it.tokens }
        ?.toDouble()
        ?: 0.0
    return results.mapValues { (_, result) -> shareOf(result, finiteMax) }
}

/**
 * The share for a card rendered outside a comparison set (a preview, or a
 * lone card). Vite's `coverageBaselineTokens` makes a single priced slot its
 * own leader, so its bar reads full rather than an arbitrary stub.
 */
fun coverageShareFor(
    model: CatalogModel,
    balanceUsd: Double,
    mix: UsageMix,
): CoverageShare {
    val result = Pricing.coverageFor(balanceUsd, model, mix)
    val baselineTokens = (result as? CoverageResult.Paid)?.tokens?.toDouble() ?: 0.0
    return shareOf(result, baselineTokens)
}

private fun shareOf(result: CoverageResult, finiteMax: Double): CoverageShare {
    val fraction = when (result) {
        CoverageResult.Unlimited -> 1f
        is CoverageResult.Paid ->
            if (finiteMax > 0.0) (result.tokens.toDouble() / finiteMax).toFloat().coerceIn(0f, 1f) else 0f
        CoverageResult.Unavailable -> 0f
    }
    return CoverageShare(result = result, fraction = fraction)
}

/**
 * One selected model in the comparison list: provider + name, the estimated
 * coverage with a bar relative to the other models, the "Best" badge, and the
 * input/output prices in the active currency. Layout-agnostic: the caller
 * supplies width (list row or grid cell) via [modifier].
 *
 * @param onOpenDetails tapping the card body opens the model details sheet.
 * @param onRemove the trailing ✕ button; it consumes its own click and never
 *   falls through to [onOpenDetails].
 * @param compact height-Compact window metrics (phone landscape): 12 dp insets,
 *   a 28 dp provider mark and 8 dp between the sections. A landscape phone
 *   splits the window into a controls pane plus a grid as narrow as ~240 dp per
 *   card, where the roomy portrait metrics would push the price row and the
 *   remove target out of the card.
 */
@Composable
fun ModelCard(
    model: CatalogModel,
    env: ModelCardEnv,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val cardPadding = if (compact) 12.dp else 16.dp
    val providerMarkSize = if (compact) 28.dp else 36.dp
    val titleGap = if (compact) 8.dp else 12.dp
    val headerGap = if (compact) 10.dp else 14.dp
    // Accessible per-model label per Part 06 ("such as Remove Model A").
    val removeLabel = stringResource(R.string.remove_model_name, model.displayName)
    // The share map already carries the CoverageResult it was built from, so the
    // printed value and the bar come from one computation. A card rendered with
    // no comparison set (preview, standalone) prices itself instead of showing 0.
    val share = env.coverageShares[model.id]
        ?: coverageShareFor(model, env.balanceUsd, env.usageMix)
    val coverage = share.result
    val shape = RoundedCornerShape(16.dp)
    ElevatedCard(
        onClick = onOpenDetails,
        modifier = modifier
            .fillMaxWidth()
            .sectionShadow(shape)
            .elevatedCardBorder(shape = shape),
        shape = shape,
        colors = elevatedCardColors(),
        elevation = sectionCardElevation(),
    ) {
        Column(Modifier.padding(cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderMark(provider = model.provider, size = providerMarkSize)
                Spacer(Modifier.width(titleGap))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        model.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        model.provider,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // The 48dp touch target is pulled 12dp into the card margin so the
                // 24dp glyph sits on the same 16dp inset as the content below it.
                IconButton(onClick = onRemove, modifier = Modifier.offset(x = 12.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = removeLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(headerGap))
            Text(
                stringResource(R.string.estimated_coverage),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CoverageValue(coverage)
            if (coverage !is CoverageResult.Unavailable) {
                Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
                CoverageBar(fraction = share.fraction)
            }
            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                PriceColumn(
                    labelRes = R.string.input_price,
                    price = formatPriceInfo(model, PriceKind.INPUT, env.fx),
                    modifier = Modifier.weight(1f),
                )
                PriceColumn(
                    labelRes = R.string.output_price,
                    price = formatPriceInfo(model, PriceKind.OUTPUT, env.fx),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Single rounded track filled in place, same colours as the usage composition
 * sheet's MixBar. Kept slim (6dp, 3dp radius) so it reads as a comparison
 * gauge under the price, not a second headline.
 */
@Composable
private fun CoverageBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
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

@Composable
private fun PriceColumn(labelRes: Int, price: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.price_per_1m, price),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

/**
 * Preview-only catalog row. Prices are US cents per 1M tokens
 * ($3.00 in / $15.00 out / $0.30 cache read), so `UsageMix.DEFAULT` blends to
 * $2.445 per 1M and a $25 balance covers ≈ 10.22M tokens.
 */
private fun previewModel(
    id: String = "claude-sonnet-4-5",
    displayName: String = "Claude Sonnet 4.5",
    provider: String = "anthropic",
    inputCents: Double = 300.0,
    outputCents: Double = 1_500.0,
    cacheCents: Double? = 30.0,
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
    fullName = "anthropic/$id",
    provider = provider,
)

private val previewEnv = ModelCardEnv(
    fx = makeFx("USD"),
    balanceUsd = 25.0,
    usageMix = UsageMix.DEFAULT,
)

@Preview(name = "ModelCard — light", showBackground = true, widthDp = 400, heightDp = 220)
@Preview(
    name = "ModelCard — dark",
    showBackground = true,
    widthDp = 400,
    heightDp = 220,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ModelCardPreview() {
    TokenCalculatorTheme {
        ModelCard(
            model = previewModel(),
            env = previewEnv,
            onOpenDetails = {},
            onRemove = {},
        )
    }
}

/** Same card in a rupiah display currency: prices and the label convert, the token math does not. */
@Preview(name = "ModelCard — IDR", showBackground = true, widthDp = 400, heightDp = 220)
@Composable
private fun ModelCardRupiahPreview() {
    TokenCalculatorTheme {
        ModelCard(
            model = previewModel(
                id = "kimi-k3",
                displayName = "Kimi K3",
                provider = "moonshotai",
            ),
            env = ModelCardEnv(
                // Offline FX fallback for IDR (see currencyConfig).
                fx = Fx("IDR", mapOf("IDR" to 17_920.0)),
                balanceUsd = 25.0,
                usageMix = UsageMix.DEFAULT,
            ),
            onOpenDetails = {},
            onRemove = {},
        )
    }
}

/**
 * The three coverage outcomes side by side: a paid estimate, a genuinely free
 * rate ("Unlimited"), and an unpublished input price ("Unavailable" — never
 * rendered as 0 or as free).
 */
@Preview(name = "ModelCard — coverage states", showBackground = true, widthDp = 400, heightDp = 660)
@Composable
private fun ModelCardCoverageStatesPreview() {
    TokenCalculatorTheme {
        Column {
            ModelCard(
                model = previewModel(),
                env = previewEnv,
                onOpenDetails = {},
                onRemove = {},
            )
            ModelCard(
                model = previewModel(
                    id = "llama-free",
                    displayName = "Llama Free",
                    provider = "meta",
                    inputCents = 0.0,
                    outputCents = 0.0,
                    cacheCents = 0.0,
                ),
                env = previewEnv,
                onOpenDetails = {},
                onRemove = {},
            )
            ModelCard(
                model = previewModel(
                    id = "mystery-model",
                    displayName = "Mystery Model",
                    provider = "unknown-lab",
                    inputCents = Double.NaN,
                ),
                env = previewEnv,
                onOpenDetails = {},
                onRemove = {},
            )
        }
    }
}
