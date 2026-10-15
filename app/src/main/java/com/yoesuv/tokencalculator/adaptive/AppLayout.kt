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
 *   aligned to a fully occluding vertical hinge when one is present.
 * @param tableSplitDp for [AppLayoutMode.Tabletop]: y of the upper/lower panel
 *   split in dp (the hinge line).
 */
data class AppLayoutPlan(
    val mode: AppLayoutMode,
    val splitDp: Int = 0,
    val tableSplitDp: Int = 0,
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
                    return AppLayoutPlan(AppLayoutMode.Tabletop, tableSplitDp = upperDp)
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
            val split = hingeSplitDp ?: widthDp / 2
            if (split >= MIN_PANE_WIDTH_DP && widthDp - split >= MIN_PANE_WIDTH_DP) {
                return AppLayoutPlan(AppLayoutMode.TwoPane, splitDp = split)
            }
        }

        return AppLayoutPlan(AppLayoutMode.Stacked)
    }
}
