package com.yoesuv.tokencalculator.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Part 05 — session-only price overrides for one model, in US cents per 1M
 * tokens, keyed by the same price kinds the catalog uses (Vite
 * `PriceOverrides`). Deliberately **never persisted**: a process restart
 * drops them and the API prices come back.
 */
data class PriceOverrides(
    val input: Double? = null,
    val output: Double? = null,
    val cache: Double? = null,
) {
    /** True while no kind of this model carries an override. */
    val isEmpty: Boolean
        get() = input == null && output == null && cache == null

    /** The kinds this session has overridden, for the details-sheet "edited" tags. */
    val kinds: Set<PriceKind>
        get() = buildSet {
            if (input != null) add(PriceKind.INPUT)
            if (output != null) add(PriceKind.OUTPUT)
            if (cache != null) add(PriceKind.CACHE)
        }

    /** The override for [kind], or null when this session has none. */
    fun cents(kind: PriceKind): Double? = when (kind) {
        PriceKind.INPUT -> input
        PriceKind.OUTPUT -> output
        PriceKind.CACHE -> cache
    }

    /** Copy with [kind] set to [cents] (the Vite `{ ...current, [kind]: cents }` spread). */
    fun with(kind: PriceKind, cents: Double): PriceOverrides = when (kind) {
        PriceKind.INPUT -> copy(input = cents)
        PriceKind.OUTPUT -> copy(output = cents)
        PriceKind.CACHE -> copy(cache = cents)
    }
}

/** Overrides keyed by catalog model id (Vite `PriceOverrideMap`). */
typealias PriceOverrideMap = Map<String, PriceOverrides>

/**
 * Inverse of the per-1M display conversion: a per-1M figure typed in the
 * active currency becomes US cents per 1M **at the same rate the display
 * uses**, so typing back the number on screen returns the same price (Vite
 * `centsFromDisplayPrice`). Rounded to 1e-6 cents to drop float noise.
 */
fun centsFromDisplayPrice(perMillion: Double, fx: Fx): Double =
    ((perMillion / ratePerUSD(fx)) * 100 * 1e6).roundToLong() / 1e6

/**
 * Parse a price typed into the editor. Uses the same locale rules as the
 * balance input (Vite `parsePriceInput`); returns null for empty, malformed,
 * or negative input so the caller can refuse to save. `0` is a valid (free)
 * price.
 */
fun parsePriceInput(raw: String, currency: String): Double? {
    val sanitized = sanitizeBalanceInput(raw, currency)
    if (sanitized.isEmpty()) return null
    val value = sanitized.toDoubleOrNull() ?: return null
    return if (value.isFinite() && value >= 0) value else null
}

/**
 * Editor prefill (Vite `editablePriceText`): the current per-1M price in the
 * active currency **without grouping**, at the currency's fraction digits.
 * An unpublished price (e.g. no cache rate) prefills empty, because the
 * editor must not invent a starting value.
 */
fun editablePriceText(model: PricedModel, kind: PriceKind, fx: Fx): String {
    if (!Pricing.isPublishedPrice(model, kind)) return ""
    val usd = Pricing.pricePerMillionUSD(model, kind)
    val price = usd * ratePerUSD(fx)
    val config = currencyConfig(fx.currency)
    val nf = NumberFormat.getInstance(Locale(config.locale))
    nf.isGroupingUsed = false
    nf.maximumFractionDigits = config.maxDecimals
    nf.minimumFractionDigits = 0
    return nf.format(price)
}
