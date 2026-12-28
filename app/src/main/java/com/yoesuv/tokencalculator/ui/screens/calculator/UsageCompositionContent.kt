package com.yoesuv.tokencalculator.ui.screens.calculator

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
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
import com.yoesuv.tokencalculator.ui.theme.Motion
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import com.yoesuv.tokencalculator.ui.theme.rememberUsageMixColors
import kotlin.math.roundToInt

/**
 * Part 07 — the usage composition editor, shared by the portrait/folded bottom
 * sheet and the landscape/Expanded centered dialog (see
 * [UsageCompositionDialogHost]). Tonal section cards (Composition + Live
 * preview) replace the flat column, matching the picker's section-card styling.
 *
 * Three regions, so the primaries never move under the user:
 *  1. a fixed tonal header — title, description, Close;
 *  2. a body that scrolls only when the space is too short — the Composition
 *     card and the Live preview card side by side from
 *     [WIDE_LAYOUT_MIN_WIDTH] of content width (the same threshold the model
 *     details sheet uses for its two cards), stacked below it;
 *  3. a trailing Reset/Apply row directly beneath the body. When the body
 *     fits it is content-sized (`fill = false`), so this row hugs the content
 *     instead of sitting at the bottom; when the body scrolls on short
 *     landscape windows or in the height-capped dialog, Apply stays reachable.
 *     (Part 07: keep Reset/Apply together and accessible.)
 *
 * Insets: the sheet/dialog host owns the vertical ones (the modal sheet applies
 * `SheetDefaults.windowInsets`, the dialog host applies the vertical
 * safe-drawing insets); this content applies a single *symmetric* horizontal
 * inset (see [rememberSymmetricHorizontalInset]) so a landscape display cutout
 * never sits over a slider without pushing the whole editor off-centre.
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
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val horizontalInset = rememberSymmetricHorizontalInset(maxWidth)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalInset),
        ) {
            UsageHeader(
                description = stringResource(R.string.usage_composition_description),
                onDismiss = onDismiss,
                modifier = Modifier.padding(start = ContentGutter, end = ContentGutter, top = 8.dp),
            )

            // fill = false: when the editor fits, it stays content-sized instead of
            // stretching to the sheet's full height and pushing the actions away.
            BoxWithConstraints(modifier = Modifier.weight(1f, fill = false)) {
                val wide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
                val composition: @Composable (Modifier) -> Unit = { cardModifier ->
                    CompositionCard(
                        draft = draft,
                        onSliderChanged = onSliderChanged,
                        onSliderFinished = onSliderFinished,
                        modifier = cardModifier,
                    )
                }
                val preview: @Composable (Modifier) -> Unit = { cardModifier ->
                    PreviewCard(draft = draft, modifier = cardModifier)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = ContentGutter)
                        .padding(top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Crossing the breakpoint while the editor is open (freeform
                    // resize, unfold) swaps the two cards between stacked and
                    // side-by-side: crossfade instead of teleporting. The scroll
                    // state lives on this Column, so it survives the swap.
                    AnimatedContent(
                        targetState = wide,
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = {
                            fadeIn(
                                tween(Motion.PaneEnterDuration, easing = Motion.EaseOut),
                            ) togetherWith fadeOut(
                                tween(Motion.PaneExitDuration, easing = Motion.EaseOut),
                            )
                        },
                        label = "usageLayout",
                    ) { wideLayout ->
                        if (wideLayout) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                composition(Modifier.weight(1f))
                                preview(Modifier.weight(1f))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                composition(Modifier.fillMaxWidth())
                                preview(Modifier.fillMaxWidth())
                            }
                        }
                    }
                    CompositionNotes()
                }
            }

            UsageActions(
                canApply = draft != committed,
                onReset = onReset,
                onApply = onApply,
            )
        }
    }
}

/**
 * One horizontal inset for both edges.
 *
 * Landscape insets are almost never equal — a display cutout sits on one edge
 * and the navigation bar on the other — so applying the raw left/right
 * safe-drawing insets (or a bare `navigationBarsPadding()`, which only pads the
 * navigated edge) shifts the whole editor sideways and leaves the two margins
 * visibly different. Take the larger of the two instead, applied on both sides:
 * the content clears the widest system element and stays centred.
 *
 * Capped at [SymmetricInsetMaxFraction] of the available width so an extreme
 * inset can never eat the layout on a narrow window.
 */
@Composable
internal fun rememberSymmetricHorizontalInset(maxWidth: Dp): Dp {
    val padding = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val start = padding.calculateStartPadding(layoutDirection)
    val end = padding.calculateEndPadding(layoutDirection)
    // Key on the resolved edges, not just maxWidth/direction: insets can change
    // (system bars, cutout) while the window width stays the same.
    return remember(start, end, maxWidth) {
        symmetricHorizontalInset(start = start, end = end, maxWidth = maxWidth)
    }
}

/**
 * The pure rule behind [rememberSymmetricHorizontalInset]: one value, taken from
 * the larger edge, clamped to [SymmetricInsetMaxFraction] of the width.
 */
internal fun symmetricHorizontalInset(start: Dp, end: Dp, maxWidth: Dp): Dp =
    maxOf(start, end).coerceAtMost(maxWidth * SymmetricInsetMaxFraction)

/** Share of the width a symmetric horizontal inset may claim before being clamped. */
private const val SymmetricInsetMaxFraction = 0.12f

/**
 * Tonal header carrying the title, the description, and a Close action — the
 * same shape as the picker's details header so the editor reads as structured
 * content rather than a flat run of rows.
 */
@Composable
private fun UsageHeader(
    description: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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

/** The three shares. One card so a wide layout can place it beside the preview. */
@Composable
private fun CompositionCard(
    draft: UsageMix,
    onSliderChanged: (UsageMixEditor.Key, Int) -> Unit,
    onSliderFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(stringResource(R.string.composition_section), modifier) {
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
}

/** The stacked mix bar, its legend, and the running total. */
@Composable
private fun PreviewCard(draft: UsageMix, modifier: Modifier = Modifier) {
    val total = draft.cachePercent + draft.inputPercent + draft.outputPercent
    SectionCard(stringResource(R.string.preview_section), modifier) {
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
}

/** The two explanatory lines under the cards. */
@Composable
private fun CompositionNotes() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
    }
}

/**
 * Pinned Reset/Apply pair. It is deliberately outside the scrolling body: on a
 * short landscape window (or inside the height-capped dialog) the sliders may
 * scroll, but Apply must never end up below the fold.
 */
@Composable
private fun UsageActions(
    canApply: Boolean,
    onReset: () -> Unit,
    onApply: () -> Unit,
) {
    // Ease Apply between its disabled and enabled colours when the first drag
    // creates a pending change (and back if the draft returns to committed).
    // `enabled` stays immediate for interaction/semantics; only the colour eases.
    val baseColors = ButtonDefaults.filledTonalButtonColors()
    val containerColor by animateColorAsState(
        targetValue = if (canApply) baseColors.containerColor else baseColors.disabledContainerColor,
        animationSpec = Motion.out<Color>(Motion.FeedbackDuration),
        label = "applyContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (canApply) baseColors.contentColor else baseColors.disabledContentColor,
        animationSpec = Motion.out<Color>(Motion.FeedbackDuration),
        label = "applyContentColor",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentGutter, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(onClick = onReset) { Text(stringResource(R.string.reset)) }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onApply,
                enabled = canApply,
                // Both slots carry the animated colour so the disabled branch
                // eases too instead of snapping to the static disabled colour.
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = containerColor,
                    disabledContentColor = contentColor,
                ),
            ) { Text(stringResource(R.string.apply)) }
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
 * remainder track when the shares sum below 100%. Segments draw from
 * [rememberUsageMixColors] — cache in the accent, input in amber, output in the cool
 * chip tone — three hues far enough apart to keep their edges in a 12 dp bar.
 *
 * Zero shares are skipped entirely: `RowScope.weight` requires a weight
 * strictly greater than zero, so weighting a 0% share would throw on
 * recomposition. `fill = false` keeps the remaining segments proportional.
 */
@Composable
private fun MixBar(draft: UsageMix, total: Int) {
    val mixColors = rememberUsageMixColors()
    val shares = listOf(
        draft.cachePercent to mixColors.cache,
        draft.inputPercent to mixColors.input,
        draft.outputPercent to mixColors.output,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        shares.forEach { (share, color) ->
            if (share > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(weight = share.toFloat(), fill = false),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .background(color),
                    )
                }
            }
        }
        if (total < 100) {
            Spacer(
                Modifier
                    .fillMaxHeight()
                    .weight(weight = (100 - total).toFloat(), fill = false),
            )
        }
    }
}

/**
 * Three distinct legend dots — one per share — so each one stays visually
 * separate (accent / amber / cool), including under red-green colour vision
 * deficiency.
 *
 * Wraps instead of squeezing. The preview card shares the row with the
 * Composition card from [WIDE_LAYOUT_MIN_WIDTH] and is therefore only about
 * half the dialog wide; a plain `Row` measures its children left to right with
 * the *remaining* space, so the last item ("Output") was left with a few dp and
 * its text broke mid-word. FlowRow keeps every item on one line and drops whole
 * items to the next line when they do not fit — the same treatment the
 * calculator's own usage legend uses.
 */
@Composable
private fun MixLegend(cacheLabel: String, inputLabel: String, outputLabel: String) {
    val mixColors = rememberUsageMixColors()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(
            cacheLabel to mixColors.cache,
            inputLabel to mixColors.input,
            outputLabel to mixColors.output,
        ).forEach { (label, color) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Text(
                    label,
                    style = MonoLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    // One line per item: FlowRow moves an item that cannot fit
                    // the row to the next line rather than letting the text
                    // break internally. In an extremely narrow window even a
                    // single item cannot fit, and it then ellipsizes instead of
                    // breaking one glyph per line.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

// ---------------------------------------------------------------------------
// Previews: the three window shapes the editor is shown in — a phone sheet,
// the capped landscape dialog, and the unfolded tablet dialog where the
// Composition and Live preview cards sit side by side.
// ---------------------------------------------------------------------------

private val previewCommitted = UsageMix.DEFAULT
private val previewDraft = UsageMix(cachePercent = 55, inputPercent = 30, outputPercent = 15)

@Preview(name = "Editor — phone sheet", widthDp = 412, heightDp = 640, showBackground = true)
@Composable
private fun UsageCompositionPhonePreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.surface) { UsageCompositionContentPreview() }
    }
}

// The dialog's real max width on a short window: the body scrolls and the
// pinned Reset/Apply row has to stay reachable.
@Preview(name = "Editor — landscape dialog", widthDp = 640, heightDp = 400, showBackground = true)
@Composable
private fun UsageCompositionLandscapePreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.surface) { UsageCompositionContentPreview() }
    }
}

// At the dialog cap the content is wider than WIDE_LAYOUT_MIN_WIDTH, so the
// Composition and Live preview cards sit side by side.
@Preview(name = "Editor — tablet dialog", widthDp = 640, heightDp = 560, showBackground = true)
@Preview(
    name = "Editor — tablet dialog dark",
    widthDp = 640,
    heightDp = 560,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun UsageCompositionTabletPreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.surface) { UsageCompositionContentPreview() }
    }
}

@Composable
private fun UsageCompositionContentPreview() {
    UsageCompositionContent(
        committed = previewCommitted,
        draft = previewDraft,
        onSliderChanged = { _, _ -> },
        onSliderFinished = {},
        onReset = {},
        onApply = {},
        onDismiss = {},
    )
}

/** Horizontal gutter shared by the header, the scrolling body, and the actions. */
private val ContentGutter = 16.dp

/**
 * From this content width the Composition card and the Live preview card sit
 * side by side — the same threshold `ModelDetailsContent` uses, so the two
 * modal surfaces switch to two columns together.
 */
private val WIDE_LAYOUT_MIN_WIDTH = 600.dp

private val CardShape = RoundedCornerShape(16.dp)
