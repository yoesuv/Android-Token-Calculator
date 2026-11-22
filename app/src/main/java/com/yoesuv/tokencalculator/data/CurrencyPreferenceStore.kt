package com.yoesuv.tokencalculator.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yoesuv.tokencalculator.domain.isSupportedCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Part 03 — the selected display currency, persisted across sessions
 * (Vite `localStorage` key `currency`, ported to DataStore).
 *
 * Read returns `null` when nothing is stored or the stored value is no
 * longer a supported code — the caller falls back to the default (IDR)
 * rather than surfacing a stale/hand-edited value.
 */
private val Context.calculatorPreferences by preferencesDataStore(name = "calculator_preferences")

object CurrencyPreferenceStore {
    private val currencyKey = stringPreferencesKey("currency")

    /** The persisted currency code, or `null` when absent/unsupported. */
    fun currency(context: Context): Flow<String?> =
        context.calculatorPreferences.data.map { prefs ->
            val stored = prefs[currencyKey]
            if (stored != null && isSupportedCurrency(stored)) stored else null
        }

    /** Persist the user's choice. Only called on explicit user action. */
    suspend fun setCurrency(context: Context, code: String) {
        // Fail fast at the write site: the read path filters unsupported
        // codes out, so persisting one would be silently masked as `null` on
        // the next launch instead of surfacing the bug here.
        require(isSupportedCurrency(code)) { "Unsupported currency: $code" }
        context.calculatorPreferences.edit { prefs -> prefs[currencyKey] = code }
    }
}
