package com.yoesuv.tokencalculator.domain

/**
 * Part 02 — a catalog row carrying the per-1M price columns.
 *
 * API contract (Vite `PricedModel`): `input`, `output`, and `cache` are US
 * **cents** per 1M tokens (`100` → USD 1.00 per 1M). `cache` is the cache
 * *read* rate — the catalog ships no cache-write premium. `null` means the
 * column is not published; a published `NaN`/infinite value is treated the
 * same as missing for coverage math but never as "free" for required prices.
 *
 * Part 04's real catalog model implements this; the placeholder catalog does
 * not (it has no prices yet).
 */
interface PricedModel {
    /** US cents per 1M input tokens, or null when unpublished. */
    val inputCentsPerMillion: Double?

    /** US cents per 1M output tokens, or null when unpublished. */
    val outputCentsPerMillion: Double?

    /** US cents per 1M cache-read tokens, or null when unpublished (optional column). */
    val cacheCentsPerMillion: Double?
}

/** Which per-token rate to read off a catalog row; the API ships all three, in cents. */
enum class PriceKind { INPUT, OUTPUT, CACHE }

/**
 * The tri-state coverage outcome for one model at the active mix. UI state,
 * not a display string: the three read differently and must stay distinct —
 * "unknown" is never rendered as "free", and a legitimate zero balance is
 * never rendered as "unlimited".
 */
sealed interface CoverageResult {
    /**
     * A required weighted price (input/output with a positive share) is
     * missing or invalid. Display "Unavailable". Unknown is not the same as
     * free.
     */
    data object Unavailable : CoverageResult

    /**
     * Valid mix and the usable blend is $0 — the balance buys an unbounded
     * number of tokens at that mix. Display "Unlimited", never "0 tokens".
     */
    data object Unlimited : CoverageResult

    /**
     * Paid blend (or an invalid mix, which displays as 0). [tokens] is the
     * floor of `(balanceUSD / blend) × 1e6`; a legitimate zero balance yields
     * [Paid] with `tokens == 0` — a distinct state from [Unlimited].
     */
    data class Paid(val tokens: Long) : CoverageResult
}

/**
 * Part 02 — pricing units and coverage math, pure domain port of the Vite
 * `src/lib/pricing.ts` reference (the currency/FX and balance-parsing halves
 * are Part 03 and are deliberately absent here: [coverageFor] takes the
 * balance **already converted to USD**).
 */
object Pricing {

    /**
     * US cents per 1M tokens → dollars per 1M for **optional** prices (cache
     * reads): missing/zero/negative values fall back to `0`, which means
     * "free" by catalog policy. The input price is never substituted.
     */
    fun optionalCentsToUSD(cents: Double?): Double =
        if (cents != null && cents.isFinite() && cents > 0) cents / 100.0 else 0.0

    /**
     * Same unit conversion for **required** prices (input/output). A published
     * `0` is a genuine free rate and returns `0`; a missing, `NaN`, infinite,
     * or negative value means the price is unavailable and returns `NaN` so
     * callers can tell "unknown" apart from "free".
     */
    fun requiredCentsToUSD(cents: Double?): Double =
        if (cents != null && cents.isFinite() && cents >= 0) cents / 100.0 else Double.NaN

    /**
     * Price per 1M tokens in USD for the requested kind. Cache is optional and
     * reads as `0` when absent; input/output are required and read as `NaN`
     * when absent or invalid.
     */
    fun pricePerMillionUSD(model: PricedModel, kind: PriceKind): Double = when (kind) {
        PriceKind.CACHE -> optionalCentsToUSD(model.cacheCentsPerMillion)
        PriceKind.INPUT -> requiredCentsToUSD(model.inputCentsPerMillion)
        PriceKind.OUTPUT -> requiredCentsToUSD(model.outputCentsPerMillion)
    }

    /**
     * True when the row publishes a usable figure for [kind]: finite and
     * non-negative. A published `0` is free (true); a missing or unusable
     * column is false (display "—", never "free").
     */
    fun isPublishedPrice(model: PricedModel, kind: PriceKind): Boolean {
        val cents = when (kind) {
            PriceKind.CACHE -> model.cacheCentsPerMillion
            PriceKind.INPUT -> model.inputCentsPerMillion
            PriceKind.OUTPUT -> model.outputCentsPerMillion
        }
        return cents != null && cents.isFinite() && cents >= 0
    }

    /**
     * Blended USD per 1M **processed** tokens for [mix]: every share pays its
     * own rate, so 65/25/10 against `cache: 10, input: 200, output: 1000`
     * cents is (65×$0.10 + 25×$2.00 + 10×$10.00) ÷ 100 = $1.565 per 1M.
     *
     * Weights normalize by their sum instead of trusting 100. A row with no
     * cache rate contributes $0 to that share — free cache reads by policy,
     * not an input-rate fallback.
     *
     * Returns `NaN` when a required price with a positive share is
     * unavailable, and `0` for an invalid or empty mix (both guard cases the
     * caller resolves through [coverageFor]).
     */
    fun blendedPricePerMillionUSD(model: PricedModel, mix: UsageMix): Double {
        if (!mix.isValid) return 0.0
        val total = mix.cachePercent + mix.inputPercent + mix.outputPercent
        val cachePrice = optionalCentsToUSD(model.cacheCentsPerMillion)
        val inputPrice = requiredCentsToUSD(model.inputCentsPerMillion)
        val outputPrice = requiredCentsToUSD(model.outputCentsPerMillion)
        var weighted = 0.0
        if (mix.cachePercent > 0) weighted += mix.cachePercent * cachePrice
        if (mix.inputPercent > 0) {
            if (inputPrice.isNaN()) return Double.NaN
            weighted += mix.inputPercent * inputPrice
        }
        if (mix.outputPercent > 0) {
            if (outputPrice.isNaN()) return Double.NaN
            weighted += mix.outputPercent * outputPrice
        }
        return weighted / total
    }

    /**
     * How many tokens [balanceUsd] (already converted from the display
     * currency) covers at the model's blended rate for [mix]. Cache-read
     * tokens count in the total — they are tokens you paid to process.
     *
     * Guards, in priority order:
     * 1. a `NaN` blend (required weighted price unavailable) → [CoverageResult.Unavailable];
     * 2. an invalid mix → [CoverageResult.Paid] with 0 (the Vite reference
     *    renders "0 tokens" for a hand-made empty mix; the sliders cannot
     *    build one);
     * 3. a $0 usable blend → [CoverageResult.Unlimited] — free, not
     *    unaffordable;
     * 4. a negative or non-finite balance → [CoverageResult.Paid] with 0
     *    (Infinity/NaN must never escape into display);
     * 5. a product that is finite but too large for [Long] → [Long.MAX_VALUE];
     * 6. a product that overflowed `Double` itself → [CoverageResult.Paid] with
     *    0, **not** [Long.MAX_VALUE]: this is the Vite reference's behaviour
     *    (`(1/3.5e-303)*1e6` is `Infinity`, and the reference coerces that to 0
     *    through a 32-bit integer conversion), and `PricingTest` pins it. A
     *    price small enough to reach this branch is not a real catalog figure —
     *    claiming an unspendable `Long.MAX_VALUE` balance would be the more
     *    misleading of the two answers.
     */
    fun coverageFor(balanceUsd: Double, model: PricedModel, mix: UsageMix): CoverageResult {
        val price = blendedPricePerMillionUSD(model, mix)
        if (price.isNaN()) return CoverageResult.Unavailable
        if (!mix.isValid) return CoverageResult.Paid(0)
        if (price <= 0.0) return CoverageResult.Unlimited
        if (!balanceUsd.isFinite() || balanceUsd < 0) return CoverageResult.Paid(0)
        val tokens = (balanceUsd / price) * 1_000_000.0
        return when {
            // Positive overflow of Double (see guard 6): Vite parity says 0.
            !tokens.isFinite() -> CoverageResult.Paid(0)
            tokens >= Long.MAX_VALUE.toDouble() -> CoverageResult.Paid(Long.MAX_VALUE)
            else -> CoverageResult.Paid(tokens.toLong())
        }
    }
}
