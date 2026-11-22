package com.yoesuv.tokencalculator.domain

/**
 * Part 03 — extracting the live FX rate table from the catalog response
 * (Vite `ratesFromEntry` + `exchangeRatesFromRows`, ported from
 * `src/lib/modelCatalog.ts`).
 *
 * The API row shape arrives with the real catalog in Part 04; the extractor
 * takes the plain field the response carries — one entry of a row's
 * `currency` array is a single-key map of ISO 4217 code to units per 1 USD,
 * e.g. `{ IDR: 15000 }` for `1 USD = 15000 IDR`. Persisting the last
 * successful table lives in the data layer (DataStore), not here.
 */

/**
 * Collect the FX figures out of one row's `currency` array. Defensive by
 * design: the code must be a supported currency (USD entries are ignored —
 * USD is the table's definition, never a figure an API row may publish), and
 * the value must pass [isUsableRate] — which itself rejects unsupported
 * codes, so no separate `isSupportedCurrency` check is needed here. A
 * malformed FX field must not invalidate otherwise valid model data, so every
 * bad entry is dropped silently.
 */
fun ratesFromEntry(entry: Map<String, Double?>): Map<String, Double> {
    val rates = LinkedHashMap<String, Double>()
    for ((code, value) in entry) {
        if (code == "USD" || !isUsableRate(code, value)) continue
        value?.let { rates[code] = it }
    }
    return rates
}

/**
 * The scan that finds the rate: most rows publish no `currency` field, so the
 * table is collected across **all** rows (not the first one), and per
 * supported currency the **first usable** figure wins — later rows never
 * override the one already found.
 *
 * [rows] is one entry per catalog row's `currency` entries; a row without the
 * field contributes an empty map.
 */
fun exchangeRatesFromRows(rows: List<Map<String, Double?>>): ExchangeRates {
    val rates = LinkedHashMap<String, Double>()
    for (row in rows) {
        for ((code, value) in ratesFromEntry(row)) {
            if (rates[code] == null) rates[code] = value
        }
    }
    return rates
}
