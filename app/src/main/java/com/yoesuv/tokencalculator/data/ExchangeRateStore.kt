package com.yoesuv.tokencalculator.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.yoesuv.tokencalculator.domain.ExchangeRates
import com.yoesuv.tokencalculator.domain.isSupportedCurrency
import com.yoesuv.tokencalculator.domain.isUsableRate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Part 03 — persist the last successful catalog rate table across launches
 * (Vite `localStorage` key `exchangeRates`, ported to DataStore).
 *
 * Rates are a display refinement: every failure degrades to the registry
 * fallbacks, never a visible error.
 */
private val Context.exchangeRatesPreferences by preferencesDataStore(name = "exchange_rates")

object ExchangeRateStore {
    private const val KEY_PREFIX = "rate."
    private fun rateKey(code: String) = doublePreferencesKey(KEY_PREFIX + code)

    /**
     * Read the persisted rate table. Returns an empty table when nothing is
     * stored or the store cannot be read — a stale entry must degrade to the
     * registry defaults, not throw during the first render.
     *
     * Unknown codes are dropped on read as well as on write: keys are plain
     * strings, so a cached `EUR` would read as present and then crash the
     * registry lookup. Rates outside the usable window are dropped too, so a
     * table poisoned by an earlier malformed response heals itself on the
     * next read instead of persisting the garbage.
     */
    suspend fun readPersistedRates(context: Context): ExchangeRates =
        try {
            val prefs = context.exchangeRatesPreferences.data.first()
            val rates = LinkedHashMap<String, Double>()
            for ((key, value) in prefs.asMap()) {
                val code = key.name
                if (!code.startsWith(KEY_PREFIX)) continue
                val currency = code.removePrefix(KEY_PREFIX)
                if (currency == "USD" || !isSupportedCurrency(currency)) continue
                val doubleValue = value as? Double ?: continue
                if (!isUsableRate(currency, doubleValue)) continue
                rates[currency] = doubleValue
            }
            rates
        } catch (e: CancellationException) {
            // Cancellation is not a storage failure: rethrow so structured
            // concurrency sees it, instead of degrading to an empty table.
            throw e
        } catch (e: Exception) {
            // Storage unavailable or corrupt: fall back to the registry defaults.
            emptyMap()
        }

    /**
     * Persist a rate table for the next visit. Skips an empty table so a
     * catalog that publishes no usable `currency` field cannot wipe a good
     * cached rate, and stays silent on I/O errors — nothing else depends on
     * the cache.
     */
    suspend fun persistRates(context: Context, rates: ExchangeRates) {
        if (rates.isEmpty()) return
        try {
            context.exchangeRatesPreferences.edit { prefs ->
                // Full replace: stale codes from an older table must not linger.
                for ((key, value) in prefs.asMap()) {
                    if (key.name.startsWith(KEY_PREFIX)) prefs.remove(key)
                }
                for ((code, value) in rates) {
                    prefs[rateKey(code)] = value
                }
            }
        } catch (e: CancellationException) {
            // Cancellation is not an I/O failure: rethrow rather than
            // reporting success for a write that never happened.
            throw e
        } catch (e: Exception) {
            // Keep the in-memory rate table; nothing else depends on the cache.
        }
    }
}
