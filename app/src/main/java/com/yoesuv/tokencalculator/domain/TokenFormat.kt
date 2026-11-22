package com.yoesuv.tokencalculator.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat

/**
 * Part 02 — compact token-count display, port of the Vite `formatTokenCount`.
 *
 * Scale a token count for display: 66_666_666 → `66.67` + `M`, 5_000_000_000 →
 * `5.00` + `B`, 420_000 → `420.0` + `K`, 812 → `812` + no unit (grouped per
 * the active currency's locale). The unit comes back separate so the UI can
 * render it at a different size.
 *
 * Rounding matches JavaScript's `Number.prototype.toFixed` (round half away
 * from zero on the exact decimal expansion of the double) via
 * [BigDecimal.valueOf] — see [fixedTo].
 */
object TokenFormat {

    /** Split so the UI can set the number and its suffix at different sizes. */
    data class TokenCount(val value: String, val unit: String)

    /** Biggest first, so a count always lands on the smallest suffix under 1000. */
    private val TOKEN_SCALES = listOf(
        Scale(1_000_000_000_000L, "T", 0),
        Scale(1_000_000_000L, "B", 2),
        Scale(1_000_000L, "M", 2),
        Scale(1_000L, "K", 1),
    )

    private data class Scale(val limit: Long, val suffix: String, val decimals: Int)

    /**
     * [locale] is the BCP-47 tag of the active currency (Part 03 owns the
     * currency registry; the group separator for the <1K tier is locale-aware:
     * `id-ID` groups with `.`, `en-US` with `,`).
     */
    fun formatTokenCount(tokens: Long, locale: String = "en-US"): TokenCount {
        val count = tokens.coerceAtLeast(0L)
        val tier = TOKEN_SCALES.firstOrNull { count >= it.limit } ?: return TokenCount(
            value = LocalizedIntegers.get(locale).format(count),
            unit = "",
        )
        /*
         * 999_999_999 is under 1B but its M reading rounds up to `1000.00M`,
         * and a four-digit head overflows a narrow slot. Step one tier up
         * instead: `1.00B` says the same thing inside the digit budget. T is
         * the widest tier, so it has nothing to step to and keeps `5000T`.
         */
        val tierValue = fixedTo(count.toDouble() / tier.limit.toDouble(), tier.decimals)
        val wider = TOKEN_SCALES.getOrNull(TOKEN_SCALES.indexOf(tier) - 1)
        // Faithful port of the Vite check: round first, then compare to 1000.
        if (wider != null && tierValue.toDouble() >= 1000.0) {
            return TokenCount(
                value = fixedTo(count.toDouble() / wider.limit.toDouble(), wider.decimals),
                unit = wider.suffix,
            )
        }
        return TokenCount(tierValue, tier.suffix)
    }

    /**
     * JavaScript `Number.prototype.toFixed` semantics: round to [decimals]
     * digits with half-away-from-zero rounding applied to the *exact binary
     * value* of the double (`new BigDecimal(double)`, not `valueOf`, which
     * would use the shortest round-trip decimal string and round the wrong
     * way at boundaries such as `0.615` → `0.61` in JS but `0.62` on the
     * shortest representation).
     *
     * The separator this prints is always `.`, in every locale, and that is
     * intentional rather than an oversight: the scaled tiers are a literal
     * port of `Number.prototype.toFixed`, which has no locale awareness at all
     * (`66.67M` in `id-ID` too). Only the un-scaled <1K tier — plain integers,
     * where the Vite reference goes through `toLocaleString` — follows the
     * active locale. Localising the tier separator would diverge from the
     * reference for a value that carries no grouping anyway.
     */
    private fun fixedTo(value: Double, decimals: Int): String =
        BigDecimal(value)
            .setScale(decimals, RoundingMode.HALF_UP)
            .toPlainString()

    /**
     * Whole-number formatters for the <1K tier, cached per locale tag: a
     * `DecimalFormat` build costs several ms of CLDR lookup and this runs per
     * card in the model list. A `NumberFormat` is mutable and not thread-safe,
     * so the cache hands out a clone per call, like the currency registry's
     * formatter cache does for the balance field.
     */
    private object LocalizedIntegers {
        private val cache = HashMap<String, NumberFormat>()

        fun get(locale: String): NumberFormat =
            synchronized(cache) {
                cache.getOrPut(locale) {
                    NumberFormat.getInstance(java.util.Locale.forLanguageTag(locale))
                }
            }.clone() as NumberFormat
    }
}
