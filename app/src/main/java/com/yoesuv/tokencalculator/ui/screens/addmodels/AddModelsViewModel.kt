package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.lifecycle.ViewModel
import com.yoesuv.tokencalculator.domain.CatalogDateFormat
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Add-models screen UI state (Part 08): search query and the currently open
 * details model. The selection itself lives in the shared
 * [ModelSelectionStore] — the same state the calculator reads — so a pick
 * here is instantly reflected on the calculator surface, and the five-model
 * limit, its notice, and the pruning rules are owned by the store's reducer,
 * never duplicated here.
 */
data class AddModelsUiState(
    val searchQuery: String = "",
    /** Screen-local, not persisted: every visit opens in the default
     * provider-grouped catalog order (NAME) — the screen's original behavior. */
    val sort: ModelSort = ModelSort.NAME,
    val detailsModelId: String? = null,
)

/**
 * How the picker list is ordered. `NAME` keeps the catalog order the
 * provider-grouped layout depends on; the date modes flatten the list across
 * providers and sort by release date.
 */
enum class ModelSort { NEWEST, OLDEST, NAME }

/**
 * Applies [ModelSort] to the (already search-filtered) list. `NAME` returns
 * the input unchanged — the provider sections keep upstream catalog order.
 * The date modes flatten: rows sort by `released` seconds, undated rows
 * always sink to the bottom in BOTH directions (a missing date must never
 * interleave between dated ones), and equal dates tie-break on display name
 * so the order stays deterministic. "Undated" here means what the row
 * actually renders — [CatalogDateFormat.isDisplayable] — so a timestamp the
 * date formatter refuses (e.g. outside the representable Instant range)
 * sorts with the undated rows instead of topping the list.
 */
internal fun applyModelSort(models: List<CatalogModel>, sort: ModelSort): List<CatalogModel> =
    when (sort) {
        ModelSort.NAME -> models
        ModelSort.NEWEST -> models.sortedWith(
            compareBy<CatalogModel> { !CatalogDateFormat.isDisplayable(it.released) }
                .thenByDescending { it.released?.takeIf(CatalogDateFormat::isDisplayable)?._seconds ?: 0.0 }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName },
        )
        ModelSort.OLDEST -> models.sortedWith(
            compareBy<CatalogModel> { !CatalogDateFormat.isDisplayable(it.released) }
                .thenBy { it.released?.takeIf(CatalogDateFormat::isDisplayable)?._seconds ?: 0.0 }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName },
        )
    }

/**
 * Add-models screen controller. Screen-local state (search, open details) is
 * kept here; catalog, selection, load status, and the limit notice come from
 * the shared store, supplied by [attachStore] from the composable. Full model
 * objects are NOT stored in navigation or state — only IDs — and the filtered
 * list is derived in the screen from the catalog (Part 04: shared catalog).
 */
class AddModelsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AddModelsUiState())
    val uiState: StateFlow<AddModelsUiState> = _uiState.asStateFlow()

    /** Set once from the composable; ViewModel code stays store-optional. */
    internal var store: ModelSelectionStore? = null
        private set

    /** Attach the shared store (called from the screen's composition). */
    fun attachStore(selectionStore: ModelSelectionStore) {
        store = selectionStore
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onSortChanged(sort: ModelSort) {
        _uiState.update { it.copy(sort = sort) }
    }

    /**
     * Store-mediated toggle. The screen attaches the store during composition
     * (not in a `LaunchedEffect`), so [store] is non-null before the first frame
     * can be tapped; the null branch is a defensive no-op for a caller that
     * never attaches one (previews, future hosts).
     */
    fun onToggleSelect(modelId: String) {
        // Over-cap picks bump the shared alerts counter, and the store's timer
        // auto-dismisses the notice ~4s after the last blocked attempt
        // (Part 04 selection rules).
        store?.toggleModel(modelId)
    }

    fun onOpenDetails(modelId: String) {
        _uiState.update { it.copy(detailsModelId = modelId) }
    }

    fun onDetailsDismissed() {
        _uiState.update { it.copy(detailsModelId = null) }
    }
}
