package com.yoesuv.tokencalculator.ui.components

/**
 * How much of the top bar's action set fits at the current width.
 *
 * The calculator bar keeps exactly one shape at every width, size class and
 * posture: the currency switcher next to a vertical three-dot menu. Theme and
 * About live inside that menu at all times, so the bar never spends width on
 * labelled pills and never presents two different sets of controls depending
 * on the device. What can still change is whether the currency trigger itself
 * fits beside the title.
 *
 * - [Standard]: currency menu trigger + overflow button. The normal case on
 *   every phone, tablet, landscape window and foldable.
 * - [Collapsed]: overflow button only; the currency rows join the same menu.
 *   A guard, not a common tier: a fully occluding hinge can leave a sliver of
 *   segment width, a narrow multi-window can shrink the bar, and a very large
 *   font scale inflates the trigger's label.
 */
enum class TopBarTier { Standard, Collapsed }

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

    /** The selected three-letter code in the menu trigger, in MonoLabel. */
    private const val MENU_TEXT_DP = 21

    /** 12 + 8 dp padding, 4 dp gap, 16 dp chevron, 2 dp border. */
    private const val MENU_FIXED_DP = 42

    /** Material minimum touch target; the overflow button never shrinks below it. */
    private const val ICON_BUTTON_DP = 48

    /** [androidx.compose.foundation.layout.Arrangement.spacedBy] in the actions row. */
    private const val ACTION_GAP_DP = 4

    /** Guards against a zero/negative font scale reaching the math. */
    private fun scale(fontScale: Float): Float = if (fontScale <= 0f) 1f else fontScale

    /** The single-select currency trigger: selected code + chevron. */
    fun currencyMenuBudget(fontScale: Float): Int =
        (MENU_TEXT_DP * scale(fontScale)).toInt() + MENU_FIXED_DP

    /** Standard: currency menu + overflow button. */
    fun standardBudget(fontScale: Float): Int =
        currencyMenuBudget(fontScale) + ACTION_GAP_DP + ICON_BUTTON_DP

    /** Collapsed: a lone overflow button. */
    fun collapsedBudget(fontScale: Float): Int = ICON_BUTTON_DP

    /**
     * @param availableDp width left for the action cluster after the title's
     *   measured width and the bar's own horizontal insets.
     * @param fontScale current `LocalDensity.fontScale`.
     */
    fun resolve(availableDp: Int, fontScale: Float): TopBarTier {
        if (availableDp <= 0) return TopBarTier.Collapsed
        return if (availableDp >= standardBudget(fontScale)) {
            TopBarTier.Standard
        } else {
            TopBarTier.Collapsed
        }
    }

    /**
     * True when the compact 56 dp bar should be used instead of 64 dp. Part 00
     * asks landscape/short windows to reduce vertical chrome.
     */
    fun useCompactHeight(heightSizeClassCompact: Boolean): Boolean = heightSizeClassCompact
}
