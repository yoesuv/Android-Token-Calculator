package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.yoesuv.tokencalculator.ui.components.CtaButton
import kotlin.math.roundToInt

/**
 * The usage editor body: three draft sliders (label + live percent on the
 * label row), the total/redistribution notes, and the Reset/Apply pair.
 * Apply is disabled until the draft differs from the committed mix; both
 * hosts discard the draft on dismiss (the editor lives in the ViewModel and
 * is dropped by onUsageSheetDismissed).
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
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .navigationBarsPadding(),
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
