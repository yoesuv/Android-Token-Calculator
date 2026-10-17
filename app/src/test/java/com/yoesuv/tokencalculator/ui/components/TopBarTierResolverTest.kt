package com.yoesuv.tokencalculator.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Top-bar tier rules (Alternative A). Budgets are dp, resolved against the width
 * the action cluster really has at fontScale 1.0 unless a test says otherwise.
 */
class TopBarTierResolverTest {

    @Test
    fun `wide window keeps the rich labelled layout`() {
        val tier = TopBarTierResolver.resolve(availableDp = 420, fontScale = 1f, currencyCount = 2)
        assertEquals(TopBarTier.Rich, tier)
    }

    @Test
    fun `medium window drops labels before actions`() {
        // 240 dp: too narrow for the labelled pills (300 dp) but the segmented
        // control plus icon buttons still fit, so all four actions stay.
        val tier = TopBarTierResolver.resolve(availableDp = 240, fontScale = 1f, currencyCount = 2)
        assertEquals(TopBarTier.Labeled, tier)
    }

    @Test
    fun `narrow window switches the segmented control to a menu`() {
        val tier = TopBarTierResolver.resolve(availableDp = 180, fontScale = 1f, currencyCount = 2)
        assertEquals(TopBarTier.Compact, tier)
    }

    @Test
    fun `very narrow window collapses theme and about into overflow`() {
        val tier = TopBarTierResolver.resolve(availableDp = 100, fontScale = 1f, currencyCount = 2)
        assertEquals(TopBarTier.Overflow, tier)
    }

    @Test
    fun `zero width never asks for a rich bar`() {
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(availableDp = 0, fontScale = 1f, currencyCount = 2),
        )
        assertEquals(
            TopBarTier.Overflow,
            TopBarTierResolver.resolve(availableDp = -40, fontScale = 1f, currencyCount = 2),
        )
    }

    @Test
    fun `a growing currency list pushes the segmented control out`() {
        // The segmented control costs 14 + 52 dp per currency: 2 chips = 118 dp,
        // 5 chips = 274 dp. At 240 dp both fit the icon tier with two currencies,
        // but five chips no longer fit and the menu takes over.
        assertTrue(TopBarTierResolver.fitsSegmented(240, 1f, currencyCount = 2))
        assertFalse(TopBarTierResolver.fitsSegmented(240, 1f, currencyCount = 5))

        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(availableDp = 240, fontScale = 1f, currencyCount = 2),
        )
        assertEquals(
            TopBarTier.Compact,
            TopBarTierResolver.resolve(availableDp = 240, fontScale = 1f, currencyCount = 5),
        )
    }

    @Test
    fun `rich requires the segmented control to fit`() {
        // 320 dp is enough for the labelled tier's base budget but not for an
        // eight-currency segmented control (14 + 8*52 = 430 dp).
        val tier = TopBarTierResolver.resolve(availableDp = 320, fontScale = 1f, currencyCount = 8)
        assertTrue(tier != TopBarTier.Rich)
    }

    @Test
    fun `large font scales the budgets but damped`() {
        // 300 dp is exactly the Rich budget at fontScale 1.0. At fontScale 2.0 the
        // damped budget is 390 dp, so the same width drops to Labeled — but it
        // does not collapse further, which an undamped 600 dp budget would do.
        assertEquals(
            TopBarTier.Rich,
            TopBarTierResolver.resolve(availableDp = 300, fontScale = 1f, currencyCount = 2),
        )
        assertEquals(
            TopBarTier.Labeled,
            TopBarTierResolver.resolve(availableDp = 300, fontScale = 2f, currencyCount = 2),
        )

        // And an accessibility size still does grow the requirement.
        assertTrue(
            TopBarTierResolver.scaledBudget(300, 2f) >
                TopBarTierResolver.scaledBudget(300, 1f),
        )
    }

    @Test
    fun `damped scale is one at default font scale`() {
        assertEquals(1f, TopBarTierResolver.dampedScale(1f), 0.0001f)
        // Guard against a zero/negative fontScale sneaking in.
        assertEquals(1f, TopBarTierResolver.dampedScale(0f), 0.0001f)
    }

    @Test
    fun `compact height is chosen for landscape and short windows`() {
        assertTrue(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = true))
        assertFalse(TopBarTierResolver.useCompactHeight(heightSizeClassCompact = false))
    }
}
