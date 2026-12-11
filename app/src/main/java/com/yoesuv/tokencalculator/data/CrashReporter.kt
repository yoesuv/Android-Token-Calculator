package com.yoesuv.tokencalculator.data

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yoesuv.tokencalculator.domain.CatalogParseException

/**
 * Part 07 — non-fatal crash reporting for the catalog pipeline.
 *
 * Crashlytics records uncaught exceptions on its own; every catalog failure is
 * a *handled* one (the retry card, the bundled-snapshot fallback), so it only
 * reaches the dashboard through [recordIfActionable]. The filter matters as much
 * as the report: reporting every failed fetch would bury real defects under the
 * user's connectivity, so only the failures the client cannot explain away are
 * reported — see [CatalogRequestException.reportable], and the endpoint/client
 * contract drift a [CatalogParseException] represents.
 */
object CrashReporter {

    private const val TAG = "CrashReporter"

    /**
     * Crashlytics custom keys are app-global and outlive the event they were set
     * for, so every key this object writes is namespaced to keep it from
     * colliding with (or being mistaken for) another feature's keys.
     */
    private const val DIAGNOSTIC_PREFIX = "catalog_"

    /** Name of the catalog source that produced a report (`live`, `bundled`). */
    private const val KEY_SOURCE = DIAGNOSTIC_PREFIX + "source"

    /**
     * Record [e] as a non-fatal when it is actionable, tagged with the catalog
     * [source] it came from.
     *
     * Never throws: a reporting failure must not turn a handled error into a
     * crash, which is also why the Firebase-configured guard comes first —
     * Crashlytics throws `IllegalStateException` when Firebase never came up
     * (missing `app/.env` config), the exact case the retry card already
     * explains in words the user can act on.
     */
    fun recordIfActionable(e: Exception, source: String) {
        if (!isActionable(e)) return
        if (!FirebaseConfig.isFirebaseConfigured()) {
            Log.w(TAG, "Firebase is not configured; dropping the $source non-fatal", e)
            return
        }
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey(KEY_SOURCE, source)
            (e as? CatalogRequestException)?.diagnostics?.forEach { (key, value) ->
                crashlytics.setCustomKey(DIAGNOSTIC_PREFIX + key, value)
            }
            // The wrapper's message is human-readable on purpose; the chained
            // cause is what makes the report answer "why" as well as "what".
            crashlytics.recordException(e)
        }.onFailure {
            Log.w(TAG, "Non-fatal report for $source failed", it)
        }
    }

    /**
     * A transport failure classifies itself ([CatalogRequestException.reportable]);
     * a rejected payload is always actionable, because it means the endpoint's
     * contract and the shipped client have drifted apart. Everything else —
     * an unreadable asset, a cancelled coroutine — stays out of the dashboard.
     */
    internal fun isActionable(e: Throwable): Boolean = when (e) {
        is CatalogRequestException -> e.reportable
        is CatalogParseException -> true
        else -> false
    }
}
