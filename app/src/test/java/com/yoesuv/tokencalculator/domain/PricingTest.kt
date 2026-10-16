package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Part 02 pricing units and coverage math, ported from the Vite
 * `src/tests/pricing.test.ts` reference (currency/FX cases belong to Part 03).
 */
class PricingTest {

    private class Row(
        override val inputCentsPerMillion: Double? = null,
        override val outputCentsPerMillion: Double? = null,
        override val cacheCentsPerMillion: Double? = null,
    ) : PricedModel

    private val defaultMix = UsageMix.DEFAULT

    // -----------------------------------------------------------------
    // Cents -> USD resolution
    // -----------------------------------------------------------------

    @Test
    fun `optional cache cents resolve to USD, missing is free`() {
        assertEquals(0.1, Pricing.optionalCentsToUSD(10.0), 0.0)
        assertEquals(0.0, Pricing.optionalCentsToUSD(null), 0.0)
        assertEquals(0.0, Pricing.optionalCentsToUSD(0.0), 0.0)
        assertEquals(0.0, Pricing.optionalCentsToUSD(-5.0), 0.0)
        assertEquals(0.0, Pricing.optionalCentsToUSD(Double.NaN), 0.0)
        assertEquals(0.0, Pricing.optionalCentsToUSD(Double.POSITIVE_INFINITY), 0.0)
    }

    @Test
    fun `required input output cents resolve, invalid is NaN`() {
        assertEquals(2.0, Pricing.requiredCentsToUSD(200.0), 0.0)
        assertEquals(0.0, Pricing.requiredCentsToUSD(0.0), 0.0)
        assertTrue(Pricing.requiredCentsToUSD(null).isNaN())
        assertTrue(Pricing.requiredCentsToUSD(-1.0).isNaN())
        assertTrue(Pricing.requiredCentsToUSD(Double.NaN).isNaN())
        assertTrue(Pricing.requiredCentsToUSD(Double.NEGATIVE_INFINITY).isNaN())
    }

    @Test
    fun `pricePerMillionUSD dispatches by kind`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0, cacheCentsPerMillion = 10.0)
        assertEquals(2.0, Pricing.pricePerMillionUSD(row, PriceKind.INPUT), 0.0)
        assertEquals(1.0, Pricing.pricePerMillionUSD(row, PriceKind.OUTPUT), 0.0)
        assertEquals(0.1, Pricing.pricePerMillionUSD(row, PriceKind.CACHE), 0.0)
        assertTrue(Pricing.pricePerMillionUSD(Row(), PriceKind.INPUT).isNaN())
        assertEquals(0.0, Pricing.pricePerMillionUSD(Row(), PriceKind.CACHE), 0.0)
    }

    @Test
    fun `isPublishedPrice distinguishes free from unavailable`() {
        val row = Row(inputCentsPerMillion = 0.0, outputCentsPerMillion = 100.0)
        assertTrue(Pricing.isPublishedPrice(row, PriceKind.INPUT)) // published 0 = free
        assertTrue(Pricing.isPublishedPrice(row, PriceKind.OUTPUT))
        assertFalse(Pricing.isPublishedPrice(row, PriceKind.CACHE)) // missing = "—"
    }

    // -----------------------------------------------------------------
    // Blend
    // -----------------------------------------------------------------

    @Test
    fun `default blend for the docs example model is 1_565 USD`() {
        // cache 10, input 200, output 1000 cents, 65/25/10 => $1.565 per 1M.
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 1000.0, cacheCentsPerMillion = 10.0)
        assertEquals(1.565, Pricing.blendedPricePerMillionUSD(row, defaultMix), 1e-12)
    }

    @Test
    fun `default blend for a paid model with no cache rate is 0_60 USD`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        assertEquals(0.6, Pricing.blendedPricePerMillionUSD(row, defaultMix), 1e-12)
    }

    @Test
    fun `missing cache rate contributes zero, not the input price`() {
        val withCache = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0, cacheCentsPerMillion = 10.0)
        val withoutCache = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        val atZeroCache = UsageMix(0, 25, 10)
        // Same mix, so the only difference is the missing cache column.
        assertEquals(
            Pricing.blendedPricePerMillionUSD(withCache, atZeroCache),
            Pricing.blendedPricePerMillionUSD(withoutCache, atZeroCache),
            1e-12,
        )
    }

    @Test
    fun `blend normalizes by the share sum, not 100`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        // 0/25/10 sums to 35: (25*2 + 10*1)/35 = 60/35.
        assertEquals(60.0 / 35.0, Pricing.blendedPricePerMillionUSD(row, UsageMix(0, 25, 10)), 1e-12)
    }

    @Test
    fun `invalid or empty mixes yield a zero blend`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        assertEquals(0.0, Pricing.blendedPricePerMillionUSD(row, UsageMix(0, -1, 2)), 0.0)
        assertEquals(0.0, Pricing.blendedPricePerMillionUSD(row, UsageMix(0, 0, 0)), 0.0)
    }

    @Test
    fun `NaN blend when a required weighted price is unavailable`() {
        assertTrue(Pricing.blendedPricePerMillionUSD(Row(), defaultMix).isNaN())
        // Only cache published, but the mix weights input/output.
        assertTrue(Pricing.blendedPricePerMillionUSD(Row(cacheCentsPerMillion = 100.0), defaultMix).isNaN())
        // Unavailable input, but the mix gives it zero weight: not weighted, so fine.
        assertEquals(
            10.0 / 75.0,
            Pricing.blendedPricePerMillionUSD(Row(outputCentsPerMillion = 100.0), UsageMix(65, 0, 10)),
            1e-12,
        )
    }

    @Test
    fun `fully free model blends to zero`() {
        val row = Row(inputCentsPerMillion = 0.0, outputCentsPerMillion = 0.0, cacheCentsPerMillion = 0.0)
        assertEquals(0.0, Pricing.blendedPricePerMillionUSD(row, defaultMix), 0.0)
    }

    // -----------------------------------------------------------------
    // Coverage tri-state
    // -----------------------------------------------------------------

    @Test
    fun `paid model produces Paid coverage`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        // $100 at $0.60 per 1M -> floor(100/0.6*1e6) = 166_666_666.
        val result = Pricing.coverageFor(100.0, row, defaultMix)
        assertEquals(CoverageResult.Paid(166_666_666L), result)
    }

    @Test
    fun `fully free model is Unlimited, never zero tokens`() {
        val row = Row(inputCentsPerMillion = 0.0, outputCentsPerMillion = 0.0, cacheCentsPerMillion = 0.0)
        assertEquals(CoverageResult.Unlimited, Pricing.coverageFor(100.0, row, defaultMix))
        // Even a positive balance is unlimited; the balance buys infinite tokens.
        assertEquals(CoverageResult.Unlimited, Pricing.coverageFor(0.0, row, defaultMix))
    }

    @Test
    fun `free blend with zero cache share is still Unlimited`() {
        val row = Row(inputCentsPerMillion = 0.0, outputCentsPerMillion = 0.0) // no cache column
        assertEquals(CoverageResult.Unlimited, Pricing.coverageFor(5.0, row, defaultMix))
    }

    @Test
    fun `unavailable required price is Unavailable, not free`() {
        assertEquals(CoverageResult.Unavailable, Pricing.coverageFor(100.0, Row(), defaultMix))
        assertEquals(CoverageResult.Unavailable, Pricing.coverageFor(100.0, Row(cacheCentsPerMillion = 10.0), defaultMix))
        // Missing input, zero input weight -> input not weighted, output missing -> unavailable.
        assertEquals(CoverageResult.Unavailable, Pricing.coverageFor(1.0, Row(inputCentsPerMillion = 200.0), UsageMix(0, 0, 100)))
        // Missing input, zero input weight, valid output -> available.
        val result = Pricing.coverageFor(100.0, Row(outputCentsPerMillion = 100.0), UsageMix(65, 0, 10))
        assertTrue(result is CoverageResult.Paid)
    }

    @Test
    fun `legitimate zero balance is Paid zero, distinct from Unlimited`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(0.0, row, defaultMix))
    }

    @Test
    fun `invalid mixes render as Paid zero`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(100.0, row, UsageMix(0, -1, 2)))
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(100.0, row, UsageMix(0, 0, 0)))
    }

    @Test
    fun `negative or non-finite balances are rejected`() {
        val row = Row(inputCentsPerMillion = 200.0, outputCentsPerMillion = 100.0)
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(-5.0, row, defaultMix))
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(Double.NaN, row, defaultMix))
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(Double.POSITIVE_INFINITY, row, defaultMix))
    }

    @Test
    fun `tiny prices that would overflow are clamped, never Infinity`() {
        // Vite guard: (1/3.5e-303)*1e6 overflows JS Number -> 0.
        val row = Row(inputCentsPerMillion = 1e-300, outputCentsPerMillion = 1e-300)
        assertEquals(CoverageResult.Paid(0L), Pricing.coverageFor(1.0, row, defaultMix))
    }

    @Test
    fun `huge finite results clamp to Long max`() {
        // $1e7 at $0.00000035 per 1M => 2.857e19 tokens: finite in Double but
        // overflows Long, so it clamps instead of corrupting the display.
        val row = Row(inputCentsPerMillion = 0.0001, outputCentsPerMillion = 0.0001)
        assertEquals(CoverageResult.Paid(Long.MAX_VALUE), Pricing.coverageFor(1e7, row, defaultMix))
    }
}
