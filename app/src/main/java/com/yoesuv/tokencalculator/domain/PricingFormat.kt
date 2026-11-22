package com.yoesuv.tokencalculator.domain

/** The em dash the Vite app renders for an unknown/unpublished value. */
internal const val NOT_PUBLISHED = "—"

/**
 * Display-side pricing helpers — the Vite `src/lib/pricing.ts` port section
 * that turns catalog cents into localized money strings. Pure domain logic
 * (`Pricing.kt`) decides the USD figure; these helpers decide how it prints.
 */

/**
 * `formatMoney(value, currency)` from the Vite app: a currency-styled number
 * in the currency's own locale and precision — `Rp 16.500`, `$1.00`.
 * `maximumFractionDigits` = `minimumFractionDigits` = the currency's
 * [CurrencyConfig.maxDecimals], so an IDR rate never invents decimals and a
 * USD rate always carries them.
 */
fun formatMoney(value: Double, currency: String): String {
    val config = currencyConfig(currency)
    // jsNumberForm: the value is already exact (cents ÷ 100); a BigDecimal
    // round-trip would only re-round at the formatter, so the double is
    // handed to NumberFormat directly (its HALF_EVEN matches Intl).
    // The formatter comes from the shared cache (cloned per call, already
    // grouping with maxDecimals on both fraction bounds), so a price render
    // does not repeat the locale-data lookup the balance display already pays.
    //
    // Intl's currency style prints the symbol itself from CLDR data
    // ("Rp 16.500", "$1.00"). java.util.Currency knows only ISO codes and
    // has no symbol for catalog-defined currencies, so the registry's own
    // symbol is prepended and grouping handles the rest — same visual
    // output, no CLDR dependency.
    return "${config.symbol} ${config.numberFormat.format(value)}"
}

/**
 * `formatPriceInfo(model, kind, fx)` from the Vite app: the per-1M price for
 * one price kind, converted to the active FX and rendered as money, or the
 * em dash when the price is not published in a usable form.
 *
 * Semantics preserved exactly:
 * - a published `0` renders as money (`$0.00`) — free is a real price;
 * - a missing/unusable price renders as `"—"` (unknown is never free);
 * - the converted amount is `cents ÷ 100 × ratePerUSD(fx)`.
 */
fun formatPriceInfo(model: PricedModel, kind: PriceKind, fx: Fx): String {
    if (!Pricing.isPublishedPrice(model, kind)) return NOT_PUBLISHED
    val usd = Pricing.pricePerMillionUSD(model, kind)
    if (!usd.isFinite()) return NOT_PUBLISHED
    val price = usd * ratePerUSD(fx)
    if (!price.isFinite()) return NOT_PUBLISHED
    return formatMoney(price, fx.currency)
}

/**
 * Compact token figure for coverage lines and facts — `128000` → `128K`,
 * `1000000` → `1M`, unknown → `"—"` (Vite `formatTokens`).
 */
fun formatTokens(tokens: Double): String {
    if (!tokens.isFinite() || tokens <= 0.0) return NOT_PUBLISHED
    val count = tokens.toLong()
    val formatted = TokenFormat.formatTokenCount(count)
    return formatted.value + formatted.unit
}

/**
 * Provider headline text (Vite `formatProvider`): capitalize the first
 * character only — `moonshotai` → `Moonshotai` — leaving the rest untouched
 * so `openAI` never becomes `Openai`.
 */
fun formatProvider(provider: String): String =
    provider.replaceFirstChar { it.uppercase() }

/**
 * Modalities line (Vite `formatModalities`): an all-strings, non-empty
 * array becomes "Text, Image"; anything else is unknown → `"—"`
 * (the field is never validated upstream, so it must not throw).
 */
fun formatModalities(modalities: List<String>?): String? {
    if (modalities == null || modalities.isEmpty()) return null
    if (modalities.any { it.isBlank() }) return null
    return modalities.joinToString(", ") { modality ->
        modality.trim().replaceFirstChar { it.uppercase() }
    }
}

/**
 * Facts row values that need a catalog timestamp (release date, knowledge
 * cutoff) go through [CatalogDateFormat]; unknown timestamps return `null`
 * and the details UI omits the row.
 */
fun formatCatalogDate(timestamp: ApiTimestamp?): String? =
    CatalogDateFormat.format(timestamp)
