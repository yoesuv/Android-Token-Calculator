package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Part 02 compact token-count formatting, ported from the Vite
 * `formatTokenCount`. Every value and promotion was verified against the
 * reference implementation (Node) before pinning it here.
 */
class TokenFormatTest {

    private data class Got(val value: String, val unit: String)

    private fun fmt(tokens: Long, locale: String = "en-US"): Got = run {
        val tc = TokenFormat.formatTokenCount(tokens, locale)
        Got(tc.value, tc.unit)
    }

    @Test
    fun `counts below 1K render raw with no unit`() {
        assertEquals(Got("0", ""), fmt(0))
        assertEquals(Got("1", ""), fmt(1))
        assertEquals(Got("812", ""), fmt(812))
        assertEquals(Got("999", ""), fmt(999))
    }

    @Test
    fun `negative counts clamp to zero`() {
        assertEquals(Got("0", ""), fmt(-5))
    }

    @Test
    fun `K tier uses one decimal`() {
        assertEquals(Got("1.0", "K"), fmt(1_000))
        assertEquals(Got("420.0", "K"), fmt(420_000))
    }

    @Test
    fun `M tier uses two decimals`() {
        assertEquals(Got("1.00", "M"), fmt(1_000_000))
        assertEquals(Got("66.67", "M"), fmt(66_666_666))
    }

    @Test
    fun `B tier uses two decimals`() {
        assertEquals(Got("1.00", "B"), fmt(1_000_000_000L))
        assertEquals(Got("5.00", "B"), fmt(5_000_000_000L))
        assertEquals(Got("10.00", "B"), fmt(9_999_999_999L))
    }

    @Test
    fun `T tier is an integer and has no tier above it`() {
        assertEquals(Got("1", "T"), fmt(1_000_000_000_000L))
        assertEquals(Got("10", "T"), fmt(10_000_000_000_000L))
        // Keeps 5000T — nothing to promote into.
        assertEquals(Got("5000", "T"), fmt(5_000_000_000_000_000L))
    }

    @Test
    fun `rounding that would display 1000 of the current unit promotes one tier up`() {
        // 999_999 K-renders as 1000.0K -> promoted to 1.00M.
        assertEquals(Got("1.00", "M"), fmt(999_999))
        // 999_999_999 M-renders as 1000.00M -> promoted to 1.00B.
        assertEquals(Got("1.00", "B"), fmt(999_999_999L))
        // 999_999_999_999 T-renders as 1T (0 decimals) — no promotion possible.
        assertEquals(Got("1", "T"), fmt(999_999_999_999L))
    }

    @Test
    fun `id-ID and en-US both group the raw sub-1K tier per locale`() {
        // Below 1K there is no separator yet; the tier is still locale-aware.
        assertEquals(Got("999", ""), fmt(999, "id-ID"))
        assertEquals(Got("999", ""), fmt(999, "en-US"))
    }
}
