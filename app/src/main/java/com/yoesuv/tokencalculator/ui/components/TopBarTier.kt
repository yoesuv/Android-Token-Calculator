package com.yoesuv.tokencalculator.ui.components

import com.yoesuv.tokencalculator.adaptive.WidthSizeClass

/**
 * How much of the top bar's action set fits at the current width.
 *
 * The bar keeps the same four actions (currency, theme, About, and — only when
 * something has to collapse — an overflow) at every tier; what changes is how
 * much *label* each one spends and whether the currency switcher is a segmented
 * control or a single-select menu.
 *
 * - [Rich]: full labels ("DARK", "ABOUT") and a segmented currency control.
 *   Reserved for Medium+ widths — on a Compact-width phone the same widgets
 *   technically fit but leave no slack, so phones stop at [Labeled].
 * - [Labeled]: segmented currency control, icon-only theme/About buttons.
 * - [Compact]: currency becomes a single-select menu, icon-only theme/About.
 * - [Overflow]: only the currency menu fits next to the title; theme and About
 *   move into an overflow menu so nothing is ever clipped.
 */
enum class TopBarTier { Rich, Labeled, Compact, Overflow }

/**
 * Pure tier resolution for the calculator top bar.
 *
 * Budgets are **derived from the widgets' own geometry**, not hand-tuned
 * constants: each tier's cost is the sum of the parts [TopBarActions] actually
 * renders. That keeps the resolver from drifting away from the renderers — a
 * hand-tuned threshold silently over- or under-estimates as soon as padding or
 * a label changes.
 *
 * Text scales linearly with `fontScale` because it is measured in `sp`;
 * padding, borders and icon touch targets do not, so those stay fixed. This is
 * more faithful than scaling a whole budget by a damped factor.
 *
 * Kept free of Compose so it is unit-testable, mirroring [com.yoesuv.tokencalculator.adaptive.AppLayoutResolver].
 */
object TopBarTierResolver {

    // --- Widget geometry, in dp at fontScale 1.0 -------------------------
    // Each constant is split into the part that scales with font scale (text)
    // and the part that does not (padding, borders, icons).

    /** "IDR" in MonoLabel (10sp + 1sp tracking) ≈ 21 dp. */
    private const val CHIP_TEXT_DP = 21

    /** 10 dp padding each side + 2 dp border. */
    private const val CHIP_FIXED_DP = 22

    /** Spacing inside [CurrencySegments]. */
    private const val CHIP_GAP_DP = 4

    /** The selected code in the menu trigger, same type as a chip. */
    private const val MENU_TEXT_DP = 21

    /** 12 + 8 dp padding, 4 dp gap, 16 dp chevron, 2 dp border. */
    private const val MENU_FIXED_DP = 42

    /** Material minimum touch target; icon buttons never shrink below it. */
    private const val ICON_BUTTON_DP = 48

    /** [androidx.compose.foundation.layout.Arrangement.spacedBy] in the actions row. */
    private const val ACTION_GAP_DP = 4

    /** "DARK" / "LIGHT" in MonoLabel ≈ 34 dp. */
    private const val THEME_PILL_TEXT_DP = 34

    /** 10 + 10 dp padding, 14 dp icon, 4 dp gap, 2 dp border. */
    private const val THEME_PILL_FIXED_DP = 40

    /** "ABOUT" in MonoLabel ≈ 35 dp. */
    private const val ABOUT_PILL_TEXT_DP = 35

    /** 10 + 10 dp padding + 2 dp border. */
    private const val ABOUT_PILL_FIXED_DP = 22

    /** Extra spacer the Rich tier inserts between currency and theme. */
    private const val RICH_SPACER_DP = 8

    /** Spacer the Labeled tier inserts between currency and theme. */
    private const val LABELED_SPACER_DP = 4

    /** Guards against a zero/negative font scale reaching the math. */
    private fun scale(fontScale: Float): Float = if (fontScale <= 0f) 1f else fontScale

    /** One currency chip. */
    fun chipWidth(fontScale: Float): Int =
        (CHIP_TEXT_DP * scale(fontScale)).toInt() + CHIP_FIXED_DP

    /** The segmented control: N chips with [CHIP_GAP_DP] between them. */
    fun segmentedBudget(currencyCount: Int, fontScale: Float): Int {
        val count = if (currencyCount <= 0) 1 else currencyCount
        return count * chipWidth(fontScale) + (count - 1) * CHIP_GAP_DP
    }

    /** The compact single-select trigger: selected code + chevron. */
    fun currencyMenuBudget(fontScale: Float): Int =
        (MENU_TEXT_DP * scale(fontScale)).toInt() + MENU_FIXED_DP

    /** Rich: segmented currency + 8 dp spacer + theme pill + About pill. */
    fun richBudget(currencyCount: Int, fontScale: Float): Int {
        val f = scale(fontScale)
        val theme = (THEME_PILL_TEXT_DP * f).toInt() + THEME_PILL_FIXED_DP
        val about = (ABOUT_PILL_TEXT_DP * f).toInt() + ABOUT_PILL_FIXED_DP
        // three inter-widget gaps (after currency, after the spacer, after theme)
        return segmentedBudget(currencyCount, f) + RICH_SPACER_DP + theme + about +
            3 * ACTION_GAP_DP
    }

    /** Labeled: segmented currency + 4 dp spacer + theme icon + About icon. */
    fun labeledBudget(currencyCount: Int, fontScale: Float): Int =
        segmentedBudget(currencyCount, fontScale) + LABELED_SPACER_DP +
            2 * ICON_BUTTON_DP + 3 * ACTION_GAP_DP

    /** Compact: currency menu + theme icon + About icon. */
    fun compactBudget(fontScale: Float): Int =
        currencyMenuBudget(fontScale) + 2 * ICON_BUTTON_DP + 2 * ACTION_GAP_DP

    /** Overflow: currency menu + a single overflow button. */
    fun overflowBudget(fontScale: Float): Int =
        currencyMenuBudget(fontScale) + ICON_BUTTON_DP + ACTION_GAP_DP

    /** True when [currencyCount] entries fit a segmented control at [availableDp]. */
    fun fitsSegmented(availableDp: Int, fontScale: Float, currencyCount: Int): Boolean =
        availableDp >= segmentedBudget(currencyCount, fontScale)

    /**
     * @param availableDp width left for the action cluster after the title's
     *   measured width and the bar's own horizontal insets.
     * @param fontScale current `LocalDensity.fontScale`.
     * @param currencyCount number of entries in `CURRENCIES`; a segmented
     *   control is only offered when all of them fit side by side.
     * @param widthSizeClass window width class. [TopBarTier.Rich] is only
     *   offered at Medium+ widths: on a Compact-width phone the labelled pills
     *   fit with ~0 dp slack, which clips on slightly wider fonts. Phones cap
     *   at [TopBarTier.Labeled] instead.
     */
    fun resolve(
        availableDp: Int,
        fontScale: Float,
        currencyCount: Int,
        widthSizeClass: WidthSizeClass = WidthSizeClass.Medium,
    ): TopBarTier {
        if (availableDp <= 0) return TopBarTier.Overflow

        val richAllowed = widthSizeClass != WidthSizeClass.Compact

        return when {
            richAllowed && availableDp >= richBudget(currencyCount, fontScale) -> TopBarTier.Rich
            availableDp >= labeledBudget(currencyCount, fontScale) -> TopBarTier.Labeled
            availableDp >= compactBudget(fontScale) -> TopBarTier.Compact
            else -> TopBarTier.Overflow
        }
    }

    /**
     * True when the compact 56 dp bar should be used instead of 64 dp. Part 00
     * asks landscape/short windows to reduce vertical chrome.
     */
    fun useCompactHeight(heightSizeClassCompact: Boolean): Boolean = heightSizeClassCompact
}
