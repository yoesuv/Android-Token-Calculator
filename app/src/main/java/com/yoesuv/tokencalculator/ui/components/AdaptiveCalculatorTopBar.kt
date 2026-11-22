package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.HeightSizeClass
import com.yoesuv.tokencalculator.domain.CURRENCIES
import com.yoesuv.tokencalculator.ui.theme.barDivider
import kotlin.math.ceil

/** Horizontal padding the bar applies around its content. */
private val BarHorizontalPadding = 16.dp

/** Gap between the title and the action cluster. */
private val TitleActionGap = 8.dp

/** Standard bar height, and the reduced height for landscape / short windows. */
private val BarHeightRegular = 64.dp
private val BarHeightCompact = 56.dp

/** Gap between action widgets. */
private val ActionGap = 4.dp

/**
 * Adaptive calculator top bar.
 *
 * One shape at every width, size class and posture: the product name on the
 * start edge and a two-widget action cluster on the end edge — the currency
 * switcher and a vertical three-dot menu holding theme and About. The cluster
 * is the same on a 360 dp portrait phone, a 840 dp tablet and a phone in
 * landscape, so the bar never crowds the title on portrait and users do not
 * have to relearn where the actions live when the window changes size.
 *
 * Width still matters, but only as a safety valve: if the currency trigger will
 * not fit beside the title at all (see [TopBarTier] — a fully occluding hinge
 * leaving a sliver, a very narrow multi-window, or an extreme font scale), its
 * entries move into the same three-dot menu rather than being clipped.
 *
 * Fold-aware: a fully occluding vertical hinge splits the row into a title
 * segment and an actions segment with an empty band over the hinge, so no
 * focusable control ever sits on a hinge (Part 00).
 *
 * Pure chrome: reads currency + theme, reports intent. Never touches calculator
 * state, so the ViewModel / UI-state contract is unchanged.
 */
@Composable
fun AdaptiveCalculatorTopBar(
    windowInfo: AppWindowInfo,
    currencyCode: String,
    onCurrencyChanged: (String) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val fontScale = density.fontScale
    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()

    // Same string as the launcher, splash and About surface, so the product
    // name lives in exactly one resource (and follows translations).
    val titleText = stringResource(R.string.app_name)
    val titleStyle = MaterialTheme.typography.titleLarge

    // Reserve the title's *measured* width instead of a guessed constant: the
    // tier decision must react to the actual string, type style, font scale and
    // locale. "Token Calculator" is 176 dp at titleLarge but "Calculator" is
    // 109 dp — a fixed reserve is wrong for one of them. Round the reserve up:
    // flooring it would hand the actions up to ~1 dp more than is really left
    // and ellipsize the title at a tier boundary.
    val titleWidthDp = remember(titleText, titleStyle, density) {
        with(density) {
            textMeasurer
                .measure(text = titleText, style = titleStyle, maxLines = 1)
                .size.width
                .toDp()
                .value
                .let { ceil(it).toInt() }
        }
    }

    // Part 00: landscape / short windows reduce vertical chrome.
    val barHeight = if (
        TopBarTierResolver.useCompactHeight(
            heightSizeClassCompact = windowInfo.sizeClass.heightSizeClass == HeightSizeClass.Compact,
        )
    ) {
        BarHeightCompact
    } else {
        BarHeightRegular
    }

    val safeInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
    )
    // Hinge bounds are absolute left-based window pixels; the bar's content
    // box starts after the left inset and its own padding, so rebase onto that.
    val contentLeftInsetDp = with(density) {
        safeInsets.getLeft(this, layoutDirection).toDp().value.toInt() +
            BarHorizontalPadding.value.toInt()
    }

    // In light the bar separates from the canvas on its own (white vs #F7F6F2
    // plus the section shadow). In dark the two are ~1.07:1, so the chrome edge
    // disappeared entirely — a hairline restores the boundary without adding a
    // lighter plane that would compete with the cards.
    val barDivider = colors.barDivider

    Surface(color = colors.surface, modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(safeInsets)
                // Drawn over the content, not behind it: `Surface` appends its
                // own background to the modifier chain, so a `drawBehind` here
                // would be painted first and covered.
                .drawWithContent {
                    drawContent()
                    if (barDivider.alpha > 0f) {
                        val stroke = 1.dp.toPx()
                        drawLine(
                            color = barDivider,
                            start = Offset(0f, size.height - stroke / 2f),
                            end = Offset(size.width, size.height - stroke / 2f),
                            strokeWidth = stroke,
                        )
                    }
                },
        ) {
            // Measure the real width instead of trusting the size class: cutouts,
            // insets and multi-window shrink it below what the class implies.
            val contentWidthDp = (maxWidth - BarHorizontalPadding * 2).value.toInt().coerceAtLeast(0)
            val hinge = remember(
                contentWidthDp,
                windowInfo.fold,
                windowInfo.density,
                contentLeftInsetDp,
                layoutDirection,
            ) {
                TopBarHinge.gap(
                    fold = windowInfo.fold,
                    density = windowInfo.density,
                    contentWidthDp = contentWidthDp,
                    contentLeftInsetDp = contentLeftInsetDp,
                )?.let { raw ->
                    if (layoutDirection == LayoutDirection.Ltr) raw else raw.mirrored(contentWidthDp)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = BarHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val title: @Composable () -> Unit = {
                    Text(
                        text = titleText,
                        style = titleStyle,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hinge != null) {
                    // Weights are proportional to each segment's real dp width and
                    // the hinge is a fixed spacer, so start + hinge + right ==
                    // contentWidthDp exactly: each segment lands on its real width.
                    // In RTL the visual order is actions (left) | hinge | title
                    // (right), so the segment weights swap along with the content.
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val startSegmentDp = hinge.startDp
                    val endSegmentDp = (contentWidthDp - hinge.endDp).coerceAtLeast(0)
                    val leadingWeight = (if (isRtl) endSegmentDp else startSegmentDp)
                        .toFloat().coerceAtLeast(1f)
                    val trailingWeight = (if (isRtl) startSegmentDp else endSegmentDp)
                        .toFloat().coerceAtLeast(1f)
                    val titleBox: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.weight(leadingWeight),
                            contentAlignment = Alignment.CenterStart,
                        ) { title() }
                    }
                    val actionsRow: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier.weight(trailingWeight),
                            horizontalArrangement = Arrangement.spacedBy(ActionGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(Modifier.weight(1f))
                            BarActions(
                                fontScale = fontScale,
                                availableDp = endSegmentDp,
                                currencyCode = currencyCode,
                                onCurrencyChanged = onCurrencyChanged,
                                darkTheme = darkTheme,
                                onToggleTheme = onToggleTheme,
                                onOpenAbout = onOpenAbout,
                            )
                        }
                    }
                    if (isRtl) {
                        actionsRow()
                        Spacer(Modifier.width(hinge.widthDp.dp))
                        titleBox()
                    } else {
                        titleBox()
                        Spacer(Modifier.width(hinge.widthDp.dp))
                        actionsRow()
                    }
                } else {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) { title() }
                    BarActions(
                        fontScale = fontScale,
                        availableDp = (
                            contentWidthDp - titleWidthDp -
                                TitleActionGap.value.toInt()
                            ).coerceAtLeast(0),
                        currencyCode = currencyCode,
                        onCurrencyChanged = onCurrencyChanged,
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }
        }
    }
}

/**
 * The action cluster for one tier. Rendered inside the bar's action slot; it
 * never wraps and never clips — the tier guarantees the width.
 */
@Composable
private fun BarActions(
    fontScale: Float,
    availableDp: Int,
    currencyCode: String,
    onCurrencyChanged: (String) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val tier = TopBarTierResolver.resolve(
        availableDp = availableDp,
        fontScale = fontScale,
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(ActionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (tier) {
            // Currency trigger + three-dot menu. Theme and About are menu rows
            // at every width (see TopBarTier), so this tier is the whole bar on
            // portrait phones as well as tablets and landscape windows.
            TopBarTier.Standard -> {
                CurrencyMenu(
                    selectedCode = currencyCode,
                    onCurrencyChanged = onCurrencyChanged,
                )
                TopBarOverflowMenu(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenAbout = onOpenAbout,
                )
            }

            // Safety valve only: the trigger itself does not fit, so its entries
            // join the same popup instead of the bar clipping it away.
            TopBarTier.Collapsed -> {
                TopBarOverflowMenu(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenAbout = onOpenAbout,
                    currencyCode = currencyCode,
                    onCurrencyChanged = onCurrencyChanged,
                )
            }
        }
    }
}
