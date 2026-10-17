package com.yoesuv.tokencalculator.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.yoesuv.tokencalculator.adaptive.WidthSizeClass

/**
 * Top-bar tier rules (Alternative A).
 *
 * Budgets are derived from widget geometry, so these tests pin the *derived*
 * numbers rather than duplicating magic constants: if a chip's padding or the
 * icon touch target changes, the expectations below must move with it.
 */
class TopBarTierResolverTest {

    private val two = 2

    // fontScale 1.0 geometry: chip 43, segmented(2) 90, menu 63,
    // rich 241, labeled 202, compact 167, overflow 115.

    @Test
    fun `geometry matches the rendered widgets at default font scale`() {
        assertEquals(43, TopBarTierResolver.chipWidth(1f))
        assertEquals(90, TopBarTierResolver.segmentedBudget(two, 1f))
        assertEquals(63, TopBarTierResolver.currencyMenuBudget(1f))
        assertEquals(241, TopBarTierResolver.richBudget(two, 1f))
        assertEquals(202, TopBarTierResolver.labeledBudget(two, 1f))
        assertEquals(167, TopBarTierResolver.compactBudget(1f))
        assertEquals(115, TopBarTierResolver.overflowBudget(1f))
    }

    @Test
    fun `each tier is chosen exactly at its own budget`() {
        assertEquals(
            TopBarTier.Rich,
            TopBarTierResolver.resolve(availableDp = 241, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(availableDp = 240, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Compact,
            TopBarTierResolver.resolve(availableDp = 167, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(availableDp = 166, fontScale = 1f, currencyCount = two),
        )
    }

    @Test
    fun `compact width phones never get the rich labelled pills`() {
        // A 411 dp phone leaves 247 dp for actions, which technically clears the
        // 241 dp Rich budget — but with ~6 dp slack the pills clip on slightly
        // wider fonts, and DARK/ABOUT on a phone is the clutter we set out to
        // remove. Compact width caps at Labeled.
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(
                availableDp = 247,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Compact,
            ),
        )
        // The same width on a Medium window is allowed to go Rich.
        assertEquals(
            TopBarTier.Rich,
            TopBarTierResolver.resolve(
                availableDp = 247,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Medium,
            ),
        )
    }

    @Test
    fun `compact width still reaches labeled when the chips fit`() {
        // Capping Rich must not demote phones further: 220 dp on a phone is
        // Labeled, not Compact.
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(
                availableDp = 220,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Compact,
            ),
        )
    }

    @Test
    fun `compact width can still reach overflow when very narrow`() {
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(
                availableDp = 120,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Compact,
            ),
        )
    }

    @Test
    fun `medium window drops labels before actions`() {
        // 220 dp: too narrow for the labelled pills (241 dp) but the segmented
        // control plus icon buttons still fit, so all four actions stay.
        val tier = TopBarTierResolver.resolve(availableDp = 220, fontScale = 1f, currencyCount = two)
        assertEquals(TopBarTier.Labeled, tier)
    }

    @Test
    fun `narrow window switches the segmented control to a menu`() {
        val tier = TopBarTierResolver.resolve(availableDp = 180, fontScale = 1f, currencyCount = two)
        assertEquals(TopBarTier.Compact, tier)
    }

    @Test
    fun `very narrow window collapses theme and about into overflow`() {
        val tier = TopBarTierResolver.resolve(availableDp = 100, fontScale = 1f, currencyCount = two)
        assertEquals(TopBarTier.Overflow, tier)
    }

    @Test
    fun `zero and negative widths never ask for a rich bar`() {
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(availableDp = 0, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(availableDp = -40, fontScale = 1f, currencyCount = two),
        )
    }

    @Test
    fun `a growing currency list pushes the segmented control out`() {
        // The segmented control costs 43 dp per chip plus 4 dp gaps: 2 chips =
        // 90 dp, 5 chips = 231 dp. At 220 dp two currencies still fit the icon
        // tier, five do not and the menu takes over.
        assertTrue(TopBarTierResolver.fitsSegmented(220, 1f, currencyCount = two))
        assertFalse(TopBarTierResolver.fitsSegmented(220, 1f, currencyCount = 5))

        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(availableDp = 220, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Compact,
            TopBarTierResolver.resolve(availableDp = 220, fontScale = 1f, currencyCount = 5),
        )
    }

    @Test
    fun `text scales with font scale but fixed padding does not`() {
        // A chip grows by the text part only: 21 dp of glyphs, 22 dp of padding.
        assertEquals(43, TopBarTierResolver.chipWidth(1f))
        assertEquals(43 + 6, TopBarTierResolver.chipWidth(1.3f))
        assertEquals(43 + 21, TopBarTierResolver.chipWidth(2f))
    }

    @Test
    fun `large font pushes a wide phone down a tier`() {
        // 241 dp is exactly Rich at fontScale 1.0. At fontScale 2.0 Rich costs
        // 352 dp and Labeled costs 244 dp, so the same width drops two tiers to
        // Compact; at 250 dp it stops at Labeled.
        assertEquals(
            TopBarTier.Rich,
            TopBarTierResolver.resolve(availableDp = 241, fontScale = 1f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Compact,
            TopBarTierResolver.resolve(availableDp = 241, fontScale = 2f, currencyCount = two),
        )
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(availableDp = 250, fontScale = 2f, currencyCount = two),
        )
    }

    @Test
    fun `icon buttons keep a 48 dp touch target regardless of font scale`() {
        // Compact differs from Overflow by exactly one icon button plus a gap.
        assertEquals(48 + 4, TopBarTierResolver.compactBudget(1f) - TopBarTierResolver.overflowBudget(1f))
        assertEquals(48 + 4, TopBarTierResolver.compactBudget(2f) - TopBarTierResolver.overflowBudget(2f))
    }

    @Test
    fun `a degenerate font scale never divides or zeroes the budget`() {
        assertEquals(
            TopBarTierResolver.chipWidth(1f),
            TopBarTierResolver.chipWidth(0f),
        )
        assertEquals(
            TopBarTierResolver.chipWidth(1f),
            TopBarTierResolver.chipWidth(-1f),
        )
    }

    @Test
    fun `compact height is chosen for landscape and short windows`() {
        assertTrue(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = true))
        assertFalse(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = false))
    }

    /**
     * The bar subtracts the title's *measured* width from the window, so a longer
     * product name costs action space. These are the real consequences of
     * "Token Calculator" (176 dp at titleLarge) on a 360 dp phone: 32 dp padding
     * + 176 dp title + 8 dp gap leaves 144 dp, which is below the 167 dp Compact
     * budget, so the bar falls to Overflow.
     */
    @Test
    fun `long title on a 360 dp phone falls back to overflow`() {
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(
                availableDp = 360 - 32 - 176 - 8,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Compact,
            ),
        )
    }

    @Test
    fun `long title still reaches labeled on a large phone`() {
        // 428 dp - 32 - 176 - 8 = 212 dp, which clears the 202 dp Labeled budget.
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(
                availableDp = 428 - 32 - 176 - 8,
                fontScale = 1f,
                currencyCount = two,
                widthSizeClass = WidthSizeClass.Compact,
            ),
        )
    }
}
