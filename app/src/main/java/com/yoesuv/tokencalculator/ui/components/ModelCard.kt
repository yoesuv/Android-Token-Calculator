package com.yoesuv.tokencalculator.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.yoesuv.tokencalculator.ui.theme.coverageBorder
import com.yoesuv.tokencalculator.ui.theme.coverageSurface
import com.yoesuv.tokencalculator.ui.theme.onCoverageSurface

/**
 * Per-composition card environment: FX table + USD balance + committed mix.
 * Shared by every [ModelCard] slot so the FX conversion and the usage blend
 * are computed once per composition rather than per card.
 */
data class ModelCardEnv(
    val fx: Fx,
    val balanceUsd: Double,
    val usageMix: UsageMix,
)

/**
 * One selected model in the calculator's comparison list (Vite comparison
 * slot): provider chip + names, a remove action, the estimated coverage for
 * the active mix, and the input/output prices in the active currency.
 *
 * Extracted from `CalculatorScreen` so the stacked, two-pane, and tabletop
 * layouts all share one definition, and so it can be previewed in isolation.
 *
 * @param onOpenDetails tapping the card body opens the model details sheet.
 * @param onRemove the trailing ✕ button; it consumes its own click and never
 *   falls through to [onOpenDetails].
 */
@Composable
fun ModelCard(
    model: CatalogModel,
    env: ModelCardEnv,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Accessible per-model label per Part 06 ("such as Remove Model A").
    val removeLabel = stringResource(R.string.remove_model_name, model.displayName)
    ElevatedCard(
        onClick = onOpenDetails,
        modifier = modifier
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
