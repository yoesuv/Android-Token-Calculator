package com.yoesuv.tokencalculator.domain

import com.yoesuv.tokencalculator.BuildConfig
import java.util.Locale

/**
 * Part 04 — the catalog contract: the API row shape, its validation, the
 * exchange-rate derivation, and the display fields the UI derives from it.
 * Kotlin port of the Vite reference `src/lib/modelCatalog.ts`, kept free of
 * transport concerns (Firebase/HTTP live in `data/CatalogRepository.kt`) so
 * these rules can be exercised on their own.
 */
object CatalogContract {
    /**
     * The catalog endpoint (Vite `VITE_AI_MODELS_URL` → Android
     * `BuildConfig.AI_MODELS_URL`).
     */
    const val AI_MODELS_URL: String = BuildConfig.AI_MODELS_URL

    /**
     * Shared ceiling for both legs of a catalog load: App Check token
     * acquisition and the catalog `GET` itself. A single value keeps the two
     * from drifting and gives the retry UI one predictable wait, whichever
     * stage stalls.
     */
    const val REQUEST_TIMEOUT_MS = 30_000L

    /**
     * Compare limit — one primary slot plus four compare slots. The picker's
     * selection cap and the balance section's slot count both read this
     * constant, so the two sections cannot drift apart again.
     */
    const val MAX_SELECTED = 5
}

/** Firestore timestamp shape returned by the API (`released` and `cutoff`). */
data class ApiTimestamp(val _seconds: Double, val _nanoseconds: Double)

/**
 * One entry of a row's `currency` array: a map of ISO 4217 code to that
 * currency's units per 1 USD, e.g. `{"IDR": 15000}` for `1 USD = 15000 IDR`.
 * The API models it as an array so a row can publish several codes at once.
 */
typealias ApiCurrencyEntry = Map<String, Any?>

/**
 * Model catalog entry as returned by the API. Prices are US cents per 1M
 * tokens. `input`/`output` are required (validation enforces it); `cache` is
 * the cache *read* rate and may be absent when the provider publishes none.
 * `currency` is the FX figure for those prices and is optional — most rows
 * publish `null`/omit it, so the rate is collected across the whole response
 * (see [CatalogParser.exchangeRatesFromRows]) rather than read off one model.
 */
data class ApiModel(
    val id: String,
    val name: String,
    /** US cents per 1M tokens; required, non-negative. */
    val input: Double,
    /** US cents per 1M tokens; required, non-negative. */
    val output: Double,
    /** Cache-read rate in US cents per 1M; absent = free cache reads by policy. */
    val cache: Double? = null,
    /** Context window, tokens. */
    val context: Double,
    /** Optional max output, tokens. */
    val max: Double? = null,
    val modalities: List<String> = emptyList(),
    val cutoff: ApiTimestamp? = null,
    val released: ApiTimestamp? = null,
    val currency: List<ApiCurrencyEntry>? = null,
    /** Free-form marketing blurb; optional and unvalidated (null when absent). */
    val description: String? = null,
)

/**
 * A validated catalog load: the rows plus the app-wide FX table derived from
 * them. The rate is returned alongside the models because a response may
 * carry no usable `currency` at all, and the caller has to distinguish
 * "published nothing" (keep the cache/default) from "published 0" (never
 * possible here — non-positive rates are dropped).
 */
data class Catalog(val models: List<CatalogModel>, val rates: ExchangeRates)

/**
 * API row + the display fields the UI derives from `name`. Implements
 * [PricedModel] so the Part 02 coverage math consumes real rows directly.
 */
data class CatalogModel(
    val id: String,
    val name: String,
    /** US cents per 1M tokens. */
    val input: Double,
    /** US cents per 1M tokens. */
    val output: Double,
    /** Cache-read rate, or null when the provider publishes none. */
    val cache: Double?,
    /** Context window, tokens. */
    val context: Double,
    /** Optional max output, tokens. */
    val max: Double?,
    val modalities: List<String>,
    val cutoff: ApiTimestamp?,
    val released: ApiTimestamp?,
    /** Prettified slug for headlines: `kimi-k3` → `Kimi K3`. */
    val displayName: String,
    /** Original API name, e.g. `moonshotai/kimi-k3`. */
    val fullName: String,
    /** Namespace before the slash (`moonshotai`), or `other` when the API omits it. */
    val provider: String,
    /**
     * Provider-supplied prose blurb (may contain newlines). Optional: null when
     * the row omits it or publishes a blank string. Not used by any price or
     * coverage math — display only.
     */
    val description: String? = null,
) : PricedModel {
    override val inputCentsPerMillion: Double? get() = input
    override val outputCentsPerMillion: Double? get() = output
    override val cacheCentsPerMillion: Double? get() = cache
}

/**
 * A published rate must be a finite, non-negative number of US cents per 1M
 * tokens. `0` is legal — a genuinely free rate; `null`, `NaN`, negatives, and
 * strings are not.
 */
private fun isRate(value: Any?): Boolean =
    value is Number && value.toDouble().isFinite() && value.toDouble() >= 0

/**
 * A published `max` must be a *positive* number of tokens. Unlike a price,
 * where `0` is a real free rate, a max-output of `0` describes a model that
 * can emit nothing — a broken row, not a cheap one. Kept separate from
 * [isRate] so the price columns keep accepting their legitimate zero.
 */
private fun isPositiveAmount(value: Any?): Boolean =
    value is Number && value.toDouble().isFinite() && value.toDouble() > 0

/** Cache is the one optional rate: no cache rate means free cache reads by policy. */
private fun isOptionalRate(value: Any?): Boolean = value == null || isRate(value)

/**
 * Validate a raw response into usable rows (Vite `validateCatalogRows`).
 *
 * Identity first: a malformed row would crash the mapping, and duplicate ids
 * collide as Compose keys and as shared selection entries. Then
 * `input`/`output`: every estimate multiplies them, and an unknown rate would
 * blend as free and quietly inflate "Estimated coverage" — so one bad price
 * rejects the whole response and the UI falls to its retry path. That is
 * deliberate: the catalog guarantees these columns, so a violation means the
 * data is not trustworthy.
 *
 * `currency` is *not* checked here. It is an optional refinement, not a
 * price: a malformed entry is dropped by the rate scan and the app keeps
 * working on the registry's default rate, which is strictly better than
 * rejecting an otherwise valid catalog over an FX figure.
 *
 * @throws CatalogParseException with the Vite-matching message when the
 * response is unusable.
 */
fun validateCatalogRows(data: Any?): List<ApiModel> {
    val rows = data as? List<*>
    if (rows == null) {
        throw CatalogParseException("The models API returned an unexpected response shape.")
    }
    val seen = HashSet<String>()
    for (row in rows) {
        val map = row as? Map<*, *> ?: run {
            throw CatalogParseException("The models API returned an invalid catalog entry.")
        }
        val id = map["id"]
        val name = map["name"]
        if (
            id !is String || id.isBlank() ||
            !isUsableName(name) ||
            id in seen
        ) {
            throw CatalogParseException("The models API returned an invalid catalog entry.")
        }
        if (!isRate(map["input"]) || !isRate(map["output"]) || !isOptionalRate(map["cache"])) {
            throw CatalogParseException(
                "The models API returned an invalid price for $name.",
            )
        }
        val context = map["context"] as? Number
        val max = map["max"]
        val modalities = map["modalities"]
        if (
            context == null || !context.toDouble().isFinite() || context.toDouble() <= 0 ||
            !(max == null || isPositiveAmount(max)) ||
            modalities !is List<*> || modalities.any { it !is String }
        ) {
            throw CatalogParseException(
                "The models API returned an invalid catalog entry for $name.",
            )
        }
        if (!isTimestampOrNull(map["cutoff"]) || !isTimestampOrNull(map["released"])) {
            throw CatalogParseException(
                "The models API returned an invalid catalog entry for $name.",
            )
        }
        seen.add(id)
    }
    // A raw row is a plain map, never an `ApiModel`: the JS port could return
    // the parsed objects as-is, but a Kotlin `Map` only satisfies the generic
    // cast by erasure — the first property access in `toCatalogModel` would
    // throw ClassCastException. Materialize the typed rows here, right after
    // validation, so callers receive real objects.
    return rows.map { row -> apiModelFrom(row as Map<*, *>) }
}

/**
 * Build the typed [ApiModel] from an already-validated row map. The shape
 * checks ran in [validateCatalogRows]; only the conversions happen here.
 */
private fun apiModelFrom(map: Map<*, *>): ApiModel {
    fun num(key: String): Double? = (map[key] as? Number)?.toDouble()
    fun timestamp(value: Any?): ApiTimestamp? {
        val ts = value as? Map<*, *> ?: return null
        val seconds = (ts["_seconds"] as? Number)?.toDouble() ?: return null
        val nanos = (ts["_nanoseconds"] as? Number)?.toDouble() ?: return null
        return ApiTimestamp(seconds, nanos)
    }
    @Suppress("UNCHECKED_CAST")
    return ApiModel(
        id = map["id"] as String,
        name = map["name"] as String,
        input = num("input")!!, // validated non-negative finite
        output = num("output")!!, // validated non-negative finite
        cache = num("cache"),
        context = num("context")!!, // validated finite
        max = num("max"),
        modalities = (map["modalities"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        cutoff = timestamp(map["cutoff"]),
        released = timestamp(map["released"]),
        currency = (map["currency"] as? List<*>)
            ?.filterIsInstance<Map<String, Any?>>()
            ?.ifEmpty { null },
        // Optional and unvalidated: a non-string value degrades to null rather
        // than rejecting a row whose prices and identity are fine.
        description = normalizeDescription(map["description"]),
    )
}

/**
 * Runs of whitespace inside an API blurb. The catalog hard-wraps its prose at
 * a column ("…open weights\n models on all seven…"), which would otherwise
 * break one sentence over several ragged lines and leave a stray leading
 * space.
 */
private val DESCRIPTION_WHITESPACE_RUN = Regex("\\s+")

/**
 * One place for the description's display rules: a non-string, blank or
 * whitespace-only value is "not published" (`null`), and an accepted string is
 * trimmed and has its hard wraps collapsed to single spaces.
 *
 * Normalizing here — not in the composable that renders it — means the work
 * happens once per catalog row instead of once per recomposition, and leaves
 * exactly one definition of "blank" for the UI and the tests to agree on. The
 * mapper has already dropped rows whose prices or identity are invalid, so a
 * bad description never costs the app a model.
 */
private fun normalizeDescription(value: Any?): String? =
    (value as? String)
        ?.replace(DESCRIPTION_WHITESPACE_RUN, " ")
        ?.trim()
        ?.ifEmpty { null }

/**
 * A usable identity: non-blank, and when the API splits it as
 * `provider/slug`, the slug past the slash must be non-blank too. A blank
 * `name` sorts to row 0 of the display order and would become a blank,
 * still-selectable default primary; a `provider/` with no slug strips to an
 * empty display name the same way.
 */
private fun isUsableName(name: Any?): Boolean =
    name is String && displaySlug(name).isNotEmpty()

/**
 * Separators between slug words (`kimi-k3`, `kimi_k3` → `kimi k3`). Hoisted so
 * the mapping over the whole catalog does not allocate one regex per model.
 */
private val SEPARATOR_REGEX = Regex("[-_]+")

/** Matches the first character of each word, used to title-case a slug. */
private val WORD_INITIAL_REGEX = Regex("\\b\\w")

/** Extract the display slug from an API name and normalize it for rendering. */
private fun displaySlug(name: String): String {
    val slash = name.indexOf('/')
    val after = if (slash >= 0) name.substring(slash + 1) else name
    return after
        .trim { it == '/' }
        .trim()
        .replace(SEPARATOR_REGEX, " ")
        .trim()
}

/** A Firestore-style timestamp, or an explicit null for unknown dates. */
private fun isTimestampOrNull(value: Any?): Boolean {
    if (value == null) return true
    val map = value as? Map<*, *> ?: return false
    val seconds = map["_seconds"] as? Number ?: return false
    val nanos = map["_nanoseconds"] as? Number ?: return false
    return seconds.toDouble().isFinite() && nanos.toDouble().isFinite()
}

/**
 * `moonshotai/kimi-k3` → provider `moonshotai`, display name `Kimi K3`, full
 * name kept for search and subtitles. `ApiModel.id` is an opaque document id,
 * so `fullName` — never `id` — is what the UI shows as the second line. Stray
 * slashes around the slug (`/kimi-k3/`) are API noise and stripped; the
 * original name still reaches search through `fullName`.
 */
fun toCatalogModel(model: ApiModel): CatalogModel {
    val separator = model.name.indexOf('/')
    val provider = if (separator > 0) model.name.substring(0, separator) else "other"
    val slug = displaySlug(model.name)
    // Locale.ROOT: display names must read the same on every device — the
    // Turkish-locale `i` → `İ` rule would otherwise rename the same model.
    val displayName = slug.replace(WORD_INITIAL_REGEX) { it.value.uppercase(Locale.ROOT) }
    return CatalogModel(
        id = model.id,
        name = model.name,
        input = model.input,
        output = model.output,
        cache = model.cache,
        context = model.context,
        max = model.max,
        modalities = model.modalities,
        cutoff = model.cutoff,
        released = model.released,
        displayName = displayName,
        fullName = model.name,
        provider = provider,
        description = model.description,
    )
}

/**
 * Map the response to catalog rows, preserving the response's own order. Pass
 * the result through [sortForDisplay] for anything the user sees.
 */
fun toCatalogModels(models: List<ApiModel>): List<CatalogModel> = models.map(::toCatalogModel)

/**
 * Display order for the picker grid and the slot "add" picks: alphabetical by
 * full API name, the order the catalog had before the sections were synced.
 * Sorts `fullName`, not `displayName` — `Kimi K3` and `kimi-k3` do not order
 * the same way, and the previous list keyed off the API name.
 *
 * Row 0 is also the default primary model, so the PRIMARY MODEL slot and the
 * first card in the grid are the same model.
 */
fun sortForDisplay(models: List<CatalogModel>): List<CatalogModel> =
    models.sortedWith(compareBy(DISPLAY_ORDER) { it.fullName })

private val DISPLAY_ORDER = java.text.Collator.getInstance(java.util.Locale.ROOT)

/**
 * Collect the FX figures out of one row's `currency` entry. Defensive by
 * design: the field is unvalidated (`validateCatalogRows` deliberately
 * ignores it), so anything unexpected is skipped instead of throwing.
 *
 * Entries are single-key maps (`[{"IDR": 15000}]`); a multi-key map is still
 * read key by key, because that shape costs nothing to accept. A
 * non-positive, NaN, or infinite value is dropped — a `0` rate would silently
 * turn every converted price into free, which is the exact failure the
 * coverage guard spends its whole existence on — and so is a wildly
 * out-of-range one: [isUsableRate] keeps the figure within the currency's
 * plausible magnitude (an absurd rate poisons prices and coverage just the
 * same, then persists).
 */
private fun ratesFromEntry(entry: Any?): List<Pair<String, Double>> {
    val collected = ArrayList<Pair<String, Double>>()
    val map = entry as? Map<*, *> ?: return collected
    for ((codeObj, valueObj) in map) {
        val code = codeObj as? String ?: continue
        val value = (valueObj as? Number)?.toDouble() ?: continue
        // Only codes the registry knows, and never USD: it is the base of the
        // table, so a stray `{ USD: 0.9 }` would rescale every other currency
        // off a non-1 base.
        if (!isSupportedCurrency(code) || code == "USD") continue
        if (!isUsableRate(code, value)) continue
        collected.add(code to value)
    }
    return collected
}

/**
 * Build the app-wide rate table from the whole catalog response.
 *
 * The rate is global, not per model: it converts USD prices into the display
 * currency for the balance, the coverage, and every price line at once, so it
 * is collected across the array instead of read off the first row. Most rows
 * publish `currency: null`, so a scan — not `rows[0]` — is what finds the
 * rate, and a later row that only carries `EUR` still contributes it.
 *
 * First usable wins per code: the API repeats the figure across rows, and
 * without a tie-break one stale duplicate further down would overwrite the
 * fresher value at the top.
 */
fun exchangeRatesFromRows(rows: List<*>): ExchangeRates {
    val rates = LinkedHashMap<String, Double>()
    for (row in rows) {
        val field = (row as? Map<*, *>)?.get("currency") ?: continue
        if (field !is List<*>) continue
        for (entry in field) {
            for ((code, value) in ratesFromEntry(entry)) {
                if (code !in rates) rates[code] = value
            }
        }
    }
    return rates
}

/**
 * Build a validated catalog from a raw response: validate the rows, derive
 * the FX table, and map to the display model. [rates] are collected over the
 * raw maps because `currency` is deliberately not validated.
 */
fun buildCatalog(rawRows: List<Any?>): Catalog {
    val apiModels = validateCatalogRows(rawRows)
    val rates = exchangeRatesFromRows(rawRows)
    return Catalog(
        models = sortForDisplay(toCatalogModels(apiModels)),
        rates = rates,
    )
}

/**
 * A rejected catalog response (message is already human-readable).
 *
 * @param cause the underlying failure, when there is one (e.g. the
 *   `SerializationException` behind an unparsable body) — kept so a non-fatal
 *   report carries a real stack trace instead of only the summary message.
 */
class CatalogParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
