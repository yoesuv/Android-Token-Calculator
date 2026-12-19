package com.yoesuv.tokencalculator.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.data.BundledCatalogSource
import com.yoesuv.tokencalculator.data.CatalogRepository
import com.yoesuv.tokencalculator.data.CrashReporter
import com.yoesuv.tokencalculator.data.ExchangeRateStore
import com.yoesuv.tokencalculator.domain.Catalog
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

    /** The snapshot shipped in the APK — painted first, kept if the fetch fails. */
    private val bundledCatalog = BundledCatalogSource(application)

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

    /**
     * True while a catalog fetch runs behind an already-visible catalog
     * (bundled snapshot or a previous live load). The calculator pins a thin
     * indeterminate line under its app bar on this flag (Part 06: that
     * refresh is otherwise fully silent — status stays Ready so the cards
     * never blank). False during the cold-start load on purpose: the
     * CatalogStatus spinner already announces it, and two progress signals
     * would double-announce one request.
     */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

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

    /**
     * True once a catalog — bundled or live — is on screen. Distinguishes "still
     * waiting for the first load" (spinner, and a network failure is a real
     * error) from "a usable catalog is showing" (Part 06: the fetch then runs
     * as a silent background refresh).
     */
    private var catalogPublished = false

    /**
     * True once the user picked or removed a model themselves. Only then does a
     * selection that is *already empty* when a refresh lands stay empty; a
     * selection the refresh's prune emptied is refilled either way (see
     * [publishCatalog]).
     */
    private var userTouchedSelection = false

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
        //
        // Part 06 — offline first: the bundled snapshot is published *before*
        // the collection starts, so the very first fetch always runs against an
        // already-visible catalog and the UI paints models on the first frame
        // instead of waiting on App Check + the GET. Serialising the two inside
        // one coroutine is what guarantees that order (a second `launch` could
        // let the network land first and be overwritten by the snapshot).
        viewModelScope.launch {
            loadBundledCatalog()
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
     * Publish the APK's bundled snapshot so the calculator has real models
     * before the network answers (Part 06). Failure here is silent and only
     * logged: the asset ships with the app, so a failure means a broken build,
     * and the live fetch below is still the better attempt — leaving the status
     * at [SelectionStatus.Loading] lets that fetch decide between Ready and
     * Error exactly as before.
     *
     * A valid-but-empty snapshot (the contract accepts `[]`) is treated the same
     * way: publishing it would show an empty Ready screen and latch
     * [catalogPublished], which is exactly the state the live fetch's
     * Loading/Error path exists to cover.
     *
     * Its `currency` figure is deliberately **not** published: the snapshot is
     * by definition older than the persisted live table (read in `init`) and
     * older than the registry default, so seeding rates from it would regress a
     * fresher rate for no benefit.
     */
    private suspend fun loadBundledCatalog() {
        val loaded = try {
            bundledCatalog.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Bundled catalog could not be loaded", e)
            // The snapshot ships with the APK, so a parse rejection here is a
            // broken build artifact — exactly the class of bug a dashboard
            // catches and logcat on one device does not.
            CrashReporter.recordIfActionable(e, SOURCE_BUNDLED)
            return
        }
        if (loaded.models.isEmpty()) {
            Log.w(TAG, "Bundled catalog is empty; leaving the state to the live fetch")
            return
        }
        publishCatalog(loaded, refillDefault = false)
        catalogPublished = true
        _statusState.value = SelectionStatus.Ready
    }

    /**
     * One catalog load cycle (Vite fetch effect body): raise the refresh
     * signal when the cycle runs behind a visible catalog, run it, and always
     * lower the signal again. See [runFetchCycle] for what a cycle does and
     * how its failures surface.
     */
    private suspend fun runFetch() {
        // A background refresh must not blank a catalog that is already
        // visible: Loading swaps the cards for a spinner.
        if (!catalogPublished) {
            _statusState.value = SelectionStatus.Loading
        }
        // Raised only here and only when a catalog is already published —
        // the cold-start load keeps the CatalogStatus spinner (see
        // [refreshing]). Lowered in a `finally` because [runFetchCycle]
        // early-returns on several branches and rethrows cancellation: an
        // assignment at its end would leave the line stuck on after either.
        // Setting a StateFlow after cancellation is safe — it never suspends.
        _refreshing.value = catalogPublished
        fetchInFlight = true
        try {
            runFetchCycle()
        } finally {
            fetchInFlight = false
            _refreshing.value = false
        }
    }

    /**
     * The load cycle itself (the former fetch-effect body). On success: swap
     * the catalog in, prune the selection to the loaded ids, fill the default
     * primary (see [publishCatalog]), then publish the FX table — models
     * first, rates second, so no recomposition ever prices the old models
     * against the new table.
     *
     * A live response that validates to zero models is not an improvement
     * over a snapshot that already has some: it would blank the screen, and
     * the retry card only renders in [SelectionStatus.Error], so nothing
     * would be left to recover with. The snapshot is kept instead.
     *
     * On failure (Part 06): when the bundled snapshot is already on screen
     * the failure is **silent** — the snapshot stays, status stays Ready, and
     * the reason only reaches logcat. Falling to [SelectionStatus.Error]
     * there would hide a perfectly usable catalog behind a retry card. Error
     * is reserved for the case it was built for: no catalog at all (bundle
     * unreadable *and* the fetch failed).
     */
    private suspend fun runFetchCycle() {
        val loaded = try {
            repository.fetchCatalog()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Reported before the branch below: a refresh that fails behind a
            // visible snapshot is silent to the user, which is precisely the
            // failure nobody would ever file a bug about. The reporter keeps
            // the noise out by dropping the non-actionable ones (offline).
            CrashReporter.recordIfActionable(e, SOURCE_LIVE)
            if (catalogPublished) {
                Log.w(TAG, "Live catalog unavailable; keeping the bundled snapshot", e)
                _errorMessageState.value = ""
                _statusState.value = SelectionStatus.Ready
            } else {
                // describeError(): the repository already maps every transport
                // failure onto the Vite error vocabulary, so any non-cancellation
                // failure carries a human-readable message.
                _errorMessageState.value = e.message ?: "Failed to load models."
                _statusState.value = SelectionStatus.Error
            }
            return
        }
        if (loaded.models.isEmpty() && catalog.isNotEmpty()) {
            Log.w(TAG, "Live catalog came back empty; keeping the bundled snapshot")
            _errorMessageState.value = ""
            _statusState.value = SelectionStatus.Ready
            return
        }
        publishCatalog(loaded, refillDefault = true)
        publishRates(loaded.rates)
        catalogPublished = catalog.isNotEmpty()
        _errorMessageState.value = ""
        _statusState.value = SelectionStatus.Ready
    }

    /**
     * Publish a live FX table and cache it for the next launch. Split from
     * [publishCatalog] because the bundled snapshot's figure must never reach
     * this path (see [loadBundledCatalog]) — the invariant is "live rates only",
     * enforced by the single call site rather than a flag. An empty table means
     * the response published no usable `currency`, so what is already in hand
     * (cache, then registry default) is kept rather than regressing to the
     * assumed rate on every reload. The write is also safe to reach here:
     * [ExchangeRateStore.persistRates] stays silent on I/O failure, so a storage
     * problem cannot fail a cycle whose network response was fine.
     */
    private suspend fun publishRates(rates: ExchangeRates) {
        if (rates.isEmpty()) return
        _ratesState.value = rates
        ExchangeRateStore.persistRates(getApplication(), rates)
    }

    /**
     * Make [loaded] the visible catalog: models, the pruned selection, and — when
     * nothing is selected any more and either no primary was ever filled, this
     * call's prune emptied the selection, or the user has not touched it — a
     * default primary. Shared by both sources so the bundled snapshot and the
     * live response land in the UI through one code path.
     *
     * @param refillDefault whether an *already empty* selection may be refilled
     * with row 0 even though [defaulted] is already set (a refresh, not the first
     * load). A selection this call emptied is refilled regardless: the model the
     * user picked vanished with the old catalog, which is not the same as the
     * user choosing to compare nothing.
     */
    private fun publishCatalog(loaded: Catalog, refillDefault: Boolean) {
        val before = _selection.value.ids
        catalog = loaded.models
        _catalogState.value = loaded.models
        // Drop selections the (re)loaded catalog no longer contains, so
        // the limit check counts only models that are really compared.
        val allowed = loaded.models.map { it.id }.toSet()
        _selection.update { ModelSelectionReducer.reduce(it, SelectionAction.Prune(allowed)) }
        val after = _selection.value.ids
        // The live ids may be disjoint from the bundled ones, in which case the
        // prune removes a pick the user made — an emptying they did not choose.
        val emptiedByPrune = before.isNotEmpty() && after.isEmpty()
        // First load pre-selects the primary (display row 0) — the same model as
        // the first card in the picker grid. The flag is written here, not
        // inside the reducer, which stays pure — and only once a primary id
        // actually exists: an empty (but valid) catalog must not latch it, or a
        // later non-empty load would never fill display row 0.
        val primaryId = loaded.models.firstOrNull()?.id
        val needsPrimary = !defaulted ||
            emptiedByPrune ||
            (refillDefault && !userTouchedSelection && after.isEmpty())
        if (primaryId != null && needsPrimary) {
            defaulted = true
            _selection.update {
                ModelSelectionReducer.reduce(it, SelectionAction.FillDefault(primaryId))
            }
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
    fun removeModel(id: String) {
        userTouchedSelection = true
        dispatch(SelectionAction.Remove(id))
    }

    /** Toggle a model in/out of the selection (Vite `toggleModel`). */
    fun toggleModel(id: String) {
        userTouchedSelection = true
        dispatch(SelectionAction.Toggle(id))
    }

    /**
     * Pick the first not-yet-selected row from the search-visible candidates,
     * falling back to the whole catalog (Vite `addFirstAvailable`).
     */
    fun addFirstAvailable(candidates: List<String>, fallback: List<String>) {
        userTouchedSelection = true
        dispatch(SelectionAction.AddFirstAvailable(candidates, fallback))
    }

    /** Retry: re-set the status and re-run the fetch (Vite `retry`). */
    fun retry() = refresh()

    /**
     * True while a fetch cycle is running. Read by [refresh] to skip a
     * reload request that a running cycle already covers: the reload
     * collector serialises cycles (plain `collect`), so bumping the key now
     * would only queue a second, back-to-back fetch of the same endpoint
     * right after the current one settles. Main-thread confined like every
     * other field here — [runFetch] suspends but never hops dispatchers.
     */
    private var fetchInFlight = false

    /**
     * Re-run the fetch cycle. Used by retry and by the app-wide resume
     * observer: a catalog already on screen stays visible and the refresh is
     * silent (the thin indicator under the app bar signals it), while a cold
     * load with nothing published still shows the Loading state.
     */
    fun refresh() {
        if (fetchInFlight) return
        // Initial state is already Loading; retries re-set it here (event
        // handler, not effect — Vite's comment). A catalog already on screen
        // stays visible: the retry is a refresh, not a first load.
        if (!catalogPublished) {
            _statusState.value = SelectionStatus.Loading
        }
        _reloadKey.update { it + 1 }
    }

    private companion object {
        const val TAG = "ModelSelectionStore"

        /** `CrashReporter` source tags: which catalog source failed. */
        const val SOURCE_LIVE = "live"
        const val SOURCE_BUNDLED = "bundled"

        /** Vite's `window.setTimeout(…, 4000)` on the limit notice. */
        const val NOTICE_TIMEOUT_MS = 4_000L
    }

    /** Pure reducer application against the latest state. */
    private fun dispatch(action: SelectionAction) {
        _selection.update { ModelSelectionReducer.reduce(it, action) }
    }
}
