package com.yoesuv.tokencalculator.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Top-bar tier rules.
 *
 * The calculator bar shows one shape everywhere — currency trigger + three-dot
 * menu — so the resolver only has to answer "does the trigger still fit?".
 * Budgets are derived from widget geometry, so these tests pin the *derived*
 * numbers rather than duplicating magic constants: if the trigger's padding or
 * the overflow button's touch target changes, the expectations below must move
 * with it.
 */
class TopBarTierResolverTest {

    // fontScale 1.0 geometry: menu trigger 63, standard 115, collapsed 48.

    @Test
    fun `geometry matches the rendered widgets at default font scale`() {
        assertEquals(63, TopBarTierResolver.currencyMenuBudget(1f))
        assertEquals(115, TopBarTierResolver.standardBudget(1f))
        assertEquals(48, TopBarTierResolver.collapsedBudget(1f))
    }

    @Test
    fun `the standard tier is chosen exactly at its own budget`() {
        assertEquals(
            TopBarTier.Standard,
            TopBarTierResolver.resolve(availableDp = 115, fontScale = 1f),
        )
        assertEquals(
            TopBarTier.Collapsed,
            TopBarTierResolver.resolve(availableDp = 114, fontScale = 1f),
        )
    }

    @Test
    fun `a 360 dp portrait phone has room for the standard bar`() {
        // 360 dp - 32 dp bar padding - 176 dp "Token Calculator" - 8 dp gap
        // leaves 144 dp, which clears the 115 dp budget with 29 dp to spare.
        // The old four-widget cluster needed 190 dp here and did not fit.
        assertEquals(
            TopBarTier.Standard,
            TopBarTierResolver.resolve(availableDp = 360 - 32 - 176 - 8, fontScale = 1f),
        )
    }

    @Test
    fun `a large phone keeps the standard bar`() {
        // 428 dp - 32 - 176 - 8 = 212 dp.
        assertEquals(
            TopBarTier.Standard,
            TopBarTierResolver.resolve(availableDp = 428 - 32 - 176 - 8, fontScale = 1f),
        )
    }

    @Test
    fun `a 320 dp phone folds the currency into the menu`() {
        // 320 - 32 - 176 - 8 = 104 dp. Below the 115 dp budget, so the currency
        // entries fold into the same three-dot menu rather than clipping.
        assertEquals(
            TopBarTier.Collapsed,
            TopBarTierResolver.resolve(availableDp = 320 - 32 - 176 - 8, fontScale = 1f),
        )
    }

    @Test
    fun `a large font scale drops to collapsed on a narrow phone`() {
        // The title grows with the font scale too, so a 360 dp phone at 2x has
        // no room left at all: 360 - 32 - 352 - 8 = -32, clamped to 0.
        assertEquals(
            TopBarTier.Collapsed,
            TopBarTierResolver.resolve(availableDp = 0, fontScale = 2f),
        )
        // The trigger text also doubles: 42 dp of padding + 42 dp of glyphs,
        // so 115 dp no longer pays for trigger + overflow.
        assertEquals(
            TopBarTier.Collapsed,
            TopBarTierResolver.resolve(availableDp = 115, fontScale = 2f),
        )
        assertEquals(
            TopBarTier.Standard,
            TopBarTierResolver.resolve(
                availableDp = TopBarTierResolver.standardBudget(2f),
                fontScale = 2f,
            ),
        )
    }

    @Test
    fun `zero and negative widths never ask for the standard bar`() {
        assertEquals(TopBarTier.Collapsed, TopBarTierResolver.resolve(availableDp = 0, fontScale = 1f))
        assertEquals(TopBarTier.Collapsed, TopBarTierResolver.resolve(availableDp = -40, fontScale = 1f))
    }

    @Test
    fun `a hinge-slimmed action segment collapses instead of clipping`() {
        // TopBarHinge only hands the actions segment a slice of the bar when a
        // fully occluding vertical fold splits it; anything under the trigger's
        // own width must fall back rather than draw a cut-off control.
        assertEquals(
            TopBarTier.Collapsed,
            TopBarTierResolver.resolve(availableDp = 60, fontScale = 1f),
        )
    }

    @Test
    fun `text scales with font scale but fixed padding does not`() {
        // The trigger grows by its text part only: 21 dp of glyphs, 42 dp of
        // padding, chevron and border.
        assertEquals(63, TopBarTierResolver.currencyMenuBudget(1f))
        assertEquals(63 + 6, TopBarTierResolver.currencyMenuBudget(1.3f))
        assertEquals(63 + 21, TopBarTierResolver.currencyMenuBudget(2f))
    }

    @Test
    fun `the overflow button keeps a 48 dp touch target regardless of font scale`() {
        assertEquals(48, TopBarTierResolver.collapsedBudget(1f))
        assertEquals(48, TopBarTierResolver.collapsedBudget(2f))
        // Standard differs from Collapsed by exactly the trigger plus a gap.
        assertEquals(
            TopBarTierResolver.currencyMenuBudget(1f) + 4,
            TopBarTierResolver.standardBudget(1f) - TopBarTierResolver.collapsedBudget(1f),
        )
    }

    @Test
    fun `a degenerate font scale never divides or zeroes the budget`() {
        assertEquals(
            TopBarTierResolver.currencyMenuBudget(1f),
            TopBarTierResolver.currencyMenuBudget(0f),
        )
        assertEquals(
            TopBarTierResolver.currencyMenuBudget(1f),
            TopBarTierResolver.currencyMenuBudget(-1f),
        )
    }

    @Test
    fun `compact height is chosen for landscape and short windows`() {
        assertTrue(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = true))
        assertFalse(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = false))
    }
}
