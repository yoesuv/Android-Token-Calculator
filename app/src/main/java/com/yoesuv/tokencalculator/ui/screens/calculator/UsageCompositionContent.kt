package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
import com.yoesuv.tokencalculator.ui.components.elevatedCardBorder
import com.yoesuv.tokencalculator.ui.components.elevatedCardColors
import com.yoesuv.tokencalculator.ui.components.sectionCardElevation
import com.yoesuv.tokencalculator.ui.components.sectionShadow
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.MonoSmall
import com.yoesuv.tokencalculator.ui.theme.coolFg
import kotlin.math.roundToInt

/**
 * Tonal section cards (Composition + Live preview) replace the flat column,
 * matching the picker's section-card styling: a tonal header, then a titled
 * Composition card holding the three sliders, and a titled Live preview card
 * with a stacked mix bar and its legend. Notes and the Reset/Apply pair sit
 * below the cards.
 */
@Composable
fun UsageCompositionContent(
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
            // Scroll only as a fallback when the space is too short (small or landscape screens).
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
            .navigationBarsPadding(),
    ) {
        val total = draft.cachePercent + draft.inputPercent + draft.outputPercent

        UsageHeader(
            description = stringResource(R.string.usage_composition_description),
            onDismiss = onDismiss,
        )
        Spacer(Modifier.height(12.dp))

        SectionCard(stringResource(R.string.composition_section)) {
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
        }

        Spacer(Modifier.height(12.dp))
        SectionCard(stringResource(R.string.preview_section)) {
            MixBar(draft = draft, total = total)
            Spacer(Modifier.height(8.dp))
            MixLegend(
                cacheLabel = stringResource(R.string.usage_cache_read),
                inputLabel = stringResource(R.string.usage_input),
                outputLabel = stringResource(R.string.usage_output),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.usage_total_percent, total),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Spacer(Modifier.height(12.dp))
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
            FilledTonalButton(onClick = onReset) { Text(stringResource(R.string.reset)) }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onApply,
                enabled = draft != committed,
            ) { Text(stringResource(R.string.apply)) }
        }
    }
}

/**
 * Tonal header carrying the title, the description, and a Close action — the
 * same shape as the picker's details header so the editor reads as structured
 * content rather than a flat run of rows.
 */
@Composable
private fun UsageHeader(description: String, onDismiss: () -> Unit) {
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
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.usage_composition_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close),
                )
            }
        }
    }
}

/** A titled section card on the shared section-card styling. */
@Composable
private fun SectionCard(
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

/**
 * Stacked mix bar: one proportional segment per share, plus an untracked
 * remainder track when the shares sum below 100%. Segments draw from the
 * brand tones, each distinct: cache in the accent tone, input in the warm
 * secondary tone, output in the cool tone.
 */
@Composable
private fun MixBar(draft: UsageMix, total: Int) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.coolFg,
    )
    val shares = listOf(draft.cachePercent, draft.inputPercent, draft.outputPercent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        shares.forEachIndexed { index, share ->
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(share.toFloat().coerceAtLeast(0f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .background(colors[index]),
                )
            }
        }
        if (total < 100) {
            Spacer(Modifier.fillMaxHeight().weight((100 - total).toFloat()))
        }
    }
}

/**
 * Three distinct legend dots — one per share — so input stays visually
 * separate from output (warm vs cool tone) instead of blending together.
 */
@Composable
private fun MixLegend(cacheLabel: String, inputLabel: String, outputLabel: String) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.coolFg,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        listOf(cacheLabel, inputLabel, outputLabel).forEachIndexed { index, label ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors[index]),
                )
                Text(label, style = MonoLabel, color = MaterialTheme.colorScheme.onSurface)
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
            style = MonoLabel,
            color = MaterialTheme.colorScheme.onSurface,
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

private val CardShape = RoundedCornerShape(16.dp)
