package com.yoesuv.tokencalculator.ui.screens.addmodels

import androidx.lifecycle.ViewModel
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Add-models screen UI state (Part 08): search query, selected model IDs (in
 * slot order, capped at [MAX_SELECTED]), the currently open details model, and
 * the 5-model limit. The full model objects are NOT stored in navigation —
 * only IDs — and the filtered list is derived in the screen from the catalog.
 */
data class AddModelsUiState(
    val searchQuery: String = "",
    val selectedModelIds: List<String> = listOf(
        PLACEHOLDER_CATALOG.first().id,
        PLACEHOLDER_CATALOG[1].id,
    ),
    val detailsModelId: String? = null,
)

class AddModelsViewModel : ViewModel() {
    companion object {
        const val MAX_SELECTED = 5
    }

    private val _uiState = MutableStateFlow(AddModelsUiState())
    val uiState: StateFlow<AddModelsUiState> = _uiState.asStateFlow()

    val catalog: List<CatalogModel> get() = PLACEHOLDER_CATALOG

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onToggleSelect(modelId: String) {
        _uiState.update { state ->
            if (modelId in state.selectedModelIds) {
                state.copy(selectedModelIds = state.selectedModelIds.filterNot { it == modelId })
            } else if (state.selectedModelIds.size < MAX_SELECTED) {
                state.copy(selectedModelIds = state.selectedModelIds + modelId)
            } else {
                state
            }
        }
    }

    fun onOpenDetails(modelId: String) {
        _uiState.update { it.copy(detailsModelId = modelId) }
    }

    fun onDetailsDismissed() {
        _uiState.update { it.copy(detailsModelId = null) }
    }
}
