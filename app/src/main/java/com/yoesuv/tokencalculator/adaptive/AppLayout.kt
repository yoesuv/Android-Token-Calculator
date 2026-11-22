package com.yoesuv.tokencalculator.adaptive

/**
 * Macro layout chosen from window size and fold state (Part 00).
 *
 * - [Stacked]: single portrait column — balance/usage on top, comparison cards
 *   below, Add model near the bottom of the content.
 * - [TwoPane]: side-by-side — balance/usage controls on the left, comparison
 *   cards on the right (landscape and unfolded Medium/Expanded, even in portrait).
 * - [Tabletop]: half-opened horizontal hinge — comparison cards in the upper
 *   panel, interactive controls in the lower panel, nothing across the hinge.
 */
enum class AppLayoutMode { Stacked, TwoPane, Tabletop }

/**
 * Resolved layout plan.
 *
 * @param mode the macro layout.
 * @param splitDp for [AppLayoutMode.TwoPane]: x of the pane split in dp,
 *   aligned to a fully occluding vertical hinge when one is present, otherwise
 *   [AppLayoutResolver.controlsPaneWidthDp] of the window width.
 * @param detailsWidthDp for [AppLayoutMode.TwoPane]: width of the trailing
 *   details pane in dp, or 0 when no details pane is shown. Always leaves at
 *   least [AppLayoutResolver.MIN_PANE_WIDTH_DP] for the list.
 * @param tableSplitDp for [AppLayoutMode.Tabletop]: y of the hinge's top edge
 *   in dp; the upper panel ends here.
 * @param tableHingeHeightDp for [AppLayoutMode.Tabletop]: height of the physical
 *   hinge band in dp. The lower panel must start below this band, not on top
 *   of it.
 */
data class AppLayoutPlan(
    val mode: AppLayoutMode,
    val splitDp: Int = 0,
    val detailsWidthDp: Int = 0,
    val tableSplitDp: Int = 0,
    val tableHingeHeightDp: Int = 0,
)

/**
 * Pure layout resolution per Part 00 "Foldable devices".
 *
 * Rules:
 * - Half-opened horizontal hinge (tabletop): cards above, controls below,
 *   nothing across the hinge; fall back to [AppLayoutMode.Stacked] when either
 *   panel is shorter than [MIN_TABLETOP_PANEL_DP].
 * - Half-opened vertical hinge (book-style): no single usable region defined by
 *   Part 00 -> [AppLayoutMode.Stacked] fallback.
 * - Window width >= [TWO_PANE_MIN_WIDTH_DP] (Medium, per Part 00): [AppLayoutMode.TwoPane]
 *   with the split aligned to a separating, fully occluding vertical hinge;
 *   falls back to [AppLayoutMode.Stacked] when either pane would be narrower
 *   than [MIN_PANE_WIDTH_DP].
 * - The split is *not* always half: a height-Compact window (phone landscape)
 *   only has room for one comparison card column unless the controls pane is
 *   narrowed, so the controls pane gets [CONTROLS_PANE_FRACTION] of the width
 *   clamped to [MIN_PANE_WIDTH_DP]..[MAX_CONTROLS_PANE_WIDTH_DP] and the grid
 *   keeps the rest. Tall windows (portrait tablets, unfolded foldables) keep
 *   the wider, half-width controls pane they had before.
 * - Otherwise (folded cover, narrow phones): [AppLayoutMode.Stacked].
 *
 * A flat (unfolded) horizontal hinge is just a seam; panes may cross it, so no
 * special handling is applied.
 */
object AppLayoutResolver {
    /** Medium width start per Part 00 (600 dp). */
    const val TWO_PANE_MIN_WIDTH_DP = 600
    /** Minimum usable width per pane; below this the cards are not readable. */
    const val MIN_PANE_WIDTH_DP = 280
    /** Minimum usable height per tabletop panel. */
    const val MIN_TABLETOP_PANEL_DP = 240

    /**
     * Minimum width of a details pane (Part 08 landscape: "open model details
     * as a modal bottom sheet instead of forcing a cramped side pane"). Below
     * this the pane is dropped and the sheet is used instead.
     */
    const val MIN_DETAILS_WIDTH_DP = 300

    /**
     * Shortest details pane that is usable, in dp.
     *
     * A landscape phone is wide but short: at 914x411 dp the picker header
     * (search + strip + app bar) already takes ~200 dp, so a side pane would
     * be ~150 dp tall — enough for a name and nothing else. Part 08 says to use
     * a modal sheet rather than "forcing a cramped side pane", and the pane is
     * the same [ModelDetailsContent] the sheet shows, so the sheet is strictly
     * better whenever the content cannot fit. Width alone is not the test.
     */
    const val MIN_DETAILS_HEIGHT_DP = 420

    /** Share of the width the controls pane gets in a short (landscape) window. */
    const val CONTROLS_PANE_FRACTION = 0.36f

    /**
     * Controls-pane bounds in a short window: never narrower than a readable
     * balance field, never wider than a comfortable single-column form.
     */
    const val MAX_CONTROLS_PANE_WIDTH_DP = 360

    /**
     * Width of the controls (balance/usage) pane in a compact-height window.
     *
     * 411 dp landscape phone -> 300 dp controls + 111 dp grid: still one card
     * column, so [MIN_PANE_WIDTH_DP] wins over the fraction. 842 dp landscape
     * -> 303 dp controls + 539 dp grid, which fits the two-column comparison
     * grid the screen part asks for at half width; an unfolded 1280 dp window
     * -> 360 dp controls + 920 dp grid for three columns.
     */
    fun controlsPaneWidthDp(widthDp: Int): Int {
        val preferred = (widthDp * CONTROLS_PANE_FRACTION).toInt()
        return preferred.coerceIn(MIN_PANE_WIDTH_DP, MAX_CONTROLS_PANE_WIDTH_DP)
    }

    /**
     * Vertical space the picker header occupies above the panes, in dp.
     *
     * Only used to decide whether a details pane is tall enough to be worth
     * showing; it is an estimate, not a measurement, so it errs high. Short
     * windows use the compact header (single-row selection strip).
     */
    private fun headerEstimateDp(shortWindow: Boolean): Int = if (shortWindow) 200 else 260

    fun resolve(
        widthDp: Int,
        heightDp: Int,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        fold: FoldFeature?,
    ): AppLayoutPlan {
        if (density <= 0f) return AppLayoutPlan(AppLayoutMode.Stacked)

        val pxToDp: (Int) -> Int = { px -> (px / density).toInt() }

        if (fold != null && fold.isSeparating && fold.isHalfOpened) {
            if (fold.isHorizontal) {
                val upperDp = pxToDp(fold.bounds.top)
                val lowerDp = pxToDp(heightPx - fold.bounds.bottom)
                if (upperDp >= MIN_TABLETOP_PANEL_DP && lowerDp >= MIN_TABLETOP_PANEL_DP) {
                    // A half-opened hinge occludes its full bounds: content
                    // below the top edge is hidden until bounds.bottom.
                    val hingeHeightDp = pxToDp(fold.bounds.bottom - fold.bounds.top)
                    return AppLayoutPlan(
                        AppLayoutMode.Tabletop,
                        tableSplitDp = upperDp,
                        tableHingeHeightDp = hingeHeightDp,
                    )
                }
                return AppLayoutPlan(AppLayoutMode.Stacked)
            }
            // Half-opened book style: fall back to stacked and scroll.
            return AppLayoutPlan(AppLayoutMode.Stacked)
        }

        if (widthDp >= TWO_PANE_MIN_WIDTH_DP) {
            val hingeSplitDp = fold
                ?.takeIf { it.isSeparating && it.isVertical && it.isFullyOccluding }
                ?.let { pxToDp((it.bounds.left + it.bounds.right) / 2) }
            val shortWindow = WindowSizeClass.heightClass(heightDp) == HeightSizeClass.Compact
            // A fully occluding hinge owns the split: moving it elsewhere would
            // put content on top of the hinge. Only an unconstrained split may
            // be narrowed for a short window.
            val split = hingeSplitDp ?: if (shortWindow) controlsPaneWidthDp(widthDp) else widthDp / 2
            // A short window's narrowed split may still be unusable (very narrow
            // two-pane window); the half split is then the better of the two.
            val safeSplit = if (
                hingeSplitDp == null &&
                (split < MIN_PANE_WIDTH_DP || widthDp - split < MIN_PANE_WIDTH_DP)
            ) {
                widthDp / 2
            } else {
                split
            }
            if (safeSplit >= MIN_PANE_WIDTH_DP && widthDp - safeSplit >= MIN_PANE_WIDTH_DP) {
                // Details pane: the calculator's controls-pane width, because it
                // is the same kind of content (a short, dense form) and reusing
                // it keeps one pane rhythm across the app.
                //
                // The pane may only exist if the list keeps a readable width
                // beside it; when it cannot, the width is 0 and the screen falls
                // back to the details sheet (Part 08: "open model details as a
                // modal bottom sheet instead of forcing a cramped side pane").
                // Clamping to MIN_DETAILS_WIDTH_DP *before* this check would be
                // wrong: it would reserve the pane and then squeeze the list to
                // nothing at a 600 dp window.
                // The pane must be tall enough for the details content; the
                // picker header above it has already taken its share.
                val roomForDetails = widthDp - safeSplit - MIN_PANE_WIDTH_DP
                val paneHeightDp = heightDp - headerEstimateDp(shortWindow)
                val detailsWidthDp = if (
                    roomForDetails >= MIN_DETAILS_WIDTH_DP && paneHeightDp >= MIN_DETAILS_HEIGHT_DP
                ) {
                    // A fully occluding hinge owns the boundary: the details
                    // pane starts exactly at the hinge, so the list can never
                    // straddle it. Without a hinge the pane is the comfortable
                    // form width, clamped to keep the list readable.
                    if (hingeSplitDp != null) {
                        widthDp - safeSplit
                    } else {
                        controlsPaneWidthDp(widthDp).coerceIn(MIN_DETAILS_WIDTH_DP, roomForDetails)
                    }
                } else {
                    0
                }
                return AppLayoutPlan(
                    mode = AppLayoutMode.TwoPane,
                    splitDp = safeSplit,
                    detailsWidthDp = detailsWidthDp,
                )
            }
        }

        return AppLayoutPlan(AppLayoutMode.Stacked)
    }
}
