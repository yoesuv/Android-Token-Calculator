package com.yoesuv.tokencalculator.ui.components

import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.CoverageResult
import com.yoesuv.tokencalculator.domain.UsageMix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coverage comparison rules (Vite `coverageBaselineTokens` /
 * `coverageRatioPercent` ported into [comparisonShares]).
 *
 * The card prints `share.result` and draws `share.fraction`; these tests pin
 * that both halves come from the same priced model, so the number and the bar
 * can never describe different balances.
 */
class ComparisonSharesTest {

    private val mix = UsageMix.DEFAULT

    /** 1 USD / 1M tokens blended-ish: input 100c = 1.00 USD per 1M, output 100c. */
    private fun model(id: String, inputCents: Double = 100.0, outputCents: Double = 100.0) = CatalogModel(
        id = id,
        name = "lab/$id",
        input = inputCents,
        output = outputCents,
        cache = null,
        context = 128_000.0,
        max = null,
        modalities = listOf("text"),
        cutoff = null,
        released = null,
        displayName = id,
        fullName = "lab/$id",
        provider = "lab",
    )

    @Test
    fun `the leader fills its bar and the others scale against it`() {
        // 1 USD/1M vs 2 USD/1M: the cheap model covers twice the tokens.
        val cheap = model("cheap", inputCents = 100.0, outputCents = 100.0)
        val dear = model("dear", inputCents = 200.0, outputCents = 200.0)

        val shares = comparisonShares(listOf(cheap, dear), balanceUsd = 10.0, mix = mix)

        val cheapShare = shares.getValue("cheap")
        val dearShare = shares.getValue("dear")
        assertEquals(1f, cheapShare.fraction, 0f)
        assertEquals(0.5f, dearShare.fraction, 0f)
        // Both halves come from the same CoverageResult the bar was sized from.
        assertTrue(cheapShare.result is CoverageResult.Paid)
        assertTrue(dearShare.result is CoverageResult.Paid)
        assertEquals(
            (cheapShare.result as CoverageResult.Paid).tokens / 2,
            (dearShare.result as CoverageResult.Paid).tokens,
        )
    }

    @Test
    fun `a free model is unlimited and takes the full bar regardless of prices`() {
        val free = model("free", inputCents = 0.0, outputCents = 0.0)
        val paid = model("paid")

        val shares = comparisonShares(listOf(free, paid), balanceUsd = 1.0, mix = mix)

        assertEquals(CoverageResult.Unlimited, shares.getValue("free").result)
        assertEquals(1f, shares.getValue("free").fraction, 0f)
        // The free model is not a finite entry, so the paid model is the only
        // member of the finite set and is measured against itself.
        assertEquals(1f, shares.getValue("paid").fraction, 0f)
    }

    @Test
    fun `an unlimited model does not shrink a paid model's bar`() {
        val free = model("free", inputCents = 0.0, outputCents = 0.0)
        val cheap = model("cheap", inputCents = 100.0, outputCents = 100.0)
        val dear = model("dear", inputCents = 200.0, outputCents = 200.0)

        val shares = comparisonShares(listOf(free, cheap, dear), balanceUsd = 10.0, mix = mix)

        assertEquals(1f, shares.getValue("cheap").fraction, 0f)
        assertEquals(0.5f, shares.getValue("dear").fraction, 0f)
        assertEquals(CoverageResult.Unlimited, shares.getValue("free").result)
    }

    @Test
    fun `an unpublished price is unavailable and never ranked as zero tokens`() {
        val missing = model("missing", inputCents = Double.NaN)
        val paid = model("paid")

        val shares = comparisonShares(listOf(missing, paid), balanceUsd = 5.0, mix = mix)

        assertEquals(CoverageResult.Unavailable, shares.getValue("missing").result)
        assertEquals(0f, shares.getValue("missing").fraction, 0f)
        // The only finite entry is its own leader, so the bar is full.
        assertEquals(1f, shares.getValue("paid").fraction, 0f)
    }

    @Test
    fun `a lone card outside a comparison set is its own baseline`() {
        val only = model("only", inputCents = 400.0, outputCents = 400.0)

        val share = coverageShareFor(only, balanceUsd = 3.0, mix = mix)

        assertEquals(1f, share.fraction, 0f)
        assertTrue(share.result is CoverageResult.Paid)
    }

    @Test
    fun `a lone unavailable card gets no bar`() {
        val share = coverageShareFor(model("gone", inputCents = Double.NaN), 3.0, mix)
        assertEquals(CoverageResult.Unavailable, share.result)
        assertEquals(0f, share.fraction, 0f)
    }

    @Test
    fun `an empty selection yields no shares`() {
        assertTrue(comparisonShares(emptyList(), balanceUsd = 1.0, mix = mix).isEmpty())
    }
}
