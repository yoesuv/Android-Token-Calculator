package com.yoesuv.tokencalculator.data

import android.content.Context
import com.yoesuv.tokencalculator.domain.Catalog
import com.yoesuv.tokencalculator.domain.buildCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Part 06 — the offline-first half of the catalog: a snapshot of the endpoint's
 * own response, shipped in the APK as the single source of truth at
 * `assets/initial-model.json`.
 *
 * [com.yoesuv.tokencalculator.ui.ModelSelectionStore] publishes this *first* so
 * the calculator paints real models on the very first frame instead of waiting
 * up to `CatalogContract.REQUEST_TIMEOUT_MS` for App Check + the `GET`, and it
 * stays on screen as the fallback when that request fails (no network, App
 * Check rejected, API down). The live response replaces it on success.
 *
 * The read is `Dispatchers.IO`: the asset is ~27 KB of JSON, and both the read
 * and the JSON walk would otherwise be frame work on the main thread. Parsing
 * goes through [parseCatalogRows] and [buildCatalog] — the same path as the
 * network body — so a malformed snapshot fails here in exactly the way a bad
 * response would.
 */
class BundledCatalogSource(private val context: Context) {

    /**
     * @throws java.io.IOException when the asset is missing or unreadable.
     * @throws com.yoesuv.tokencalculator.domain.CatalogParseException when the
     * snapshot does not satisfy the catalog contract.
     */
    suspend fun load(): Catalog = withContext(Dispatchers.IO) {
        val body = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        buildCatalog(parseCatalogRows(body))
    }

    companion object {
        /** Asset file name — the one editable snapshot; update it when shipping newer offline data. */
        const val ASSET_NAME = "initial-model.json"
    }
}
