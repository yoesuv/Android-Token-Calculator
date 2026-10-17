package com.yoesuv.tokencalculator.ui.components

/**
 * How much of the top bar's action set fits at the current width.
 *
 * The bar keeps the same four actions (currency, theme, About, and — only when
 * something has to collapse — an overflow) at every tier; what changes is how
 * much *label* each one spends and whether the currency switcher is a segmented
 * control or a single-select menu.
 *
 * - [Rich]: full labels ("DARK", "ABOUT") and a segmented currency control.
 *   This is the wide/unfolded presentation.
 * - [Labeled]: segmented currency control, icon-only theme/About buttons.
 * - [Compact]: currency becomes a single-select menu, icon-only theme/About.
 * - [Overflow]: only the currency menu fits next to the title; theme and About
 *   move into an overflow menu so nothing is ever clipped.
 */
enum class TopBarTier { Rich, Labeled, Compact, Overflow }

/**
 * Pure tier resolution for the calculator top bar.
 *
 * Thresholds are **dp budgets**, not device classes: the bar measures the width
 * it actually has (already reduced by insets, display cutout, and the title) and
 * asks for the richest tier that fits. Text does not scale linearly with
 * `fontScale`, so every budget is multiplied by a damped factor — labels grow,
 * but padding and the fixed-size icons do not.
 *
 * Kept free of Compose so it is unit-testable, mirroring [com.yoesuv.tokencalculator.adaptive.AppLayoutResolver].
 */
object TopBarTierResolver {

    /** Below this the title itself starts losing characters. */
    const val MIN_TITLE_DP = 132

    /** Rich: segmented currency + labelled pills. */
    const val RICH_MIN_ACTIONS_DP = 300

    /** Labeled: segmented currency + icon buttons. */
    const val LABELED_MIN_ACTIONS_DP = 220

    /** Compact: currency menu + icon buttons. */
    const val COMPACT_MIN_ACTIONS_DP = 168

    /** Overflow: currency menu + overflow button only. */
    const val OVERFLOW_MIN_ACTIONS_DP = 116

    /**
     * Text does not scale 1:1 with `fontScale`: icon buttons keep their 48 dp
     * touch target and only the label grows. Damping keeps tier decisions from
     * over-reacting at accessibility font sizes.
     */
    fun scaledBudget(baseDp: Int, fontScale: Float): Int =
        (baseDp * dampedScale(fontScale)).toInt()

    /** 1.0 at fontScale 1, ~1.3 at 2.0, ~1.6 at 3.0. */
    fun dampedScale(fontScale: Float): Float {
        val fs = if (fontScale <= 0f) 1f else fontScale
        return 1f + (fs - 1f) * 0.3f
    }

    /**
     * @param availableDp width left for the action cluster after the title's
     *   reserved [MIN_TITLE_DP] and the bar's own horizontal insets.
     * @param fontScale current `LocalDensity.fontScale`.
     * @param currencyCount number of entries in `CURRENCIES`; a segmented
     *   control is only offered when all of them fit side by side.
     */
    fun resolve(
        availableDp: Int,
        fontScale: Float,
        currencyCount: Int,
    ): TopBarTier {
        if (availableDp <= 0) return TopBarTier.Overflow

        // Both Rich and Labeled render the segmented currency control, so the
        // segmented budget is a floor for each of them — never offer a tier
        // whose currency control would not fit.
        val segmented = segmentedBudget(currencyCount, fontScale)
        val richNeeded = maxOf(scaledBudget(RICH_MIN_ACTIONS_DP, fontScale), segmented)
        val labeledNeeded = maxOf(scaledBudget(LABELED_MIN_ACTIONS_DP, fontScale), segmented)

        return when {
            availableDp >= richNeeded -> TopBarTier.Rich
            availableDp >= labeledNeeded -> TopBarTier.Labeled
            availableDp >= scaledBudget(COMPACT_MIN_ACTIONS_DP, fontScale) -> TopBarTier.Compact
            else -> TopBarTier.Overflow
        }
    }

    /**
     * Width of a segmented currency control: one 14 dp inset plus a ~52 dp chip
     * per currency, scaled by the damped font factor.
     */
    fun segmentedBudget(currencyCount: Int, fontScale: Float): Int {
        val count = if (currencyCount <= 0) 1 else currencyCount
        return ((14 + count * 52) * dampedScale(fontScale)).toInt()
    }

    /** True when [currencyCount] entries fit a segmented control at [availableDp]. */
    fun fitsSegmented(availableDp: Int, fontScale: Float, currencyCount: Int): Boolean =
        availableDp >= segmentedBudget(currencyCount, fontScale)

    /**
     * True when the compact 56 dp bar should be used instead of 64 dp. Part 00
     * asks landscape/short windows to reduce vertical chrome.
     */
    fun useCompactHeight(heightSizeClassCompact: Boolean): Boolean = heightSizeClassCompact
}
