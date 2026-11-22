package com.yoesuv.tokencalculator.domain

import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.text.Regex

/**
 * Part 03 — the currency registry: the single source of truth for everything
 * the catalog API does *not* publish: symbol, locale, fraction digits, and the
 * fallback rate (Vite `CURRENCIES` in `src/lib/pricing.ts`). To add a currency
 * (e.g. EUR, JPY), append one entry to [CURRENCIES]; every helper in this file
 * and the UI adapt automatically.
 *
 * Rates mean **units of this currency per 1 USD**. USD is pinned to 1 — the
 * definition of the table, never a figure an API row may override.
 */
data class CurrencyConfig(
    /** ISO 4217 code. */
    val code: String,
    /** Visual symbol rendered as a separate prefix of the balance field. */
    val symbol: String,
    /** Localized name for a11y / warnings. */
    val displayName: String,
    /** Units of this currency per 1 USD — the fallback until the catalog publishes one. */
    val perUsd: Double,
    /** BCP 47 locale used for number formatting. */
    val locale: String,
    /** Fraction digits accepted and displayed for this currency. */
    val maxDecimals: Int,
    /** Keyboard hint for the balance input: digits only vs. digits + one decimal. */
    val isDecimalKeyboard: Boolean,
) {
    /**
     * [locale] resolved as a BCP 47 tag. Never `Locale(locale)`: that
     * constructor treats the whole tag as a *language*, so `"id-ID"` becomes
     * the language `"id-id"`, matches no CLDR data, and silently formats IDR
     * with the device locale's separators (`15,000` instead of `15.000`).
     */
    val numberLocale: Locale
        get() = Locale.forLanguageTag(locale)

    /** Locale grouping/decimal separators read from the formatter itself, not assumed. */
    val groupSeparator: String
        get() = NumberSeparators.group(this)
    val decimalSeparator: String
        get() = NumberSeparators.decimal(this)

    /** Plain number formatter for the balance display (the symbol prefix renders separately). */
    val numberFormat: NumberFormat
        get() = NumberFormatCache.get(this)
}

/** Registry entries in display order (the app-bar chips list exactly these). */
val CURRENCIES: List<CurrencyConfig> = listOf(
    CurrencyConfig(
        code = "IDR",
        symbol = "Rp",
        displayName = "Rupiah",
        perUsd = 17_920.0,
        locale = "id-ID",
        maxDecimals = 0,
        isDecimalKeyboard = false,
    ),
    CurrencyConfig(
        code = "USD",
        symbol = "$",
        displayName = "US dollar",
        perUsd = 1.0,
        locale = "en-US",
        maxDecimals = 2,
        isDecimalKeyboard = true,
    ),
)

private val CODE_BY_CONFIG: Map<String, CurrencyConfig> = CURRENCIES.associateBy { it.code }

/** True when [code] names a registry entry. */
fun isSupportedCurrency(code: String): Boolean = code in CODE_BY_CONFIG

/**
 * Convenience read of a currency's config; throws only on programmer error
 * (an unsupported code should have been filtered by [isSupportedCurrency]).
 */
fun currencyConfig(code: String): CurrencyConfig =
    requireNotNull(CODE_BY_CONFIG[code]) { "Unsupported currency: $code" }

/**
 * How far a live FX figure may sit from the registry fallback in either
 * direction while still counting as that currency's rate. No real-world
 * currency's units-per-USD has ever moved three orders of magnitude, so
 * anything beyond that is a data error, not a rate.
 */
const val RATE_TOLERANCE = 1_000

/**
 * A live FX figure the app can still compute with: the rate is positive and
 * finite AND within [RATE_TOLERANCE] of the registry fallback for its code.
 *
 * The window is the magnitude half of the sign rule: `1e-320` and `1e308` are
 * strictly positive and finite, yet they floor every converted price to zero
 * (a "free" rate that is not free) or overflow the coverage math to Infinity —
 * silent garbage of the exact kind the strict checks keep out, reached through
 * size instead of value.
 */
fun isUsableRate(code: String, live: Double?): Boolean {
    if (live == null || !live.isFinite() || live <= 0.0) return false
    if (!isSupportedCurrency(code)) return false
    val fallback = currencyConfig(code).perUsd
    return live >= fallback / RATE_TOLERANCE && live <= fallback * RATE_TOLERANCE
}

/**
 * Live USD rates published by the model catalog, keyed by supported currency.
 * A missing key means the catalog published nothing usable for that code, so
 * the registry default applies.
 */
typealias ExchangeRates = Map<String, Double>

/**
 * The active display currency bundled with the rates it converts through. One
 * value instead of a `currency` plus a `rates` parameter pair: a call site
 * cannot forward the active currency without the rate table that goes with it,
 * so prices and coverage can never disagree about what a dollar is worth.
 */
data class Fx(val currency: String, val rates: ExchangeRates = emptyMap())

fun makeFx(currency: String, rates: ExchangeRates = emptyMap()): Fx = Fx(currency, rates)

/**
 * Units of [code] per 1 USD: the catalog's live rate when it published a
 * usable one, otherwise the registry default. USD is pinned to the registry
 * (1) rather than read from the table.
 */
fun ratePerUSD(fx: Fx, code: String = fx.currency): Double {
    if (code == "USD") return currencyConfig("USD").perUsd
    val live = fx.rates[code]
    // Bound locally so the usability check and the returned value are the same
    // read: `live!!` would re-assert what `isUsableRate` already proved, and a
    // second `fx.rates[code]` read would not smart-cast at all.
    return if (live != null && isUsableRate(code, live)) live else currencyConfig(code).perUsd
}

/**
 * The starting balance for [fx]: ≈ USD 1 at the rate actually in use, so a
 * live `15000` seeds `15000` and the static fallback seeds `17920`. Trimmed to
 * the currency's fraction digits (USD → `1`).
 */
fun defaultBalanceFor(fx: Fx, code: String = fx.currency): String {
    val factor = 10.0.pow(currencyConfig(code).maxDecimals)
    return jsNumber((ratePerUSD(fx, code) * factor).roundToLong() / factor)
}

/**
 * Largest balance (in [code]'s own units) that survives the trip through
 * `Double` intact: [MAX_SAFE_INTEGER] minor units, so a whole amount here is an
 * exact integer of cents/rupiah and the coverage math cannot overflow to
 * Infinity. One shared ceiling for the input sanitizer and the coverage guard,
 * so the two can never disagree about a valid amount.
 */
const val MAX_SAFE_INTEGER = 9_007_199_254_740_991L

fun maxSafeBalance(code: String): Double =
    MAX_SAFE_INTEGER.toDouble() / 10.0.pow(currencyConfig(code).maxDecimals)

/** Convert an amount between supported currencies at one rate table (through the USD pivot). */
fun convertAmount(value: Double, from: String, to: String, rates: ExchangeRates): Double =
    if (from == to) value
    else value / ratePerUSD(makeFx(from, rates)) * ratePerUSD(makeFx(to, rates))

/**
 * Convert a raw balance input string between currencies, keeping the value
 * equivalent at the active rate table (the catalog's, or the registry defaults
 * until it arrives). Trailing decimals are trimmed to the target currency's
 * fraction digits.
 *
 * `"0"` is the floor for input this function cannot value — malformed, negative,
 * non-finite, or a conversion that leaves the exact-`Long` range. It is a real
 * balance, not an error sentinel, and that is deliberate: the only caller
 * (`CalculatorUiState.balanceDisplayText`) feeds [sanitizeBalanceInput] output
 * and renders a number either way, so a `null`/`Result` channel would have to
 * be collapsed back to a displayable amount at that boundary and would hide
 * nothing extra. Data faults are caught upstream instead, where they are
 * attributable: bad FX rows are rejected by [isUsableRate] and never reach a
 * conversion, and unusable input is rejected by [sanitizeBalanceInput] before
 * it is stored.
 */
fun convertBalance(balance: String, from: Fx, to: Fx): String {
    if (from.currency == to.currency) return balance
    val source = balance.toDoubleOrNull() ?: 0.0
    if (!source.isFinite() || source < 0.0) return "0"
    val safeSource = min(source, maxSafeBalance(from.currency))
    // Convert through the USD pivot using each Fx's own rate table, so a
    // source value typed under fallback rates is not re-valued at the target's.
    val converted = safeSource / ratePerUSD(from) * ratePerUSD(to)
    if (!converted.isFinite() || converted < 0.0) return "0"
    val safeTarget = min(converted, maxSafeBalance(to.currency))
    val factor = 10.0.pow(currencyConfig(to.currency).maxDecimals)
    return jsNumber((safeTarget * factor).roundToLong() / factor)
}

/**
 * Format a raw balance string for display when the field is **not** focused:
 * locale grouping and the currency's fixed fraction digits (USD `1,000.00`,
 * IDR `15.000`). The symbol stays a separate visual prefix.
 */
fun formatBalanceForDisplay(balance: String, code: String): String {
    val value = balance.toDoubleOrNull() ?: 0.0
    return currencyConfig(code).numberFormat.format(value)
}

/**
 * The smallest `String` rendering of a `Double` the way the Vite reference's
 * `String(number)` does: `17920.0` → `"17920"`, `1.0` → `"1"`, `179.2` →
 * `"179.2"`. Stored balance strings must compare like the Vite ones, so whole
 * amounts never carry a trailing `.0`.
 *
 * The range check is not redundant with the equality check: `toLong()`
 * saturates at [Long.MAX_VALUE] for anything at or above 2^63, and that
 * saturated value rounds back to 2^63 — so `2^63` alone would pass the equality
 * test and print `…807` for `…808`.
 */
private fun jsNumber(x: Double): String =
    if (x.isFinite() && x >= -LONG_CEILING && x < LONG_CEILING && x == x.toLong().toDouble()) {
        x.toLong().toString()
    } else {
        x.toString()
    }

/** 2^63 as a `Double`: the exclusive upper / inclusive lower bound of exact `Long` conversion. */
private const val LONG_CEILING = 9.223372036854776E18

/**
 * Keep raw user input valid for the selected currency while editing (Vite
 * `sanitizeBalanceInput`).
 *
 * Paste is the case that matters: a copied `1,000.00` (USD) or `15.000` (IDR)
 * is the app's *own* formatted output, so the locale's grouping/decimal
 * separators are resolved and stripped first and must never be read as digits.
 * Otherwise `1,000.00` collapses to `1` (it stopped at the group comma) and an
 * id-ID decimal comma `1,50` (= 1.50) explodes to `150`.
 *
 * A balance is non-negative: a minus sign anywhere makes the amount ambiguous,
 * so it is rejected rather than dropped (which would silently flip the value).
 * Malformed grouping/decimal syntax is rejected too — returns `""`.
 */
fun sanitizeBalanceInput(raw: String, code: String): String {
    val config = currencyConfig(code)
    if (raw.any { it == '-' || it == '\u2212' }) return ""
    // Drop a leading label a paste may carry ("Rp ", "$"). Stripped from the
    // front only, so punctuation between digits (e.g. "12:30") is never merged
    // into a larger number; a leading "." is kept so a pasted ".50" stays 0.50
    // instead of collapsing to 50 (see validateNumericSeparators).
    var value = raw.replaceFirst(Regex("^[^0-9.]+"), "")
    if (!validateNumericSeparators(value, config)) return ""
    if (config.groupSeparator.isNotEmpty()) {
        value = value.split(config.groupSeparator).joinToString("")
    }
    if (config.decimalSeparator.isNotEmpty() && config.decimalSeparator != ".") {
        value = value.split(config.decimalSeparator).joinToString(".")
    }
    val trimmed =
        if (config.maxDecimals == 0) Regex("^\\d*").find(value)?.value
        else Regex("^\\d*\\.?\\d{0,${config.maxDecimals}}").find(value)?.value
    // A bare separator (".") matches the precision regex but is not a number.
    if (trimmed.isNullOrBlank() || trimmed.none { it.isDigit() }) return ""
    // A trailing separator ("12.") is kept on purpose: it is the keystroke the
    // user just typed, and stripping it would swallow the dot before the first
    // fraction digit arrives ("12." → "12" → "125"). It parses as a whole number.
    // Past the currency's safe ceiling `Double` cannot represent it (it would
    // overflow to Infinity and take the derived token count with it), so
    // reject rather than render the symbol for infinity.
    val amount = trimmed.toDoubleOrNull() ?: return ""
    if (!(amount <= maxSafeBalance(code))) return ""
    return trimmed
}

/**
 * Validate that the locale's grouping and decimal separators are used
 * correctly, so a malformed paste is rejected instead of being silently
 * re-interpreted. Group separators must separate groups of exactly three
 * digits (except the most-significant group), must not be leading/trailing,
 * and must not appear after a decimal separator. The fractional part, if any,
 * must not exceed the currency's allowed decimal places.
 */
private fun validateNumericSeparators(raw: String, config: CurrencyConfig): Boolean {
    val group = config.groupSeparator
    val decimal = config.decimalSeparator
    if (group.isEmpty() && decimal.isEmpty()) return true
    val parts = if (decimal.isNotEmpty()) raw.split(decimal) else listOf(raw)
    if (decimal.isNotEmpty() && parts.size > 2) return false
    val integerPart = parts[0]
    val fractionalPart = parts.getOrNull(1)
    if (fractionalPart != null) {
        if (config.maxDecimals == 0 || fractionalPart.length > config.maxDecimals) return false
        if (group.isNotEmpty() && fractionalPart.contains(group)) return false
    }
    // Without a group separator the integer part must still be a plain digit
    // run; otherwise a malformed paste like `12a.345` silently truncates. An
    // empty integer part is allowed only when a fractional part follows, so a
    // pasted `.50` is read as 0.50 rather than rejected.
    if (group.isEmpty() || !integerPart.contains(group)) {
        if (fractionalPart != null && integerPart.isEmpty()) return true
        return Regex("^\\d+$").matches(integerPart)
    }
    val segments = integerPart.split(group)
    // Most-significant group: 1-3 digits; every following group: exactly 3.
    if (!Regex("^\\d{1,3}$").matches(segments.first())) return false
    return segments.drop(1).all { Regex("^\\d{3}$").matches(it) }
}

/**
 * Locale constants read from [NumberFormat] itself rather than assumed. Needed
 * because the display side *renders* with these separators and the input side
 * must be able to *re-read* the same string: strip the group mark, fold the
 * decimal mark to `.` (the only separator the precision regex understands),
 * and only then validate.
 */
private object NumberSeparators {
    private val cache = HashMap<String, Pair<String, String>>()

    private fun forConfig(config: CurrencyConfig): Pair<String, String> =
        synchronized(cache) {
            cache.getOrPut(config.code) {
                // Both marks are read from the formatter's own symbols rather
                // than sliced out of a formatted sample: a formatted sample
                // cannot report "this locale does not group" (its leading digits
                // would be mistaken for a separator), depends on the sign and
                // digit shape of the probe value, and breaks for non-Latin
                // digits. A formatter that never groups has no group mark to
                // re-read from a paste either, so it reports none.
                val nf = NumberFormat.getInstance(config.numberLocale) as DecimalFormat
                val symbols = nf.decimalFormatSymbols
                val group =
                    if (nf.isGroupingUsed && nf.groupingSize > 0) {
                        symbols.groupingSeparator.toString()
                    } else {
                        ""
                    }
                group to symbols.decimalSeparator.toString()
            }
        }

    fun group(config: CurrencyConfig): String = forConfig(config).first
    fun decimal(config: CurrencyConfig): String = forConfig(config).second
}

private object NumberFormatCache {
    private val cache = HashMap<String, NumberFormat>()

    /**
     * A `NumberFormat` is mutable and not thread-safe, so the cached instance
     * is never handed out: callers get a clone. The clone keeps the pattern,
     * symbols and fraction digits configured below, but its internal
     * `DigitList`/`FieldPosition` scratch state belongs to that one caller.
     * Mutating the cached original instead would corrupt it for every later
     * reader.
     */
    fun get(config: CurrencyConfig): NumberFormat =
        synchronized(cache) {
            cache.getOrPut(config.code) {
                val nf = NumberFormat.getInstance(config.numberLocale)
                nf.isGroupingUsed = true
                nf.maximumFractionDigits = config.maxDecimals
                nf.minimumFractionDigits = config.maxDecimals
                nf
            }
        }.clone() as NumberFormat
}
