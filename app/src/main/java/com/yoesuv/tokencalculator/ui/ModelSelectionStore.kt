package com.yoesuv.tokencalculator.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.data.CatalogRepository
import com.yoesuv.tokencalculator.data.ExchangeRateStore
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.ExchangeRates
import com.yoesuv.tokencalculator.domain.ModelSelectionReducer
import com.yoesuv.tokencalculator.domain.PriceKind
import com.yoesuv.tokencalculator.domain.PriceOverrideMap
import com.yoesuv.tokencalculator.domain.SelectionAction
import com.yoesuv.tokencalculator.domain.SelectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Catalog load state (Vite `SelectionStatus = 'loading' or 'ready' or 'error'`). */
enum class SelectionStatus { Loading, Ready, Error }

/**
 * Shared selection store — Kotlin port of the Vite `ModelSelectionProvider`
 * (`src/lib/ModelSelectionProvider.tsx`). Owns the model catalog fetch and the
 * models being compared, so the calculator's picker and the add-models screen
 * read the same state: a pick in one is instantly reflected in the other, and
 * the catalog loads once.
 *
 * One instance is created at the app root (`App`) and passed down through
 * [com.yoesuv.tokencalculator.navigation.AppNavHost] into both screens — the
 * Android counterpart of the React context. The pure [ModelSelectionReducer]
 * keeps selection logic framework-free; this class owns the fetch loop, the
 * FX-rate cache, and the notice auto-dismiss timer.
 */
class ModelSelectionStore(application: Application) : AndroidViewModel(application) {

    /** Catalog as loaded, before session-only price overrides merge (Part 05). */
    private var catalog: List<CatalogModel> = emptyList()

    private val repository = CatalogRepository()

    private val _selection = MutableStateFlow(SelectionState())
    val selection: StateFlow<SelectionState> = _selection.asStateFlow()

    private val _catalogState = MutableStateFlow<List<CatalogModel>>(emptyList())
    val catalogState: StateFlow<List<CatalogModel>> = _catalogState.asStateFlow()

    /**
     * App-wide FX table (units per 1 USD), seeded from the last successful
     * load (Vite `readPersistedRates`) so the first paint already prices in
     * the catalog's own rate instead of the registry default (see
     * `domain/Pricing.kt`). The calculator screen forwards this into its
     * ViewModel's `onCatalogRatesLoaded` hook.
     */
    private val _ratesState = MutableStateFlow<ExchangeRates>(emptyMap())
    val ratesState: StateFlow<ExchangeRates> = _ratesState.asStateFlow()

    private val _statusState = MutableStateFlow(SelectionStatus.Loading)
    val statusState: StateFlow<SelectionStatus> = _statusState.asStateFlow()

    private val _errorMessageState = MutableStateFlow("")
    val errorMessageState: StateFlow<String> = _errorMessageState.asStateFlow()

    /** Bumped by the retry button to re-run the fetch loop (Vite `reloadKey`). */
    private val _reloadKey = MutableStateFlow(0)

    /**
     * Session-only price edits from the details sheet (Vite `priceOverrides`).
     * In-memory on purpose: a process restart discards them and the API
     * prices come back (Part 05 — never persisted to DataStore).
     */
    private val _priceOverrides = MutableStateFlow<PriceOverrideMap>(emptyMap())
    val priceOverrides: StateFlow<PriceOverrideMap> = _priceOverrides.asStateFlow()

    /**
     * Set once a non-empty catalog has loaded, so "retry" after the user
     * emptied the selection does not resurrect a model they deliberately
     * removed (Vite `defaultedRef`).
     */
    private var defaulted = false

    init {
        val context = getApplication<Application>()
        // Seed rates from the persisted cache before the fetch lands (Vite
        // seeds state from readPersistedRates synchronously; DataStore is
        // async, so the seed lands a moment later — an empty result keeps the
        // registry fallbacks).
        //
        // This read runs concurrently with the fetch loop below. DataStore is
        // main-safe and suspends rather than blocking, so the fetch can finish
        // first; the emptiness guard stops an older persisted table from
        // overwriting the live rates that fetch just published.
        viewModelScope.launch {
            val persisted = ExchangeRateStore.readPersistedRates(context)
            // Only seed a still-empty table: this read races the fetch loop
            // below, and a fetch that already published live rates must not be
            // clobbered by the older persisted snapshot.
            if (persisted.isNotEmpty() && _ratesState.value.isEmpty()) {
                _ratesState.value = persisted
            }
        }
        // Vite's fetch effect is keyed on [reloadKey]; here the loop is a
        // collection on the same key, so retry re-runs the fetch. The initial
        // value (0) triggers the first load.
        viewModelScope.launch {
            _reloadKey.collect { runFetch() }
        }
        // Auto-hide the limit notice shortly after the last blocked attempt
        // (Vite effect keyed on `limitAlertKey`): each new counter value
        // restarts the 4s timer. [collectLatest] is what makes that true — a
        // plain `collect` would suspend inside `delay`, conflate every
        // rejection that arrives meanwhile, and hide the notice 4s after the
        // *first* try instead of the last one.
        viewModelScope.launch {
            _selection.collectLatest { state ->
                if (state.alerts != 0) {
                    delay(NOTICE_TIMEOUT_MS)
                    dispatch(SelectionAction.HideNotice)
                }
            }
        }
    }

    /**
     * One catalog load cycle (Vite fetch effect body). On success: prune the
     * selection to the loaded ids, fill the default primary exactly once
     * (guarded by [defaulted]), publish rates — persisting them only when the
     * response published a usable table (an empty one keeps the cache rather
     * than regressing to the assumed rate). On failure: keep the existing
     * selection and land in [SelectionStatus.Error] with a readable message.
     */
    private suspend fun runFetch() {
        _statusState.value = SelectionStatus.Loading
        try {
            val loaded = repository.fetchCatalog()
            catalog = loaded.models
            _catalogState.value = loaded.models
            // An empty table means this response published no usable
            // `currency`, so keep what is already in hand (cache, then
            // registry default) rather than regressing to the assumed rate on
            // every reload.
            if (loaded.rates.isNotEmpty()) {
                _ratesState.value = loaded.rates
                ExchangeRateStore.persistRates(getApplication(), loaded.rates)
            }
            // Drop selections the (re)loaded catalog no longer contains, so
            // the limit check counts only models that are really compared.
            val allowed = loaded.models.map { it.id }.toSet()
            _selection.update { ModelSelectionReducer.reduce(it, SelectionAction.Prune(allowed)) }
            // First successful load pre-selects the primary (display row 0) —
            // the same model as the first card in the picker grid. The flag is
            // written here, not inside the reducer, which stays pure — and only
            // once a primary id actually exists: an empty (but valid) catalog
            // must not latch it, or a later non-empty load would never fill
            // display row 0.
            if (!defaulted) {
                val primaryId = loaded.models.firstOrNull()?.id
                if (primaryId != null) {
                    defaulted = true
                    _selection.update {
                        ModelSelectionReducer.reduce(it, SelectionAction.FillDefault(primaryId))
                    }
                }
            }
            _errorMessageState.value = ""
            _statusState.value = SelectionStatus.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // describeError(): the repository already maps every transport
            // failure onto the Vite error vocabulary, so any non-cancellation
            // failure carries a human-readable message.
            _errorMessageState.value = e.message ?: "Failed to load models."
            _statusState.value = SelectionStatus.Error
        }
    }

    /**
     * Models in display order (alphabetical by full API name) with overrides
     * merged in (Vite `models` memo). The merge happens here, once, so the
     * picker, the slots, and the coverage math all read the same prices —
     * only the three price columns change.
     */
    fun models(): List<CatalogModel> =
        catalog.map { model -> applyOverrides(model, _priceOverrides.value) }

    /** The Vite `modelById` map, for slot rendering and details lookups. */
    fun modelById(id: String): CatalogModel? =
        catalog.firstOrNull { it.id == id }?.let { applyOverrides(it, _priceOverrides.value) }

    /**
     * Merge one model's session overrides onto its catalog row (Vite
     * `{ ...model, ...overrides }`). CatalogModel is a data class, so the
     * copy swaps only the three price columns.
     */
    private fun applyOverrides(model: CatalogModel, overrides: PriceOverrideMap): CatalogModel {
        val mine = overrides[model.id] ?: return model
        if (mine.isEmpty) return model
        return model.copy(
            input = mine.input ?: model.input,
            output = mine.output ?: model.output,
            cache = mine.cache ?: model.cache,
        )
    }

    /**
     * Save one edited price (Vite `setPriceOverride`). The sheet editor has
     * already converted the typed amount to US cents per 1M at the active
     * rate; storing it updates the catalog view, the comparison card, and
     * the coverage calculation together on the next read.
     */
    fun setPriceOverride(id: String, kind: PriceKind, cents: Double) {
        _priceOverrides.update { current ->
            val mine = current[id] ?: com.yoesuv.tokencalculator.domain.PriceOverrides()
            current + (id to mine.with(kind, cents))
        }
    }

    /**
     * A restart would also clear overrides; the same call is offered for the
     * rare "restore catalog prices" action (Vite has no explicit reset — the
     * page reload is the reset).
     */
    fun clearPriceOverrides() {
        _priceOverrides.value = emptyMap()
    }

    /**
     * Selected models ordered by selection, not by the catalog: index 0 is
     * the primary model. Absent ids (e.g. pruned on reload) drop out, and the
     * slot list shortens — mirroring the Vite map+filter.
     */
    fun selectedModels(selection: SelectionState): List<CatalogModel> =
        selection.ids.mapNotNull(::modelById)

    /** Remove a model and stand down the notice — a slot just freed up. */
    fun removeModel(id: String) = dispatch(SelectionAction.Remove(id))

    /** Toggle a model in/out of the selection (Vite `toggleModel`). */
    fun toggleModel(id: String) = dispatch(SelectionAction.Toggle(id))

    /**
     * Pick the first not-yet-selected row from the search-visible candidates,
     * falling back to the whole catalog (Vite `addFirstAvailable`).
     */
    fun addFirstAvailable(candidates: List<String>, fallback: List<String>) {
        dispatch(SelectionAction.AddFirstAvailable(candidates, fallback))
    }

    /** Retry: re-set the status and re-run the fetch (Vite `retry`). */
    fun retry() {
        // Initial state is already Loading; retries re-set it here (event
        // handler, not effect — Vite's comment).
        _statusState.value = SelectionStatus.Loading
        _reloadKey.update { it + 1 }
    }

    private companion object {
        /** Vite's `window.setTimeout(…, 4000)` on the limit notice. */
        const val NOTICE_TIMEOUT_MS = 4_000L
    }

    /** Pure reducer application against the latest state. */
    private fun dispatch(action: SelectionAction) {
        _selection.update { ModelSelectionReducer.reduce(it, action) }
    }
}
