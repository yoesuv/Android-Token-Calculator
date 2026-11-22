package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Locale plumbing (separators, formatting) and the balance/price input
 * sanitizer. The separator cases double as the regression test for the
 * `Locale(locale)` mistake: a BCP 47 tag passed to that constructor becomes a
 * *language* id (`id-id`), matches no CLDR data, and silently formats IDR with
 * the host locale's marks.
 */
class CurrencyConfigTest {

    // -----------------------------------------------------------------
    // Locale separators arrive from the formatter, not a formatted sample
    // -----------------------------------------------------------------

    @Test
    fun `IDR reads the id-ID marks`() {
        val idr = currencyConfig("IDR")
        assertEquals(".", idr.groupSeparator)
        assertEquals(",", idr.decimalSeparator)
        assertEquals("15.000", idr.numberFormat.format(15_000))
    }

    @Test
    fun `USD reads the en-US marks`() {
        val usd = currencyConfig("USD")
        assertEquals(",", usd.groupSeparator)
        assertEquals(".", usd.decimalSeparator)
        assertEquals("1,000.00", usd.numberFormat.format(1_000))
    }

    @Test
    fun `formatMoney uses the cached formatter's currency precision`() {
        assertEquals("$ 1,234.50", formatMoney(1_234.5, "USD"))
        // IDR carries no fraction digits, matching maxDecimals = 0.
        assertEquals("Rp 16.500", formatMoney(16_500.4, "IDR"))
    }

    // -----------------------------------------------------------------
    // sanitizeBalanceInput
    // -----------------------------------------------------------------

    @Test
    fun `own formatted output pastes back as the same amount`() {
        assertEquals("1234.56", sanitizeBalanceInput("1,234.56", "USD"))
        assertEquals("15000", sanitizeBalanceInput("15.000", "IDR"))
    }

    @Test
    fun `ambiguous separator use is rejected, not re-interpreted`() {
        // id-ID decimal comma on a zero-decimal currency would become 150.
        assertEquals("", sanitizeBalanceInput("1,50", "IDR"))
        assertEquals("", sanitizeBalanceInput("12,34.56", "USD"))
        assertEquals("", sanitizeBalanceInput("1234,56", "USD"))
        assertEquals("", sanitizeBalanceInput("12a.345", "USD"))
    }

    @Test
    fun `leading label and minus sign`() {
        assertEquals("15000", sanitizeBalanceInput("Rp 15.000", "IDR"))
        assertEquals("1234.00", sanitizeBalanceInput("$ 1,234.00", "USD"))
        assertEquals("", sanitizeBalanceInput("-100", "USD"))
        assertEquals("", sanitizeBalanceInput("\u2212100", "USD"))
    }

    @Test
    fun `a pasted fraction without an integer part survives`() {
        assertEquals(".50", sanitizeBalanceInput(".50", "USD"))
        assertEquals("0.50", formatBalanceForDisplay(sanitizeBalanceInput(".50", "USD"), "USD"))
        // A lone separator is not a number, and IDR has no fraction digits.
        assertEquals("", sanitizeBalanceInput(".", "USD"))
        assertEquals("", sanitizeBalanceInput(".50", "IDR"))
    }

    @Test
    fun `a trailing separator is kept so the decimal keystroke is not swallowed`() {
        assertEquals("12.", sanitizeBalanceInput("12.", "USD"))
        assertEquals("12.5", sanitizeBalanceInput("12.5", "USD"))
        // A third fraction digit is a whole malformed paste, not a truncation:
        // the Vite reference rejects it the same way (validateNumericSeparators
        // checks the fraction length before the precision regex can trim).
        assertEquals("", sanitizeBalanceInput("12.345", "USD"))
    }

    @Test
    fun `amounts past the exact-double ceiling are rejected`() {
        val ceiling = maxSafeBalance("IDR")
        assertEquals("9007199254740991", sanitizeBalanceInput("9007199254740991", "IDR"))
        assertEquals("", sanitizeBalanceInput("9007199254740992", "IDR"))
        assertEquals("", sanitizeBalanceInput("1e300", "IDR"))
        // Guards the ceiling itself against an off-by-one rewrite.
        assertEquals(9_007_199_254_740_991L.toDouble(), ceiling, 0.0)
    }

    // -----------------------------------------------------------------
    // centsFromDisplayPrice
    // -----------------------------------------------------------------

    @Test
    fun `typed price converts back to the displayed price`() {
        val fx = makeFx("USD")
        assertEquals(100.0, centsFromDisplayPrice(1.0, fx)!!, 0.0)
        assertEquals(1_600.0, centsFromDisplayPrice(16.0, fx)!!, 0.0)
    }

    @Test
    fun `unrepresentable cents are refused instead of saturating`() {
        val fx = makeFx("USD")
        // The sanitizer's own ceiling already overflows `* 100 * 1e6`.
        assertNull(centsFromDisplayPrice(maxSafeBalance("USD"), fx))
        assertNull(centsFromDisplayPrice(1e300, fx))
        assertNull(centsFromDisplayPrice(Double.NaN, fx))
        assertNull(centsFromDisplayPrice(-1.0, fx))
    }
}
